package com.dsapi.security;

import com.dsapi.entity.SysUser;

/**
 * 当前请求用户上下文（ThreadLocal）。
 */
public final class AuthContext {

    private static final ThreadLocal<SysUser> CURRENT_USER = new ThreadLocal<>();
    private static final ThreadLocal<Long> CURRENT_USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<Integer> CURRENT_ROLE_TYPE = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void setUser(SysUser user) {
        CURRENT_USER.set(user);
        if (user != null) {
            CURRENT_USER_ID.set(user.getId());
            CURRENT_ROLE_TYPE.set(user.getRoleType());
        } else {
            CURRENT_USER_ID.remove();
            CURRENT_ROLE_TYPE.remove();
        }
    }

    public static void setUserIdAndRole(Long userId, Integer roleType) {
        CURRENT_USER.remove();
        CURRENT_USER_ID.set(userId);
        CURRENT_ROLE_TYPE.set(roleType);
    }

    public static SysUser getUser() {
        return CURRENT_USER.get();
    }

    public static Long getUserId() {
        SysUser user = CURRENT_USER.get();
        if (user != null) {
            return user.getId();
        }
        return CURRENT_USER_ID.get();
    }

    public static Integer getRoleType() {
        SysUser user = CURRENT_USER.get();
        if (user != null) {
            return user.getRoleType();
        }
        return CURRENT_ROLE_TYPE.get();
    }

    public static void clear() {
        CURRENT_USER.remove();
        CURRENT_USER_ID.remove();
        CURRENT_ROLE_TYPE.remove();
    }
}
