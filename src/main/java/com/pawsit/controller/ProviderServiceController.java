package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.service.ServiceItemRequest;
import com.pawsit.entity.ServiceItem;
import com.pawsit.security.RequireRole;
import com.pawsit.service.ServiceItemService;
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

@Tag(name = "08. 服务项目管理", description = "服务人员维护服务项目（仅 PROVIDER，需审核通过）")
@RequireRole(UserRole.PROVIDER)
@RestController
@RequestMapping("/api/provider/services")
@RequiredArgsConstructor
public class ProviderServiceController {

    private final ServiceItemService serviceItemService;

    @Operation(summary = "我的服务项目列表")
    @GetMapping
    public Result<PageResult<ServiceItem>> page(@RequestParam(required = false) String type,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        return Result.ok(serviceItemService.myPage(type, page, size));
    }

    @Operation(summary = "新增服务项目", description = "寄养必须绑定本人的寄养场所；单价单位由服务类型自动确定")
    @PostMapping
    public Result<ServiceItem> create(@Valid @RequestBody ServiceItemRequest request) {
        return Result.ok(serviceItemService.create(request));
    }

    @Operation(summary = "修改服务项目")
    @PutMapping("/{id}")
    public Result<ServiceItem> update(@PathVariable Long id, @Valid @RequestBody ServiceItemRequest request) {
        return Result.ok(serviceItemService.update(id, request));
    }

    @Operation(summary = "删除服务项目")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        serviceItemService.delete(id);
        return Result.ok();
    }
}
