package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Schema(description = "预约订单详情")
public class BookingVO {

    private Long id;

    private String orderNo;

    @Schema(description = "PENDING_PAYMENT/PENDING_ACCEPT/ACCEPTED/IN_SERVICE/PENDING_CONFIRM/COMPLETED/CANCELLED/REFUNDED")
    private String status;

    private String statusText;

    private String serviceType;

    private String serviceTypeText;

    private String serviceName;

    private Long ownerId;

    private String ownerName;

    private String ownerEmail;

    private String ownerPhone;

    private Long providerId;

    private String providerName;

    private String providerEmail;

    private String providerPhone;

    private Long venueId;

    private String venueName;

    private String venueAddress;

    private Long serviceItemId;

    private Long petId;

    private String petName;

    private LocalDate startDate;

    private LocalDate endDate;

    private Integer days;

    private Integer visitsPerDay;

    private String timeSlot;

    private BigDecimal unitPrice;

    private BigDecimal baseAmount;

    private BigDecimal serviceFee;

    private BigDecimal totalAmount;

    private String remark;

    private String payChannel;

    private LocalDateTime paidTime;

    private LocalDateTime acceptTime;

    private LocalDateTime checkinTime;

    private LocalDateTime completeTime;

    private LocalDateTime confirmTime;

    private LocalDateTime cancelTime;

    private String cancelReason;

    private LocalDateTime createTime;

    @Schema(description = "是否已评价")
    private Boolean reviewed;

    @Schema(description = "我的评分，未评价为空")
    private Integer myRating;

    @Schema(description = "可执行的操作列表，便于前端渲染按钮")
    private java.util.List<String> actions;
}
