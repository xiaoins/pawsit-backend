package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.admin.AdminProviderQuery;
import com.pawsit.dto.admin.AdminProviderVO;
import com.pawsit.dto.admin.AuditRequest;
import com.pawsit.security.RequireRole;
import com.pawsit.service.ProviderService;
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

@Tag(name = "11. 后台-服务人员审核", description = "仅 ADMIN")
@RequireRole(UserRole.ADMIN)
@RestController
@RequestMapping("/api/admin/providers")
@RequiredArgsConstructor
public class AdminProviderController {

    private final ProviderService providerService;

    @Operation(summary = "服务人员审核列表")
    @GetMapping
    public Result<PageResult<AdminProviderVO>> page(@ParameterObject AdminProviderQuery query) {
        return Result.ok(providerService.adminPage(query));
    }

    @Operation(summary = "审核服务人员", description = "action=APPROVE 通过，action=REJECT 驳回")
    @PostMapping("/{userId}/audit")
    public Result<Void> audit(@PathVariable Long userId, @Valid @RequestBody AuditRequest request) {
        providerService.audit(userId, request);
        return Result.ok();
    }
}
