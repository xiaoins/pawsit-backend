package com.pawsit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("service_item")
@Schema(description = "服务项目")
public class ServiceItem extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long providerId;

    private Long venueId;

    @Schema(description = "BOARDING/HOME_FEEDING/DOG_WALK")
    private String type;

    private String name;

    private String description;

    private BigDecimal price;

    @Schema(description = "DAY/次")
    private String unit;

    private Integer durationMinutes;

    private Integer maxPets;

    private String images;

    @Schema(description = "ON/OFF")
    private String status;

    @TableLogic
    private Integer deleted;
}
