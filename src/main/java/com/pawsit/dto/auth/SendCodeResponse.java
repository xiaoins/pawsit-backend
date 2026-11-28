package com.pawsit.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "验证码发送结果")
public class SendCodeResponse {

    @Schema(description = "发送通道 EMAIL/PHONE")
    private String channel;

    @Schema(description = "验证码有效期（秒）")
    private long expireSeconds;

    @Schema(description = "模拟模式下回显的验证码；真实邮件模式为 null")
    private String debugCode;

    @Schema(description = "提示信息")
    private String tip;
}
