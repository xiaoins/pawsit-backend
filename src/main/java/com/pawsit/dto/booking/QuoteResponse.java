package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "费用试算结果")
public class QuoteResponse {

    private Long serviceItemId;

    private String serviceName;

    @Schema(description = "服务类型")
    private String serviceType;

    private String serviceTypeText;

    @Schema(description = "计价单位：天 / 次")
    private String unit;

    private BigDecimal unitPrice;

    @Schema(description = "计费天数")
    private Integer days;

    @Schema(description = "每日上门次数")
    private Integer visitsPerDay;

    @Schema(description = "基础服务金额")
    private BigDecimal baseAmount;

    @Schema(description = "平台服务费")
    private BigDecimal serviceFee;

    @Schema(description = "服务费费率")
    private BigDecimal feeRate;

    @Schema(description = "应付总额")
    private BigDecimal totalAmount;

    @Schema(description = "计费说明")
    private String description;
}
