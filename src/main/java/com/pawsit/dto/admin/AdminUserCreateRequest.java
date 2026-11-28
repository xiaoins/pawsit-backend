package com.pawsit.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "管理员新增用户")
public class AdminUserCreateRequest {

    @NotBlank(message = "手机号或邮箱不能为空")
    @Pattern(regexp = "^(1[3-9][0-9]{9}|[^@ ]+@[^@ ]+[.][^@ ]+)$", message = "请输入正确的手机号或邮箱")
    @Schema(description = "登录账号（手机号或邮箱）", example = "newuser@pawsit.cn")
    private String account;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度需为 6-20 位")
    @Schema(description = "初始密码", example = "123456")
    private String password;

    @Size(max = 50, message = "昵称最长 50 个字符")
    private String nickname;

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "OWNER|PROVIDER|ADMIN", message = "角色只能是 OWNER/PROVIDER/ADMIN")
    @Schema(description = "角色", example = "OWNER")
    private String role;
}
