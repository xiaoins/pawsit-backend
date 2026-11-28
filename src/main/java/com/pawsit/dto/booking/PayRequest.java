package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@Schema(description = "支付请求（模拟）")
public class PayRequest {

    @Pattern(regexp = "WECHAT|ALIPAY|MOCK", message = "支付渠道只能是 WECHAT/ALIPAY/MOCK")
    @Schema(description = "支付渠道，默认 MOCK", example = "WECHAT")
    private String channel;
}
