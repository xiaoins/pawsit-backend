package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.admin.AdminBookingQuery;
import com.pawsit.dto.booking.BookingVO;
import com.pawsit.dto.booking.CancelRequest;
import com.pawsit.security.RequireRole;
import com.pawsit.service.AdminService;
import com.pawsit.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Tag(name = "12. 后台-订单管理", description = "全平台订单查询与 Excel 导出（仅 ADMIN）")
@RequireRole(UserRole.ADMIN)
@RestController
@RequestMapping("/api/admin/bookings")
@RequiredArgsConstructor
public class AdminBookingController {

    private final BookingService bookingService;
    private final AdminService adminService;

    @Operation(summary = "全平台订单列表", description = "支持状态、订单号、主人/服务人员、手机号、下单日期范围筛选")
    @GetMapping
    public Result<PageResult<BookingVO>> page(@ParameterObject AdminBookingQuery query) {
        return Result.ok(bookingService.adminPage(query));
    }

    @Operation(summary = "管理员取消订单", description = "待支付直接取消；已支付且未开始服务模拟退款")
    @PostMapping("/{id}/cancel")
    public Result<BookingVO> cancel(@PathVariable Long id,
                                    @Valid @RequestBody(required = false) CancelRequest request) {
        return Result.ok(bookingService.adminCancel(id, request == null ? new CancelRequest() : request));
    }

    @Operation(summary = "导出订单 Excel", description = "导出当前筛选条件下的订单，最多 20000 条")
    @GetMapping("/export")
    public ResponseEntity<Resource> export(@ParameterObject AdminBookingQuery query) {
        byte[] data = adminService.exportBookings(query);
        String fileName = "pawsit-orders-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".xlsx";
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .contentLength(data.length)
                .body(new ByteArrayResource(data));
    }
}
