package com.pawsit.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Schema(description = "平台运营统计")
public class StatisticsVO {

    private long userCount;

    private long ownerCount;

    private long providerCount;

    private long orderCount;

    private long todayOrderCount;

    private long completedOrderCount;

    private long pendingAuditCount;

    @Schema(description = "平台成交额（待确认 + 已完成）")
    private BigDecimal gmv;

    @Schema(description = "各状态订单数量")
    private Map<String, Long> statusDistribution;
}
