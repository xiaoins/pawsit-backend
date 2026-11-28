package com.pawsit.common.enums;

public enum EmailScene {

    REGISTER("注册"),
    LOGIN("验证码登录"),
    RESET("重置密码");

    private final String description;

    EmailScene(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public static EmailScene from(String value) {
        for (EmailScene scene : values()) {
            if (scene.name().equalsIgnoreCase(value)) {
                return scene;
            }
        }
        throw new IllegalArgumentException("非法验证码场景：" + value);
    }
}
