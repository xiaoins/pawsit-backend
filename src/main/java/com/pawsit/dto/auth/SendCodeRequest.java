package com.pawsit.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@Schema(description = "发送验证码请求（手机号模拟短信，邮箱走邮件）")
public class SendCodeRequest {

    @NotBlank(message = "手机号或邮箱不能为空")
    @Pattern(regexp = "^(1[3-9]\\d{9}|[^@\\s]+@[^@\\s]+\\.[^@\\s]+)$",
            message = "请输入正确的手机号或邮箱")
    @Schema(description = "手机号或邮箱", example = "owner@pawsit.cn")
    private String account;

    @NotBlank(message = "验证码场景不能为空")
    @Pattern(regexp = "REGISTER|LOGIN|RESET", message = "场景只能是 REGISTER/LOGIN/RESET")
    @Schema(description = "场景", example = "REGISTER")
    private String scene;
}
