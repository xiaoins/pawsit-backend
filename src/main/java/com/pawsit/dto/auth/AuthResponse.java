package com.pawsit.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
@Schema(description = "登录结果")
public class AuthResponse {

    @Schema(description = "JWT 令牌")
    private String token;

    @Schema(description = "令牌类型", example = "Bearer")
    private String tokenType;

    @Schema(description = "有效期（秒）")
    private long expiresIn;

    private UserVO user;
}
