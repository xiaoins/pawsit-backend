package com.pawsit.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "服务人员审核请求")
public class AuditRequest {

    @NotBlank(message = "审核结果不能为空")
    @Pattern(regexp = "APPROVE|REJECT", message = "审核结果只能是 APPROVE/REJECT")
    @Schema(description = "审核结果", example = "APPROVE")
    private String action;

    @Size(max = 255, message = "审核备注过长")
    @Schema(description = "审核备注", example = "资料齐全，审核通过")
    private String remark;
}
