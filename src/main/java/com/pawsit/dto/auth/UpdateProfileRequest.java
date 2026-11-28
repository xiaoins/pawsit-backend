package com.pawsit.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "修改个人资料请求")
public class UpdateProfileRequest {

    @Size(max = 50, message = "昵称最长 50 个字符")
    @Schema(description = "昵称")
    private String nickname;

    @Size(max = 255, message = "头像地址过长")
    @Schema(description = "头像地址")
    private String avatar;
}
