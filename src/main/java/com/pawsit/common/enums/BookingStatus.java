package com.pawsit.common.enums;

public enum BookingStatus {

    PENDING_PAYMENT("待支付"),
    PENDING_ACCEPT("待接单"),
    ACCEPTED("待服务"),
    IN_SERVICE("服务中"),
    PENDING_CONFIRM("待确认"),
    COMPLETED("已完成"),
    CANCELLED("已取消"),
    REFUNDED("已退款");

    private final String description;

    BookingStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
