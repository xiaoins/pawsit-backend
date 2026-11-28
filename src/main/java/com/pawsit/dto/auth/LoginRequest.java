package com.pawsit.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@Schema(description = "手机号/邮箱 + 密码登录请求")
public class LoginRequest {

    @NotBlank(message = "手机号或邮箱不能为空")
    @Pattern(regexp = "^(1[3-9]\\d{9}|[^@\\s]+@[^@\\s]+\\.[^@\\s]+)$",
            message = "请输入正确的手机号或邮箱")
    @Schema(description = "手机号或邮箱", example = "owner@pawsit.cn")
    private String account;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码", example = "123456")
    private String password;
}
