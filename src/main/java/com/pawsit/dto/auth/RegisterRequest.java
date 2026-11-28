package com.pawsit.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "注册请求（手机号或邮箱二选一）")
public class RegisterRequest {

    @NotBlank(message = "手机号或邮箱不能为空")
    @Pattern(regexp = "^(1[3-9]\\d{9}|[^@\\s]+@[^@\\s]+\\.[^@\\s]+)$",
            message = "请输入正确的手机号或邮箱")
    @Size(max = 120, message = "账号过长")
    @Schema(description = "手机号或邮箱（登录账号）", example = "owner@pawsit.cn")
    private String account;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度需为 6-20 位")
    @Schema(description = "登录密码", example = "123456")
    private String password;

    @NotBlank(message = "验证码不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "验证码为 6 位数字")
    @Schema(description = "验证码", example = "123456")
    private String code;

    @Size(max = 50, message = "昵称最长 50 个字符")
    @Schema(description = "昵称，不填默认按账号前缀生成", example = "豆豆妈")
    private String nickname;

    @Pattern(regexp = "OWNER|PROVIDER", message = "角色只能是 OWNER 或 PROVIDER")
    @Schema(description = "注册角色，默认 OWNER；PROVIDER 注册后需管理员审核", example = "OWNER")
    private String role;
}
