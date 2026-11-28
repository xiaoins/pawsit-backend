package com.pawsit.dto.provider;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "服务人员工作台统计")
public class ProviderStatsVO {

    @Schema(description = "待接单数")
    private long pendingAcceptCount;

    @Schema(description = "待服务数")
    private long acceptedCount;

    @Schema(description = "服务中数")
    private long inServiceCount;

    @Schema(description = "累计完成订单数")
    private int completedOrderCount;

    @Schema(description = "累计收入（已完成/待确认订单金额）")
    private BigDecimal income;

    @Schema(description = "平均评分")
    private BigDecimal ratingAvg;

    @Schema(description = "评价数")
    private int ratingCount;

    @Schema(description = "审核状态 PENDING/APPROVED/REJECTED")
    private String auditStatus;
}
