package com.conghua.rice.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口限流：固定窗口计数，按调用方（登录用户 id / 客户端 IP）分别计。
 * 只用于成本高的入口（AI 问答、智能学习），不要给普通查询加。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /** 一个窗口内允许的次数 */
    int limit() default 20;

    /** 窗口长度，秒 */
    int windowSeconds() default 60;

    /** 超限提示 */
    String message() default "操作过于频繁，请稍后再试";
}
