package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "订单列表查询条件")
public class BookingQuery {

    @Schema(description = "订单状态，不传查全部", example = "PENDING_ACCEPT")
    private String status;

    @Schema(description = "订单号，模糊匹配")
    private String orderNo;

    @Schema(description = "开始日期起（按下单时间）", example = "2026-11-01")
    private String startDate;

    @Schema(description = "开始日期止（按下单时间）", example = "2026-11-30")
    private String endDate;

    @Schema(description = "页码，从 1 开始", example = "1")
    private long page = 1;

    @Schema(description = "每页条数", example = "10")
    private long size = 10;
}
