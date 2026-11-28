package com.pawsit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("feeding_record")
public class FeedingRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long bookingId;

    private Long providerId;

    private LocalDateTime recordTime;

    private String content;

    private String foodAmount;

    private String water;

    private String petStatus;

    private BigDecimal weight;

    private String photos;

    private LocalDateTime createTime;
}
