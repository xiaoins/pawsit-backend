package com.pawsit.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "第三方登录请求（微信 / 支付宝模拟）")
public class OauthLoginRequest {

    @NotBlank(message = "授权码不能为空")
    @Schema(description = "授权码。模拟模式下任意非空字符串即可，同一授权码对应同一账号",
            example = "mock-wx-code-001")
    private String code;

    @Size(max = 50, message = "昵称最长 50 个字符")
    @Schema(description = "昵称，首次登录时使用", example = "微信用户小林")
    private String nickname;

    @Schema(description = "头像地址")
    private String avatar;
}
