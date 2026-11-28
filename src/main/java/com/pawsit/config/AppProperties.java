package com.pawsit.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Mail mail = new Mail();
    private Sms sms = new Sms();
    private Order order = new Order();
    private Seed seed = new Seed();

    @Data
    public static class Jwt {
        private String secret;
        private long expireSeconds = 604800;
        private String issuer = "pawsit";
    }

    @Data
    public static class Sms {
        private boolean mock = true;
        private long expireSeconds = 300;
        private long resendIntervalSeconds = 60;
    }

    @Data
    public static class Mail {
        private boolean mock = true;
        private String from;
        private long expireSeconds = 300;
        private long resendIntervalSeconds = 60;
    }

    @Data
    public static class Order {
        private BigDecimal serviceFeeRate = new BigDecimal("0.05");
        private int payTimeoutMinutes = 30;
    }

    @Data
    public static class Seed {
        private boolean enabled = true;
    }
}
