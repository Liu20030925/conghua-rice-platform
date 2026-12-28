package com.conghua.rice.security;

import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.RedisKeys;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.method.HandlerMethod;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** 限流拦截器：窗口计数、首访设过期、超限拒绝、身份选择、Redis 故障降级。 */
@ExtendWith(MockitoExtension.class)
class RateLimitInterceptorTest {

    @Mock
    private StringRedisTemplate redis;
    @Mock
    private ValueOperations<String, String> ops;
    @Mock
    private HttpServletRequest request;

    private RateLimitInterceptor interceptor;

    @BeforeEach
    void setUp() {
        lenient().when(redis.opsForValue()).thenReturn(ops);
        interceptor = new RateLimitInterceptor(redis);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    /** 方法级限流：2 次 / 60 秒 */
    static class LimitedBean {
        @RateLimit(limit = 2, windowSeconds = 60, message = "太快了，歇一会儿")
        public void action() {
        }
    }

    /** 类级限流：5 次 / 60 秒 */
    @RateLimit(limit = 5, windowSeconds = 60, message = "类级限流")
    static class ClassLimitedBean {
        public void action() {
        }
    }

    /** 无限流注解 */
    static class PlainBean {
        public void action() {
        }
    }

    private HandlerMethod handler(Object bean, String methodName) throws Exception {
        return new HandlerMethod(bean, bean.getClass().getMethod(methodName));
    }

    @Test
    @DisplayName("窗口内首次访问要设置过期，键按 用户+窗口序号 组织")
    void firstHitSetsExpiryAndKeysByUser() throws Exception {
        UserContext.set(new LoginUser(12L, 0, "tester"));
        when(ops.increment(anyString())).thenReturn(1L);

        assertThat(interceptor.preHandle(request, null, handler(new LimitedBean(), "action"))).isTrue();

        String expectedPrefix = RedisKeys.RATE_API + "LimitedBean.action:u12:";
        verify(ops).increment(argThat(key -> key.startsWith(expectedPrefix)));
        verify(redis).expire(argThat(key -> key.startsWith(expectedPrefix)), eq(Duration.ofSeconds(60)));
    }

    @Test
    @DisplayName("第 limit 次放行，第 limit+1 次抛 429 且带注解文案")
    void rejectsOnlyBeyondLimit() throws Exception {
        when(ops.increment(anyString())).thenReturn(2L);
        assertThat(interceptor.preHandle(request, null, handler(new LimitedBean(), "action"))).isTrue();

        when(ops.increment(anyString())).thenReturn(3L);
        assertThatThrownBy(() -> interceptor.preHandle(request, null, handler(new LimitedBean(), "action")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("太快了，歇一会儿")
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(429));
    }

    @Test
    @DisplayName("非首次访问不再设置过期")
    void laterHitSkipsExpire() throws Exception {
        when(ops.increment(anyString())).thenReturn(2L);

        interceptor.preHandle(request, null, handler(new LimitedBean(), "action"));

        verify(redis, never()).expire(anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("类级注解同样生效")
    void classLevelAnnotationApplies() throws Exception {
        when(ops.increment(anyString())).thenReturn(6L);

        assertThatThrownBy(() -> interceptor.preHandle(request, null, handler(new ClassLimitedBean(), "action")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("类级限流");
    }

    @Test
    @DisplayName("没有注解的方法完全不碰 Redis")
    void noAnnotationSkipsRedis() throws Exception {
        assertThat(interceptor.preHandle(request, null, handler(new PlainBean(), "action"))).isTrue();
        verifyNoInteractions(redis);
    }

    @Test
    @DisplayName("默认不信任 X-Forwarded-For：未登录按远端地址计数")
    void identityIgnoresForgedForwardedForByDefault() throws Exception {
        // 头存在但不应被读取：默认配置下伪造 XFF 不能改变限流身份
        lenient().when(request.getHeader("X-Forwarded-For")).thenReturn("1.2.3.4");
        when(request.getRemoteAddr()).thenReturn("10.0.0.8");
        when(ops.increment(anyString())).thenReturn(1L);

        interceptor.preHandle(request, null, handler(new LimitedBean(), "action"));

        verify(ops).increment(argThat(key -> key.contains(":10.0.0.8:")));
    }

    @Test
    @DisplayName("显式信任代理时按 X-Forwarded-For 最后一段计数（左侧可被客户端伪造）")
    void identityUsesLastForwardedHopWhenTrusted() throws Exception {
        ReflectionTestUtils.setField(interceptor, "trustForwardedFor", true);
        when(request.getHeader("X-Forwarded-For")).thenReturn(" 1.2.3.4 , 5.6.7.8");
        when(ops.increment(anyString())).thenReturn(1L);

        interceptor.preHandle(request, null, handler(new LimitedBean(), "action"));

        verify(ops).increment(argThat(key -> key.contains(":5.6.7.8:")));
    }

    @Test
    @DisplayName("Redis 故障时放行而不是让接口 500（fail-open）")
    void redisFailureFailsOpen() throws Exception {
        when(ops.increment(anyString())).thenThrow(new RuntimeException("redis down"));

        assertThat(interceptor.preHandle(request, null, handler(new LimitedBean(), "action"))).isTrue();
    }
}
