package com.pawsit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pet")
@Schema(description = "宠物档案")
public class Pet extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long ownerId;

    private String name;

    @Schema(description = "DOG/CAT/OTHER")
    private String species;

    private String breed;

    @Schema(description = "MALE/FEMALE/UNKNOWN")
    private String gender;

    private LocalDate birthday;

    private BigDecimal weight;

    private Integer sterilized;

    private String vaccineInfo;

    private String avatar;

    private String remark;

    @TableLogic
    private Integer deleted;
}
