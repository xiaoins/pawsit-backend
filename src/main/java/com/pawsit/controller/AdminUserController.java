package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.admin.AdminUserCreateRequest;
import com.pawsit.dto.admin.AdminUserQuery;
import com.pawsit.dto.admin.AdminUserUpdateRequest;
import com.pawsit.dto.admin.AdminUserVO;
import com.pawsit.dto.admin.UserStatusRequest;
import com.pawsit.security.RequireRole;
import com.pawsit.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "10. 后台-用户管理", description = "仅 ADMIN")
@RequireRole(UserRole.ADMIN)
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminService adminService;

    @Operation(summary = "用户列表", description = "支持按角色、状态、手机号/邮箱/昵称筛选")
    @GetMapping
    public Result<PageResult<AdminUserVO>> page(@ParameterObject AdminUserQuery query) {
        return Result.ok(adminService.users(query));
    }

    @Operation(summary = "新增用户", description = "可创建宠物主人、服务人员或管理员；服务人员资料默认已审核")
    @PostMapping
    public Result<AdminUserVO> create(@Valid @RequestBody AdminUserCreateRequest request) {
        return Result.ok(adminService.createUser(request));
    }

    @Operation(summary = "编辑用户", description = "修改昵称、手机号、邮箱；手机号/邮箱不能与其他账号重复")
    @PutMapping("/{id}")
    public Result<AdminUserVO> update(@PathVariable Long id,
                                      @Valid @RequestBody AdminUserUpdateRequest request) {
        return Result.ok(adminService.updateUser(id, request));
    }

    @Operation(summary = "删除用户", description = "存在宠物/订单/场所/服务等关联数据时禁止删除，可改为禁用")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminService.deleteUser(id);
        return Result.ok();
    }

    @Operation(summary = "启用/禁用用户", description = "禁用后该用户现有 token 立即失效")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest request) {
        adminService.updateUserStatus(id, request.getStatus());
        return Result.ok();
    }
}
