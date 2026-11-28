package com.pawsit.dto.auth;

import com.pawsit.dto.provider.ProviderProfileVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "当前登录用户信息")
public class UserVO {

    private Long id;

    private String email;

    private String phone;

    private String nickname;

    private String avatar;

    @Schema(description = "OWNER/PROVIDER/ADMIN")
    private String role;

    private String roleText;

    private Integer status;

    private LocalDateTime createTime;

    @Schema(description = "服务人员资料，仅 PROVIDER 角色返回")
    private ProviderProfileVO provider;
}
