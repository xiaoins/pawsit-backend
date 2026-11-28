package com.pawsit.common.enums;

public enum PayChannel {

    MOCK("模拟支付"),
    WECHAT("微信支付"),
    ALIPAY("支付宝支付");

    private final String description;

    PayChannel(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
