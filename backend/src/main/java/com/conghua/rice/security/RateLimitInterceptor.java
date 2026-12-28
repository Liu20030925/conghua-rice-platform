package com.conghua.rice.security;

import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.RedisKeys;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;

/**
 * 基于 Redis 的固定窗口限流。
 * key = rate:api:{Controller.method}:{身份}:{窗口序号}，第一次访问时设过期，
 * 计数超过注解声明的 limit 抛 429，由全局异常处理转换成统一错误结构。
 * Redis 故障时按 fail-open 放行：限流是保护措施，不应让核心问答随缓存一起不可用。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final StringRedisTemplate redisTemplate;

    /**
     * 只有部署在可信反向代理（如项目自带的 nginx）后面才应打开，
     * 否则客户端可自造 X-Forwarded-For 伪造身份绕过限流。
     */
    @Value("${app.trust-forwarded-for:false}")
    private boolean trustForwardedFor;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RateLimit config = handlerMethod.getMethodAnnotation(RateLimit.class);
        if (config == null) {
            config = handlerMethod.getBeanType().getAnnotation(RateLimit.class);
        }
        if (config == null) {
            return true;
        }

        int windowSeconds = Math.max(1, config.windowSeconds());
        long windowIndex = System.currentTimeMillis() / 1000 / windowSeconds;
        String action = handlerMethod.getBeanType().getSimpleName() + "." + handlerMethod.getMethod().getName();
        String key = RedisKeys.RATE_API + action + ":" + identity(request) + ":" + windowIndex;

        Long count;
        try {
            count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
            }
        } catch (Exception e) {
            log.warn("限流计数失败，本次放行（fail-open）：{}", e.getMessage());
            return true;
        }
        if (count != null && count > config.limit()) {
            throw new BusinessException(429, config.message());
        }
        return true;
    }

    /** 已登录按用户计，未登录按来源 IP 计（都拿不到时按远端地址兜底） */
    private String identity(HttpServletRequest request) {
        LoginUser user = UserContext.get();
        if (user != null && user.getId() != null) {
            return "u" + user.getId();
        }
        if (trustForwardedFor) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                // 取最右一段：那是直连反代写入的来源；最左段可由客户端自带 XFF 伪造
                String[] parts = forwarded.split(",");
                String candidate = parts[parts.length - 1].trim();
                if (!candidate.isEmpty()) {
                    return candidate;
                }
            }
        }
        String remote = request.getRemoteAddr();
        return remote == null || remote.isBlank() ? "unknown" : remote;
    }
}
