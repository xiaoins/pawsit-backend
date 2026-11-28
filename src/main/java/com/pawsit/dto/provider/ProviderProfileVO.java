package com.pawsit.dto.provider;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "服务人员资料")
public class ProviderProfileVO {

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
