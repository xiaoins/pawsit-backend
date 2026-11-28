package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "费用试算请求")
public class QuoteRequest {

    @NotNull(message = "请选择服务项目")
    @Schema(description = "服务项目 ID", example = "1")
    private Long serviceItemId;

    @NotNull(message = "请选择服务开始日期")
    @Schema(description = "开始日期", example = "2026-12-01")
    private LocalDate startDate;

    @Schema(description = "结束日期：寄养为离店日期；上门服务为最后一天服务日期", example = "2026-12-03")
    private LocalDate endDate;

    @Min(value = 1, message = "每日上门次数至少 1 次")
    @Max(value = 5, message = "每日上门次数最多 5 次")
    @Schema(description = "每日上门次数，寄养服务忽略", example = "2")
    private Integer visitsPerDay;
}
