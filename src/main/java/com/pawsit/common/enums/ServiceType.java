package com.pawsit.common.enums;

public enum ServiceType {

    BOARDING("寄养", "DAY"),
    HOME_FEEDING("上门喂养", "次"),
    DOG_WALK("遛狗", "次");

    private final String description;
    private final String unit;

    ServiceType(String description, String unit) {
        this.description = description;
        this.unit = unit;
    }

    public String getDescription() {
        return description;
    }

    public String getUnit() {
        return unit;
    }

    public static ServiceType from(String value) {
        for (ServiceType type : values()) {
            if (type.name().equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("非法服务类型：" + value);
    }
}
