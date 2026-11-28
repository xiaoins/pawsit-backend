package com.pawsit.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Schema(description = "服务人员审核详情")
public class AdminProviderVO {

    private Long userId;

    private String nickname;

    private String email;

    private String phone;

    private String avatar;

    private String realName;

    private String idCard;

    private Integer experienceYears;

    private String intro;

    private String certifications;

    private String serviceArea;

    private String auditStatus;

    private String auditRemark;

    private BigDecimal ratingAvg;

    private Integer ratingCount;

    private Integer orderCount;

    private LocalDateTime createTime;
}
