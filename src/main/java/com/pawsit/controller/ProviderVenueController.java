package com.pawsit.controller;

import com.pawsit.common.PageResult;
import com.pawsit.common.Result;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.venue.VenueRequest;
import com.pawsit.entity.Venue;
import com.pawsit.security.RequireRole;
import com.pawsit.service.VenueService;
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

@Tag(name = "07. 寄养场所管理", description = "服务人员维护自己的寄养场所（仅 PROVIDER，需审核通过）")
@RequireRole(UserRole.PROVIDER)
@RestController
@RequestMapping("/api/provider/venues")
@RequiredArgsConstructor
public class ProviderVenueController {

    private final VenueService venueService;

    @Operation(summary = "我的场所列表")
    @GetMapping
    public Result<PageResult<Venue>> page(@RequestParam(defaultValue = "1") long page,
                                          @RequestParam(defaultValue = "10") long size) {
        return Result.ok(venueService.myPage(page, size));
    }

    @Operation(summary = "新增场所")
    @PostMapping
    public Result<Venue> create(@Valid @RequestBody VenueRequest request) {
        return Result.ok(venueService.create(request));
    }

    @Operation(summary = "修改场所")
    @PutMapping("/{id}")
    public Result<Venue> update(@PathVariable Long id, @Valid @RequestBody VenueRequest request) {
        return Result.ok(venueService.update(id, request));
    }

    @Operation(summary = "删除场所")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        venueService.delete(id);
        return Result.ok();
    }
}
