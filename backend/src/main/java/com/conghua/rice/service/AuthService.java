package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.dto.LoginRequest;
import com.conghua.rice.dto.LoginResponse;
import com.conghua.rice.dto.RegisterRequest;
import com.conghua.rice.dto.UpdateProfileRequest;
import com.conghua.rice.dto.ChangePasswordRequest;
import com.conghua.rice.dto.UserVO;
import com.conghua.rice.entity.User;
import com.conghua.rice.entity.UserPoints;
import com.conghua.rice.mapper.UserMapper;
import com.conghua.rice.mapper.UserPointsMapper;
import com.conghua.rice.security.JwtUtil;
import com.conghua.rice.security.LoginUser;
import com.conghua.rice.security.UserContext;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Date;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    /** 同一用户名连续失败 5 次锁 5 分钟，避免密码被暴力枚举 */
    private static final String LOGIN_FAIL_PREFIX = "login:fail:";
    private static final long LOGIN_FAIL_LIMIT = 5;
    private static final Duration LOGIN_FAIL_WINDOW = Duration.ofMinutes(5);

    private final UserMapper userMapper;
    private final UserPointsMapper userPointsMapper;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /** 禁用标记的 TTL 与 token 寿命对齐，避免 key 随用户数永久累积 */
    @Value("${jwt.expiration:7200000}")
    private long jwtExpiration;

    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequest req) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, req.username()));
        if (exists != null && exists > 0) {
            throw new BusinessException("用户名已存在");
        }
        User user = new User();
        user.setUsername(req.username());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setNickname(req.nickname() == null || req.nickname().isBlank() ? req.username() : req.nickname());
        user.setUserType(0);
        user.setStatus(1);
        user.setPoints(0);
        user.setMustChangePwd(0);
        user.setGender(req.gender() == null ? 0 : req.gender());
        user.setBirthYear(req.birthYear());
        user.setRegion(req.region());
        user.setIdentity(req.identity());
        user.setBio(req.bio());
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册同名账号：查重与插入之间的竞态由唯一索引兜底，转成可读的 400
            throw new BusinessException("用户名已存在");
        }

        UserPoints up = new UserPoints();
        up.setUserId(user.getId());
        up.setTotalPoints(0);
        up.setTotalCorrect(0);
        up.setTotalAnswered(0);
        userPointsMapper.insert(up);
    }

    public LoginResponse login(LoginRequest req) {
        String failKey = LOGIN_FAIL_PREFIX + req.username();
        long fails = readLoginFailures(failKey);
        if (fails >= LOGIN_FAIL_LIMIT) {
            throw new BusinessException(429, "该账号尝试次数过多，请 5 分钟后再试");
        }

        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, req.username()));
        if (user == null || !passwordEncoder.matches(req.password(), user.getPassword())) {
            markLoginFailure(failKey);
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }
        clearLoginFailure(failKey);
        String token = jwtUtil.generateToken(user.getId(), user.getUserType(), user.getUsername());
        boolean mustChangePwd = user.getMustChangePwd() != null && user.getMustChangePwd() == 1;
        return new LoginResponse(token, UserVO.from(user), mustChangePwd);
    }

    private long readLoginFailures(String failKey) {
        try {
            String v = redisTemplate.opsForValue().get(failKey);
            return v == null ? 0 : Long.parseLong(v);
        } catch (Exception e) {
            // Redis 故障不阻断登录，只是失去临时锁定
            log.warn("读取登录失败计数失败：{}", e.getMessage());
            return 0;
        }
    }

    private void markLoginFailure(String failKey) {
        try {
            Long n = redisTemplate.opsForValue().increment(failKey);
            if (n != null && n == 1L) {
                redisTemplate.expire(failKey, LOGIN_FAIL_WINDOW);
            }
        } catch (Exception e) {
            log.warn("记录登录失败次数失败：{}", e.getMessage());
        }
    }

    private void clearLoginFailure(String failKey) {
        try {
            redisTemplate.delete(failKey);
        } catch (Exception e) {
            log.warn("清除登录失败计数失败：{}", e.getMessage());
        }
    }

    public UserVO info() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录");
        }
        return UserVO.from(userMapper.selectById(loginUser.getId()));
    }

    public void logout(String token) {
        if (token == null || !jwtUtil.isValid(token)) {
            return;
        }
        Claims claims = jwtUtil.parse(token);
        String jti = claims.getId();
        long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();
        if (remaining > 0) {
            redisTemplate.opsForValue().set(RedisKeys.JWT_BLACKLIST + jti, "1", Duration.ofMillis(remaining));
        }
    }

    public IPage<UserVO> pageUsers(long pageNum, long pageSize, String keyword) {
        // 分页边界收紧：单页最多 100 条
        long safePageSize = Math.max(1, Math.min(pageSize, 100));
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .and(keyword != null && !keyword.isBlank(),
                        w -> w.like(User::getUsername, keyword).or().like(User::getNickname, keyword))
                .orderByDesc(User::getCreateTime);
        Page<User> page = userMapper.selectPage(new Page<>(pageNum, safePageSize), wrapper);
        return page.convert(UserVO::from);
    }

    public void updateStatus(Long userId, Integer status) {
        LoginUser actor = UserContext.get();
        if (actor != null && actor.getId().equals(userId)) {
            throw new BusinessException("不能禁用自己的账号");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (status != null && status == 0 && user.getUserType() != null && user.getUserType() == 1) {
            throw new BusinessException("管理员账号不允许禁用");
        }
        user.setStatus(status);
        userMapper.updateById(user);
        // 禁用后立即将该用户所有在线 token 拉黑（按用户维度标记，JwtInterceptor 校验）
        if (status != null && status == 0) {
            // TTL 与 token 寿命对齐，避免禁用标记永久堆积
            redisTemplate.opsForValue().set(RedisKeys.USER_DISABLED + userId, "1",
                    Duration.ofMillis(Math.max(60_000L, jwtExpiration)));
        } else {
            redisTemplate.delete(RedisKeys.USER_DISABLED + userId);
        }
    }

    /** 修改个人资料（昵称、头像） */
    public UserVO updateProfile(UpdateProfileRequest req) {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录");
        }
        User user = userMapper.selectById(loginUser.getId());
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        if (req.nickname() != null) {
            String nickname = req.nickname().trim();
            if (nickname.isEmpty()) {
                throw new BusinessException("昵称不能为空");
            }
            user.setNickname(nickname);
        }
        if (req.avatar() != null) {
            user.setAvatar(req.avatar().trim().isEmpty() ? null : req.avatar().trim());
        }
        if (req.gender() != null) {
            user.setGender(req.gender());
        }
        if (req.birthYear() != null) {
            user.setBirthYear(req.birthYear() == 0 ? null : req.birthYear());
        }
        if (req.region() != null) {
            user.setRegion(req.region().trim().isEmpty() ? null : req.region().trim());
        }
        if (req.identity() != null) {
            user.setIdentity(req.identity().trim().isEmpty() ? null : req.identity().trim());
        }
        if (req.bio() != null) {
            user.setBio(req.bio().trim().isEmpty() ? null : req.bio().trim());
        }
        userMapper.updateById(user);
        return UserVO.from(user);
    }

    /** 修改密码：验证旧密码后更新，并清掉"首次登录须改密"标记 */
    public void changePassword(ChangePasswordRequest req) {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录");
        }
        User user = userMapper.selectById(loginUser.getId());
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        if (!passwordEncoder.matches(req.oldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (passwordEncoder.matches(req.newPassword(), user.getPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(req.newPassword()));
        user.setMustChangePwd(0);
        userMapper.updateById(user);
    }
}
