package com.pawsit.dto.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "取消订单请求")
public class CancelRequest {

    @Size(max = 200, message = "取消原因过长")
    @Schema(description = "取消原因", example = "临时改变行程")
    private String reason;
}
