package com.pawsit.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Schema(description = "后台用户信息")
public class AdminUserVO {

    private Long id;

    private String email;

    private String phone;

    private String nickname;

    private String avatar;

    private String role;

    private String roleText;

    private Integer status;

    private LocalDateTime createTime;

    @Schema(description = "服务人员审核状态，仅 PROVIDER 有值")
    private String providerAuditStatus;

    @Schema(description = "服务人员平均评分")
    private BigDecimal ratingAvg;

    @Schema(description = "服务人员完成订单数")
    private Integer providerOrderCount;
}
