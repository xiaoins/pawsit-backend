package com.pawsit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("booking")
@Schema(description = "预约订单")
public class Booking extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long ownerId;

    private Long providerId;

    private Long venueId;

    private Long serviceItemId;

    private Long petId;

    private String serviceType;

    private String serviceName;

    private LocalDate startDate;

    private LocalDate endDate;

    private Integer days;

    private Integer visitsPerDay;

    private String timeSlot;

    private BigDecimal unitPrice;

    private BigDecimal baseAmount;

    private BigDecimal serviceFee;

    private BigDecimal totalAmount;

    @Schema(description = "PENDING_PAYMENT/PENDING_ACCEPT/ACCEPTED/IN_SERVICE/PENDING_CONFIRM/COMPLETED/CANCELLED/REFUNDED")
    private String status;

    private String remark;

    private String payChannel;

    private LocalDateTime paidTime;

    private LocalDateTime acceptTime;

    private LocalDateTime checkinTime;

    private LocalDateTime completeTime;

    private LocalDateTime confirmTime;

    private LocalDateTime cancelTime;

    private String cancelReason;
}
