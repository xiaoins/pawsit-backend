package com.pawsit.dto.venue;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "寄养场所新增/修改")
public class VenueRequest {

    @NotBlank(message = "场所名称不能为空")
    @Size(max = 100, message = "场所名称过长")
    @Schema(description = "场所名称", example = "林阿姨家庭寄养")
    private String name;

    @NotBlank(message = "城市不能为空")
    @Size(max = 50, message = "城市名称过长")
    @Schema(description = "城市", example = "上海")
    private String city;

    @NotBlank(message = "详细地址不能为空")
    @Size(max = 255, message = "地址过长")
    @Schema(description = "详细地址", example = "浦东新区碧波路 88 号")
    private String address;

    @Size(max = 1000, message = "介绍最长 1000 字")
    @Schema(description = "场所介绍")
    private String description;

    @Schema(description = "图片地址，逗号分隔")
    private String images;

    @Size(max = 500, message = "设施说明过长")
    @Schema(description = "设施，逗号分隔", example = "空调,24小时监控,独立房间")
    private String facilities;

    @Min(value = 1, message = "可容纳数量至少为 1")
    @Max(value = 100, message = "可容纳数量过多")
    @Schema(description = "可同时寄养宠物数", example = "4")
    private Integer capacity;

    @Pattern(regexp = "OPEN|CLOSED", message = "状态只能是 OPEN/CLOSED")
    @Schema(description = "营业状态", example = "OPEN")
    private String status;
}
