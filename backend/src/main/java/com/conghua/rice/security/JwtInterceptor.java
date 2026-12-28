package com.conghua.rice.security;

import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.RedisKeys;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        String token = resolveToken(request);
        LoginUser loginUser = null;
        if (token != null && jwtUtil.isValid(token)) {
            Claims claims = jwtUtil.parse(token);
            String jti = claims.getId();
            Boolean blacklisted = redisTemplate.hasKey(RedisKeys.JWT_BLACKLIST + jti);
            Boolean disabled = redisTemplate.hasKey(RedisKeys.USER_DISABLED + claims.getSubject());
            if (!Boolean.TRUE.equals(blacklisted) && !Boolean.TRUE.equals(disabled)) {
                loginUser = new LoginUser(
                        Long.valueOf(claims.getSubject()),
                        claims.get("userType", Integer.class),
                        claims.get("username", String.class));
                UserContext.set(loginUser);
            }
        }

        boolean adminRequired = hasAnnotation(handlerMethod, AdminRequired.class);
        if (adminRequired) {
            if (loginUser == null || loginUser.getUserType() == null || loginUser.getUserType() != 1) {
                throw new BusinessException(403, "无管理员权限");
            }
        }

        boolean requireLogin = hasAnnotation(handlerMethod, RequireLogin.class);
        if (requireLogin && loginUser == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }

        // 访问计数放在鉴权通过之后：401/403 与被拒绝的请求不计入趋势图
        countVisit(request);
        return true;
    }

    /** 按日累加访问量；只在首访时设过期，键不会被无限累积 */
    private void countVisit(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || !request.getRequestURI().startsWith("/api/")) {
            return;
        }
        try {
            String dateKey = RedisKeys.VISIT_COUNT + LocalDate.now().format(DateTimeFormatter.ISO_DATE);
            Long n = redisTemplate.opsForValue().increment(dateKey);
            if (n != null && n == 1L) {
                redisTemplate.expire(dateKey, Duration.ofDays(2));
            }
        } catch (Exception e) {
            log.warn("访问计数失败：{}", e.getMessage());
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean hasAnnotation(HandlerMethod handlerMethod, Class<? extends java.lang.annotation.Annotation> type) {
        return handlerMethod.hasMethodAnnotation(type) || handlerMethod.getBeanType().isAnnotationPresent(type);
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
