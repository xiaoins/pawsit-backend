package com.pawsit.dto.admin;

import com.pawsit.dto.booking.BookingQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "后台订单查询条件")
public class AdminBookingQuery extends BookingQuery {

    @Schema(description = "宠物主人 ID")
    private Long ownerId;

    @Schema(description = "服务人员 ID")
    private Long providerId;

    @Schema(description = "宠物主人手机号或邮箱，模糊匹配")
    private String ownerKeyword;
}
