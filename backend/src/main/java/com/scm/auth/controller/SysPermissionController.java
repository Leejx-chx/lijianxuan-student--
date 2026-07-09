package com.scm.auth.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.auth.dto.SysPermissionCreateRequest;
import com.scm.auth.dto.SysPermissionUpdateRequest;
import com.scm.auth.entity.SysPermission;
import com.scm.auth.service.SysPermissionService;
import com.scm.common.response.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "权限管理")
@RestController
@RequestMapping("/api/system/permissions")
@PreAuthorize("@rbacPermissionService.hasPermission('system:rbac:manage')")
public class SysPermissionController {

    private final SysPermissionService sysPermissionService;

    public SysPermissionController(SysPermissionService sysPermissionService) {
        this.sysPermissionService = sysPermissionService;
    }

    @Operation(summary = "创建权限")
    @PostMapping
    public Result<SysPermission> create(@Valid @RequestBody SysPermissionCreateRequest request) {
        return Result.success(sysPermissionService.createPermission(request));
    }

    @Operation(summary = "更新权限")
    @PutMapping("/{id}")
    public Result<SysPermission> update(@PathVariable Long id, @Valid @RequestBody SysPermissionUpdateRequest request) {
        return Result.success(sysPermissionService.updatePermission(id, request));
    }

    @Operation(summary = "删除权限")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(sysPermissionService.deletePermission(id));
    }

    @Operation(summary = "分页查询权限")
    @GetMapping
    public Result<IPage<SysPermission>> page(@RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String keyword) {
        return Result.success(sysPermissionService.pagePermissions(current, size, keyword));
    }

    @Operation(summary = "查询权限详情")
    @GetMapping("/{id}")
    public Result<SysPermission> getById(@PathVariable Long id) {
        return Result.success(sysPermissionService.getById(id));
    }
}
