package com.pawsit.dto.service;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "服务项目列表查询")
public class ServiceQuery {

    @Schema(description = "服务类型 BOARDING/HOME_FEEDING/DOG_WALK", example = "BOARDING")
    private String type;

    @Schema(description = "场所 ID")
    private Long venueId;

    @Schema(description = "服务人员 ID")
    private Long providerId;

    @Schema(description = "关键词，匹配服务名称/说明")
    private String keyword;

    @Schema(description = "最低价")
    private BigDecimal minPrice;

    @Schema(description = "最高价")
    private BigDecimal maxPrice;

    @Schema(description = "页码，从 1 开始", example = "1")
    private long page = 1;

    @Schema(description = "每页条数", example = "10")
    private long size = 10;
}
