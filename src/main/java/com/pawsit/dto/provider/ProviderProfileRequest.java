package com.pawsit.dto.provider;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "服务人员资料提交/修改")
public class ProviderProfileRequest {

    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 50, message = "姓名过长")
    @Schema(description = "真实姓名", example = "林慧")
    private String realName;

    @Size(max = 30, message = "身份证号过长")
    @Schema(description = "身份证号", example = "310101199001011234")
    private String idCard;

    @Min(value = 0, message = "从业年限不能为负")
    @Schema(description = "从业年限", example = "5")
    private Integer experienceYears;

    @Size(max = 1000, message = "介绍最长 1000 字")
    @Schema(description = "个人介绍")
    private String intro;

    @Schema(description = "资质证书图片，逗号分隔")
    private String certifications;

    @Size(max = 200, message = "服务区域过长")
    @Schema(description = "服务区域", example = "上海市浦东新区")
    private String serviceArea;
}
