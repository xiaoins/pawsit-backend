package com.pawsit.common.enums;

import com.pawsit.common.BusinessException;

public enum UserRole {

    OWNER("宠物主人"),
    PROVIDER("服务人员"),
    ADMIN("管理员");

    private final String description;

    UserRole(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public static UserRole from(String value) {
        for (UserRole role : values()) {
            if (role.name().equalsIgnoreCase(value)) {
                return role;
            }
        }
        throw new BusinessException("非法角色：" + value);
    }
}
