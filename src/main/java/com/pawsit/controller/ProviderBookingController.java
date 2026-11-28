package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.booking.BookingQuery;
import com.pawsit.dto.booking.BookingVO;
import com.pawsit.dto.booking.CancelRequest;
import com.pawsit.dto.booking.FeedingRecordRequest;
import com.pawsit.entity.FeedingRecord;
import com.pawsit.security.RequireRole;
import com.pawsit.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "09. 服务订单处理", description = "接单、签到、喂养记录、完成（仅 PROVIDER）")
@RequireRole(UserRole.PROVIDER)
@RestController
@RequestMapping("/api/provider/bookings")
@RequiredArgsConstructor
public class ProviderBookingController {

    private final BookingService bookingService;

    @Operation(summary = "我的接单列表", description = "按状态筛选，例如 PENDING_ACCEPT 待接单")
    @GetMapping
    public Result<PageResult<BookingVO>> page(@ParameterObject BookingQuery query) {
        return Result.ok(bookingService.providerPage(query));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<BookingVO> detail(@PathVariable Long id) {
        return Result.ok(bookingService.providerDetail(id));
    }

    @Operation(summary = "接单", description = "PENDING_ACCEPT -> ACCEPTED，使用条件更新防止并发重复接单")
    @PostMapping("/{id}/accept")
    public Result<BookingVO> accept(@PathVariable Long id) {
        return Result.ok(bookingService.accept(id));
    }

    @Operation(summary = "拒单", description = "PENDING_ACCEPT -> REFUNDED，模拟原路退款")
    @PostMapping("/{id}/reject")
    public Result<BookingVO> reject(@PathVariable Long id,
                                    @Valid @RequestBody(required = false) CancelRequest request) {
        return Result.ok(bookingService.reject(id, request == null ? new CancelRequest() : request));
    }

    @Operation(summary = "服务签到", description = "到达开始日期后可签到，ACCEPTED -> IN_SERVICE")
    @PostMapping("/{id}/checkin")
    public Result<BookingVO> checkin(@PathVariable Long id) {
        return Result.ok(bookingService.checkin(id));
    }

    @Operation(summary = "新增喂养记录", description = "签到后可记录，可附带照片与体重")
    @PostMapping("/{id}/records")
    public Result<FeedingRecord> addRecord(@PathVariable Long id,
                                           @Valid @RequestBody FeedingRecordRequest request) {
        return Result.ok(bookingService.addRecord(id, request));
    }

    @Operation(summary = "查看喂养记录")
    @GetMapping("/{id}/records")
    public Result<List<FeedingRecord>> records(@PathVariable Long id) {
        return Result.ok(bookingService.records(id));
    }

    @Operation(summary = "完成服务", description = "需至少一条喂养记录，IN_SERVICE -> PENDING_CONFIRM，等待主人确认")
    @PostMapping("/{id}/complete")
    public Result<BookingVO> complete(@PathVariable Long id) {
        return Result.ok(bookingService.complete(id));
    }
}
