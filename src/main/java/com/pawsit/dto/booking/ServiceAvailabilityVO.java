package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Schema(description = "服务可预约时段与容量")
public class ServiceAvailabilityVO {

    private Long serviceItemId;

    private String serviceType;

    private String serviceTypeText;

    @Schema(description = "寄养场所容量（仅寄养服务有值）")
    private Integer capacity;

    private LocalDate startDate;

    private LocalDate endDate;

    private List<DateAvailability> dates;

    @Data
    @Schema(description = "单日可用性")
    public static class DateAvailability {

        private LocalDate date;

        @Schema(description = "当天是否还有可预约资源")
        private boolean available;

        @Schema(description = "寄养剩余床位（仅寄养）")
        private Integer remaining;

        @Schema(description = "上门/遛狗的可选时段（仅按次服务）")
        private List<SlotAvailability> slots;
    }

    @Data
    @Schema(description = "时段可用性")
    public static class SlotAvailability {

        private String time;

        private boolean available;

        @Schema(description = "不可用原因：BOOKED / PAST")
        private String reason;
    }
}
