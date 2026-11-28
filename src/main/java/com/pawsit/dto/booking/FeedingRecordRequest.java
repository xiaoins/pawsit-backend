package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Schema(description = "新增喂养记录请求")
public class FeedingRecordRequest {

    @NotBlank(message = "喂养内容不能为空")
    @Size(max = 500, message = "喂养内容最长 500 字")
    @Schema(description = "本次服务内容", example = "喂了 80g 猫粮，换了新鲜水，铲屎完成")
    private String content;

    @Size(max = 50, message = "喂食量描述过长")
    @Schema(description = "喂食量", example = "80g")
    private String foodAmount;

    @Size(max = 50, message = "饮水情况描述过长")
    @Schema(description = "饮水情况", example = "正常")
    private String water;

    @Size(max = 255, message = "宠物状态描述过长")
    @Schema(description = "宠物状态", example = "精神好，排便正常")
    private String petStatus;

    @DecimalMin(value = "0.1", message = "体重过小")
    @DecimalMax(value = "200", message = "体重过大")
    @Schema(description = "体重（kg）", example = "4.2")
    private BigDecimal weight;

    @Schema(description = "照片地址，逗号分隔")
    private String photos;

    @Schema(description = "记录时间，默认当前时间", example = "2026-12-01 10:30:00")
    private LocalDateTime recordTime;
}
