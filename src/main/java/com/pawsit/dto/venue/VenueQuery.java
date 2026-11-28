package com.pawsit.dto.venue;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "场所列表查询")
public class VenueQuery {

    @Schema(description = "城市，模糊匹配", example = "上海")
    private String city;

    @Schema(description = "关键词，匹配场所名或地址", example = "浦东")
    private String keyword;

    @Schema(description = "页码，从 1 开始", example = "1")
    private long page = 1;

    @Schema(description = "每页条数", example = "10")
    private long size = 10;
}
