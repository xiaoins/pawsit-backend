package com.pawsit.dto.pet;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Schema(description = "宠物档案新增/修改")
public class PetRequest {

    @NotBlank(message = "宠物名称不能为空")
    @Size(max = 50, message = "宠物名称过长")
    @Schema(description = "宠物名", example = "豆豆")
    private String name;

    @NotBlank(message = "宠物种类不能为空")
    @Pattern(regexp = "DOG|CAT|OTHER", message = "种类只能是 DOG/CAT/OTHER")
    @Schema(description = "种类", example = "DOG")
    private String species;

    @Schema(description = "品种", example = "柯基")
    private String breed;

    @Pattern(regexp = "MALE|FEMALE|UNKNOWN", message = "性别只能是 MALE/FEMALE/UNKNOWN")
    @Schema(description = "性别", example = "MALE")
    private String gender;

    @Schema(description = "生日", example = "2022-05-01")
    private LocalDate birthday;

    @DecimalMin(value = "0.1", message = "体重过小")
    @DecimalMax(value = "200", message = "体重过大")
    @Schema(description = "体重（kg）", example = "12.5")
    private BigDecimal weight;

    @Schema(description = "是否绝育 1是 0否", example = "1")
    private Integer sterilized;

    @Size(max = 255, message = "疫苗信息过长")
    @Schema(description = "疫苗信息", example = "2025-03 狂犬疫苗")
    private String vaccineInfo;

    @Schema(description = "头像地址")
    private String avatar;

    @Size(max = 500, message = "备注最长 500 字")
    @Schema(description = "备注/习性", example = "怕生，需要慢慢接触")
    private String remark;
}
