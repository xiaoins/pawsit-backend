package com.pawsit.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "管理员新增/编辑寄养场所")
public class AdminVenueRequest {

    @NotNull(message = "请选择所属服务人员")
    private Long providerId;

    @NotBlank(message = "场所名称不能为空")
    @Size(max = 100, message = "场所名称过长")
    private String name;

    @NotBlank(message = "城市不能为空")
    @Size(max = 50, message = "城市名称过长")
    private String city;

    @NotBlank(message = "详细地址不能为空")
    @Size(max = 255, message = "地址过长")
    private String address;

    @Size(max = 1000, message = "介绍最长 1000 字")
    private String description;

    private String images;

    @Size(max = 500, message = "设施说明过长")
    private String facilities;

    @Min(value = 1, message = "可容纳数量至少为 1")
    @Max(value = 100, message = "可容纳数量过多")
    private Integer capacity;

    @Pattern(regexp = "OPEN|CLOSED", message = "状态只能是 OPEN/CLOSED")
    private String status;
}
