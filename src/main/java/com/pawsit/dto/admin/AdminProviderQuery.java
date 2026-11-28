package com.pawsit.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "服务人员审核列表查询")
public class AdminProviderQuery {

    @Schema(description = "审核状态 PENDING/APPROVED/REJECTED")
    private String auditStatus;

    @Schema(description = "关键词，匹配姓名/邮箱/服务区域")
    private String keyword;

    private long page = 1;

    private long size = 10;
}
