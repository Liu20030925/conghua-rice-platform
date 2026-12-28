package com.conghua.rice.security;

import com.conghua.rice.common.BusinessException;

public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser u = HOLDER.get();
        if (u == null) {
            throw new BusinessException(401, "未登录");
        }
        return u.getId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
