package com.pawsit.dto.admin;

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
@Schema(description = "管理员新增/编辑服务项目")
public class AdminServiceRequest {

    @NotNull(message = "请选择所属服务人员")
    private Long providerId;

    @Schema(description = "寄养场所，寄养必填")
    private Long venueId;

    @NotNull(message = "服务类型不能为空")
    @Pattern(regexp = "BOARDING|HOME_FEEDING|DOG_WALK", message = "服务类型不正确")
    private String type;

    @NotBlank(message = "服务名称不能为空")
    @Size(max = 100, message = "服务名称过长")
    private String name;

    @Size(max = 1000, message = "服务说明最长 1000 字")
    private String description;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于 0")
    private BigDecimal price;

    @Min(value = 1, message = "单次时长至少 1 分钟")
    @Max(value = 1440, message = "单次时长过长")
    private Integer durationMinutes;

    @Min(value = 1, message = "最多宠物数至少为 1")
    @Max(value = 10, message = "最多宠物数过多")
    private Integer maxPets;

    private String images;

    @Pattern(regexp = "ON|OFF", message = "状态只能是 ON/OFF")
    private String status;
}
