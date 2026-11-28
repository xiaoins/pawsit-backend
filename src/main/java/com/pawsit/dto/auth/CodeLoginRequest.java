package com.pawsit.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@Schema(description = "手机号/邮箱 + 验证码登录请求")
public class CodeLoginRequest {

    @NotBlank(message = "手机号或邮箱不能为空")
    @Pattern(regexp = "^(1[3-9]\\d{9}|[^@\\s]+@[^@\\s]+\\.[^@\\s]+)$",
            message = "请输入正确的手机号或邮箱")
    @Schema(description = "手机号或邮箱", example = "owner@pawsit.cn")
    private String account;

    @NotBlank(message = "验证码不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "验证码为 6 位数字")
    @Schema(description = "验证码")
    private String code;
}
