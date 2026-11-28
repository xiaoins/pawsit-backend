package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
@Schema(description = "创建预约订单请求")
public class BookingCreateRequest {

    @NotNull(message = "请选择服务项目")
    private Long serviceItemId;

    @NotNull(message = "请选择宠物")
    @Schema(description = "宠物 ID", example = "1")
    private Long petId;

    @NotNull(message = "请选择服务开始日期")
    private LocalDate startDate;

    @Schema(description = "结束日期：寄养为离店日期；上门服务为最后一天服务日期")
    private LocalDate endDate;

    @Min(value = 1, message = "每日上门次数至少 1 次")
    @Max(value = 5, message = "每日上门次数最多 5 次")
    private Integer visitsPerDay;

    @Size(max = 50, message = "时间段过长")
    @Schema(description = "上门时间段，如 09:00-11:00", example = "09:00-11:00")
    private String timeSlot;

    @Size(max = 500, message = "备注最长 500 字")
    @Schema(description = "备注", example = "猫咪比较怕生，请轻声细语")
    private String remark;
}
