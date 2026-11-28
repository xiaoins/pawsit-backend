package com.pawsit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("venue")
@Schema(description = "寄养场所")
public class Venue extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long providerId;

    private String name;

    private String city;

    private String address;

    private String description;

    private String images;

    private String facilities;

    private Integer capacity;

    @Schema(description = "OPEN/CLOSED")
    private String status;

    @TableLogic
    private Integer deleted;
}
