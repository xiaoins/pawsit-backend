package com.pawsit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("provider_profile")
@Schema(description = "服务人员资料")
public class ProviderProfile extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String realName;

    private String idCard;

    private Integer experienceYears;

    private String intro;

    private String certifications;

    private String serviceArea;

    @Schema(description = "PENDING/APPROVED/REJECTED")
    private String auditStatus;

    private String auditRemark;

    private BigDecimal ratingAvg;

    private Integer ratingCount;

    private Integer orderCount;
}
