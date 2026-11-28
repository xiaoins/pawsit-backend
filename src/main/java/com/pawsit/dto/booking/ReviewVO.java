package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "服务评价")
public class ReviewVO {

    private Long id;

    private Long bookingId;

    private String orderNo;

    private Long ownerId;

    private String ownerName;

    private String ownerAvatar;

    @Schema(description = "评分 1-5")
    private Integer rating;

    private String content;

    private String images;

    private String reply;

    private LocalDateTime replyTime;

    private LocalDateTime createTime;

    @Schema(description = "评价的服务名称")
    private String serviceName;

    @Schema(description = "评价的宠物名称")
    private String petName;
}
