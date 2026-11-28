package com.pawsit.dto.provider;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "公开的服务人员信息")
public class ProviderVO {

    private Long userId;

    private String nickname;

    private String avatar;

    private String realName;

    private Integer experienceYears;

    private String intro;

    private String serviceArea;

    private String certifications;

    private BigDecimal ratingAvg;

    private Integer ratingCount;

    private Integer orderCount;
}
