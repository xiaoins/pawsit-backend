package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.pet.PetQuery;
import com.pawsit.dto.pet.PetRequest;
import com.pawsit.entity.Pet;
import com.pawsit.security.RequireRole;
import com.pawsit.service.PetService;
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

@Tag(name = "03. 宠物档案", description = "宠物主人的宠物管理（仅 OWNER）")
@RequireRole(UserRole.OWNER)
@RestController
@RequestMapping("/api/pets")
@RequiredArgsConstructor
public class PetController {

    private final PetService petService;

    @Operation(summary = "我的宠物列表")
    @GetMapping
    public Result<PageResult<Pet>> page(@ParameterObject PetQuery query) {
        return Result.ok(petService.page(query));
    }

    @Operation(summary = "宠物详情")
    @GetMapping("/{id}")
    public Result<Pet> detail(@PathVariable Long id) {
        return Result.ok(petService.detail(id));
    }

    @Operation(summary = "新增宠物")
    @PostMapping
    public Result<Pet> create(@Valid @RequestBody PetRequest request) {
        return Result.ok(petService.create(request));
    }

    @Operation(summary = "修改宠物")
    @PutMapping("/{id}")
    public Result<Pet> update(@PathVariable Long id, @Valid @RequestBody PetRequest request) {
        return Result.ok(petService.update(id, request));
    }

    @Operation(summary = "删除宠物")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        petService.delete(id);
        return Result.ok();
    }
}
