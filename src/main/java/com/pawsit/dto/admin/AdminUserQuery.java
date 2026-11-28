package com.pawsit.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "后台用户列表查询")
public class AdminUserQuery {

    @Schema(description = "角色 OWNER/PROVIDER/ADMIN")
    private String role;

    @Schema(description = "关键词，匹配邮箱或昵称")
    private String keyword;

    @Schema(description = "状态 1启用 0禁用")
    private Integer status;

    private long page = 1;

    private long size = 10;
}
