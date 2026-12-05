package com.dsapi.enums;

/**
 * 用户角色：超级管理员 > 管理员 > 普通用户。
 */
public enum RoleType {
    SUPER_ADMIN(0, "SUPER_ADMIN"),
    ADMIN(1, "ADMIN"),
    USER(2, "USER");

    private final int code;
    private final String name;

    RoleType(int code, String name) {
        this.code = code;
        this.name = name;
    }

    public int getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public static RoleType fromCode(int code) {
        for (RoleType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown role code: " + code);
    }

    public static RoleType fromName(String name) {
        for (RoleType type : values()) {
            if (type.name.equalsIgnoreCase(name)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown role name: " + name);
    }
}
