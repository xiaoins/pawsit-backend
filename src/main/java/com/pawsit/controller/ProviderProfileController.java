package com.pawsit.controller;

import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.provider.ProviderProfileRequest;
import com.pawsit.dto.provider.ProviderProfileVO;
import com.pawsit.dto.provider.ProviderStatsVO;
import com.pawsit.security.RequireRole;
import com.pawsit.service.ProviderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "06. 服务人员中心", description = "服务人员资料与工作台（仅 PROVIDER）")
@RequireRole(UserRole.PROVIDER)
@RestController
@RequestMapping("/api/provider")
@RequiredArgsConstructor
public class ProviderProfileController {

    private final ProviderService providerService;

    @Operation(summary = "我的服务人员资料", description = "含审核状态；未通过审核不能发布场所与服务")
    @GetMapping("/profile")
    public Result<ProviderProfileVO> profile() {
        return Result.ok(providerService.myProfile());
    }

    @Operation(summary = "修改服务人员资料", description = "被驳回后修改会重新进入 PENDING 待审核")
    @PutMapping("/profile")
    public Result<ProviderProfileVO> saveProfile(@Valid @RequestBody ProviderProfileRequest request) {
        return Result.ok(providerService.saveMyProfile(request));
    }

    @Operation(summary = "工作台统计", description = "待接单/待服务/服务中数量、累计收入、评分")
    @GetMapping("/stats")
    public Result<ProviderStatsVO> stats() {
        return Result.ok(providerService.myStats());
    }
}
