package com.pawsit.dto.service;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "服务项目新增/修改")
public class ServiceItemRequest {

    @Schema(description = "所属寄养场所 ID，上门服务可不填", example = "1")
    private Long venueId;

    @NotNull(message = "服务类型不能为空")
    @Pattern(regexp = "BOARDING|HOME_FEEDING|DOG_WALK", message = "服务类型不正确")
    @Schema(description = "BOARDING 寄养 / HOME_FEEDING 上门喂养 / DOG_WALK 遛狗", example = "BOARDING")
    private String type;

    @NotBlank(message = "服务名称不能为空")
    @Size(max = 100, message = "服务名称过长")
    @Schema(description = "服务名称", example = "家庭式寄养")
    private String name;

    @Size(max = 1000, message = "服务说明最长 1000 字")
    @Schema(description = "服务说明")
    private String description;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于 0")
    @Schema(description = "单价：寄养按天，上门/遛狗按次", example = "68.00")
    private BigDecimal price;

    @Min(value = 1, message = "单次时长至少 1 分钟")
    @Max(value = 1440, message = "单次时长过长")
    @Schema(description = "单次服务时长（分钟）", example = "60")
    private Integer durationMinutes;

    @Min(value = 1, message = "最多宠物数至少为 1")
    @Max(value = 10, message = "最多宠物数过多")
    @Schema(description = "单订单最多宠物数", example = "1")
    private Integer maxPets;

    @Schema(description = "图片地址，逗号分隔")
    private String images;

    @Pattern(regexp = "ON|OFF", message = "状态只能是 ON/OFF")
    @Schema(description = "上架状态", example = "ON")
    private String status;
}
