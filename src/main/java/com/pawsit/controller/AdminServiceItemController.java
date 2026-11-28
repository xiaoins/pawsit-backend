package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.admin.AdminServiceRequest;
import com.pawsit.entity.ServiceItem;
import com.pawsit.security.RequireRole;
import com.pawsit.service.AdminCatalogService;
import io.swagger.v3.oas.annotations.Operation;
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

@Tag(name = "14. 后台-服务项目管理", description = "仅 ADMIN")
@RequireRole(UserRole.ADMIN)
@RestController
@RequestMapping("/api/admin/services")
@RequiredArgsConstructor
public class AdminServiceItemController {

    private final AdminCatalogService adminCatalogService;

    @Operation(summary = "全部服务项目")
    @GetMapping
    public Result<PageResult<ServiceItem>> page(@RequestParam(required = false) String type,
                                                @RequestParam(required = false) Long providerId,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        return Result.ok(adminCatalogService.services(type, providerId, status, page, size));
    }

    @Operation(summary = "新增服务项目", description = "仅能为已审核通过的服务人员创建；寄养必须绑定其场所")
    @PostMapping
    public Result<ServiceItem> create(@Valid @RequestBody AdminServiceRequest request) {
        return Result.ok(adminCatalogService.createService(request));
    }

    @Operation(summary = "编辑服务项目")
    @PutMapping("/{id}")
    public Result<ServiceItem> update(@PathVariable Long id, @Valid @RequestBody AdminServiceRequest request) {
        return Result.ok(adminCatalogService.updateService(id, request));
    }

    @Operation(summary = "删除服务项目", description = "存在进行中订单时禁止删除，可先下架")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminCatalogService.deleteService(id);
        return Result.ok();
    }
}
