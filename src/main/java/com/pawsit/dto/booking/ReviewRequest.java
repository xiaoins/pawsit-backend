package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "提交评价请求")
public class ReviewRequest {

    @NotNull(message = "请选择评分")
    @Min(value = 1, message = "评分最低 1 星")
    @Max(value = 5, message = "评分最高 5 星")
    @Schema(description = "评分 1-5", example = "5")
    private Integer rating;

    @Size(max = 500, message = "评价内容最长 500 字")
    @Schema(description = "评价内容", example = "林阿姨照顾得很细心，每天都会发照片")
    private String content;

    @Schema(description = "图片地址，逗号分隔")
    private String images;
}
