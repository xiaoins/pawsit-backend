package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.booking.BookingCreateRequest;
import com.pawsit.dto.booking.BookingQuery;
import com.pawsit.dto.booking.BookingVO;
import com.pawsit.dto.booking.CancelRequest;
import com.pawsit.dto.booking.PayRequest;
import com.pawsit.dto.booking.QuoteRequest;
import com.pawsit.dto.booking.QuoteResponse;
import com.pawsit.dto.booking.ReviewRequest;
import com.pawsit.dto.booking.ReviewVO;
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

@Tag(name = "05. 预约订单（宠物主人）", description = "试算、下单、支付、取消、确认、评价（仅 OWNER）")
@RequireRole(UserRole.OWNER)
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @Operation(summary = "费用试算", description = "服务端按服务项目单价、日期、每日次数计算金额，不信任前端金额")
    @PostMapping("/quote")
    public Result<QuoteResponse> quote(@Valid @RequestBody QuoteRequest request) {
        return Result.ok(bookingService.quote(request));
    }

    @Operation(summary = "创建预约订单", description = "创建后状态为 PENDING_PAYMENT，需在支付超时时间内完成支付")
    @PostMapping
    public Result<BookingVO> create(@Valid @RequestBody BookingCreateRequest request) {
        return Result.ok(bookingService.create(request));
    }

    @Operation(summary = "我的订单列表", description = "支持按状态、订单号筛选")
    @GetMapping
    public Result<PageResult<BookingVO>> page(@ParameterObject BookingQuery query) {
        return Result.ok(bookingService.myPage(query));
    }

    @Operation(summary = "订单详情", description = "响应中的 actions 字段给出当前可执行操作")
    @GetMapping("/{id}")
    public Result<BookingVO> detail(@PathVariable Long id) {
        return Result.ok(bookingService.myDetail(id));
    }

    @Operation(summary = "支付（模拟）", description = "模拟支付成功后订单进入待接单状态，并生成支付流水")
    @PostMapping("/{id}/pay")
    public Result<BookingVO> pay(@PathVariable Long id, @Valid @RequestBody(required = false) PayRequest request) {
        return Result.ok(bookingService.pay(id, request == null ? new PayRequest() : request));
    }

    @Operation(summary = "取消订单", description = "未支付直接取消；已支付且未开始服务则模拟退款")
    @PostMapping("/{id}/cancel")
    public Result<BookingVO> cancel(@PathVariable Long id, @Valid @RequestBody(required = false) CancelRequest request) {
        return Result.ok(bookingService.cancel(id, request == null ? new CancelRequest() : request));
    }

    @Operation(summary = "确认服务完成", description = "服务人员提交完成后，主人确认订单结束")
    @PostMapping("/{id}/confirm")
    public Result<BookingVO> confirm(@PathVariable Long id) {
        return Result.ok(bookingService.confirm(id));
    }

    @Operation(summary = "提交评价", description = "订单完成后可评价一次，评价会刷新服务人员平均分")
    @PostMapping("/{id}/review")
    public Result<ReviewVO> review(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return Result.ok(bookingService.review(id, request));
    }

    @Operation(summary = "查看喂养记录", description = "主人与服务人员均可查看")
    @GetMapping("/{id}/records")
    public Result<List<FeedingRecord>> records(@PathVariable Long id) {
        return Result.ok(bookingService.records(id));
    }
}
