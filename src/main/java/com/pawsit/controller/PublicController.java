package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.dto.booking.ReviewQuery;
import com.pawsit.dto.booking.ServiceAvailabilityVO;
import com.pawsit.dto.booking.ReviewVO;
import com.pawsit.dto.provider.ProviderVO;
import com.pawsit.dto.service.ServiceQuery;
import com.pawsit.dto.venue.VenueQuery;
import com.pawsit.entity.ServiceItem;
import com.pawsit.entity.Venue;
import com.pawsit.service.AvailabilityService;
import com.pawsit.service.BookingService;
import com.pawsit.service.ProviderService;
import com.pawsit.service.ServiceItemService;
import com.pawsit.service.VenueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "04. 公开浏览", description = "无需登录：场所、服务项目、服务人员、评价")
@SecurityRequirements
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final VenueService venueService;
    private final ServiceItemService serviceItemService;
    private final ProviderService providerService;
    private final BookingService bookingService;
    private final AvailabilityService availabilityService;

    @Operation(summary = "寄养场所列表（仅营业中）")
    @GetMapping("/venues")
    public Result<PageResult<Venue>> venues(@ParameterObject VenueQuery query) {
        return Result.ok(venueService.publicPage(query));
    }

    @Operation(summary = "寄养场所详情")
    @GetMapping("/venues/{id}")
    public Result<Venue> venue(@PathVariable Long id) {
        return Result.ok(venueService.publicDetail(id));
    }

    @Operation(summary = "服务项目列表（仅已上架）", description = "支持按类型/场所/服务人员/价格区间筛选")
    @GetMapping("/services")
    public Result<PageResult<ServiceItem>> services(@ParameterObject ServiceQuery query) {
        return Result.ok(serviceItemService.publicPage(query));
    }

    @Operation(summary = "服务项目详情")
    @GetMapping("/services/{id}")
    public Result<ServiceItem> service(@PathVariable Long id) {
        return Result.ok(serviceItemService.publicDetail(id));
    }

    @Operation(summary = "服务可预约时段与容量",
            description = "寄养返回每日剩余床位；上门/遛狗返回每日 30 分钟时段的占用情况，供前端禁用不可选时间")
    @GetMapping("/services/{id}/availability")
    public Result<ServiceAvailabilityVO> availability(
            @PathVariable Long id,
            @Parameter(description = "开始日期，默认今天") @RequestParam(required = false) LocalDate startDate,
            @Parameter(description = "结束日期，默认开始日期后 13 天") @RequestParam(required = false) LocalDate endDate) {
        return Result.ok(availabilityService.availability(id, startDate, endDate));
    }

    @Operation(summary = "服务人员列表（仅审核通过）")
    @GetMapping("/providers")
    public Result<PageResult<ProviderVO>> providers(
            @Parameter(description = "关键词，匹配姓名/服务区域/介绍") @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.ok(providerService.publicPage(keyword, page, size));
    }

    @Operation(summary = "服务人员详情")
    @GetMapping("/providers/{userId}")
    public Result<ProviderVO> provider(@PathVariable Long userId) {
        return Result.ok(providerService.publicDetail(userId));
    }

    @Operation(summary = "评价列表", description = "可按服务人员或服务项目筛选，用于展示口碑")
    @GetMapping("/reviews")
    public Result<PageResult<ReviewVO>> reviews(@ParameterObject ReviewQuery query) {
        return Result.ok(bookingService.publicReviews(query));
    }
}
