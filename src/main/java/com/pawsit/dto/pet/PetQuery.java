package com.pawsit.dto.pet;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "宠物列表查询")
public class PetQuery {

    @Schema(description = "关键词，匹配宠物名/品种")
    private String keyword;

    private long page = 1;

    private long size = 10;
}
