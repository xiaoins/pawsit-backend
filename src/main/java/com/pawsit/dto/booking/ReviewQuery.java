package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "评价列表查询")
public class ReviewQuery {

    @Schema(description = "服务人员 ID，按人查看评价", example = "2")
    private Long providerId;

    @Schema(description = "服务项目 ID", example = "1")
    private Long serviceItemId;

    private long page = 1;

    private long size = 10;
}
