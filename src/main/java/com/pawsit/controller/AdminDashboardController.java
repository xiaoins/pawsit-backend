package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.admin.AdminVenueRequest;
import com.pawsit.dto.admin.StatisticsVO;
import com.pawsit.entity.Venue;
import com.pawsit.security.RequireRole;
import com.pawsit.service.AdminCatalogService;
import com.pawsit.service.AdminService;
import com.pawsit.service.VenueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "13. 后台-平台统计与场所", description = "仅 ADMIN")
@RequireRole(UserRole.ADMIN)
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminService adminService;
    private final VenueService venueService;
    private final AdminCatalogService adminCatalogService;

    @Operation(summary = "平台运营统计", description = "用户数、订单数、GMV、待审核数、订单状态分布")
    @GetMapping("/statistics")
    public Result<StatisticsVO> statistics() {
        return Result.ok(adminService.statistics());
    }

    @Operation(summary = "全部寄养场所")
    @GetMapping("/venues")
    public Result<PageResult<Venue>> venues(
            @Parameter(description = "关键词，匹配名称/地址/城市") @RequestParam(required = false) String keyword,
            @Parameter(description = "状态 OPEN/CLOSED") @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.ok(venueService.adminPage(keyword, status, page, size));
    }

    @Operation(summary = "新增寄养场所", description = "仅能为已审核通过的服务人员创建")
    @PostMapping("/venues")
    public Result<Venue> createVenue(@Valid @RequestBody AdminVenueRequest request) {
        return Result.ok(adminCatalogService.createVenue(request));
    }

    @Operation(summary = "编辑寄养场所")
    @PutMapping("/venues/{id}")
    public Result<Venue> updateVenue(@PathVariable Long id, @Valid @RequestBody AdminVenueRequest request) {
        return Result.ok(adminCatalogService.updateVenue(id, request));
    }

    @Operation(summary = "删除寄养场所", description = "存在服务项目或进行中订单时禁止删除")
    @DeleteMapping("/venues/{id}")
    public Result<Void> deleteVenue(@PathVariable Long id) {
        adminCatalogService.deleteVenue(id);
        return Result.ok();
    }

    @Operation(summary = "关闭/开放场所", description = "用于平台风控，关闭后不可被预约")
    @PutMapping("/venues/{id}/status")
    public Result<Void> venueStatus(@PathVariable Long id,
                                    @Parameter(description = "OPEN/CLOSED") @RequestParam String status) {
        venueService.adminUpdateStatus(id, status);
        return Result.ok();
    }
}
