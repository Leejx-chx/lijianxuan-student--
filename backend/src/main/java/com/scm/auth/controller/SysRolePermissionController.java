package com.scm.auth.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.auth.dto.SysRolePermissionCreateRequest;
import com.scm.auth.dto.SysRolePermissionUpdateRequest;
import com.scm.auth.entity.SysRolePermission;
import com.scm.auth.service.SysRolePermissionService;
import com.scm.common.response.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "角色权限关联")
@RestController
@RequestMapping("/api/system/role-permissions")
public class SysRolePermissionController {

    private final SysRolePermissionService sysRolePermissionService;

    public SysRolePermissionController(SysRolePermissionService sysRolePermissionService) {
        this.sysRolePermissionService = sysRolePermissionService;
    }

    @Operation(summary = "创建角色权限关联")
    @PostMapping
    public Result<SysRolePermission> create(@Valid @RequestBody SysRolePermissionCreateRequest request) {
        return Result.success(sysRolePermissionService.createRolePermission(request));
    }

    @Operation(summary = "更新角色权限关联")
    @PutMapping("/{id}")
    public Result<SysRolePermission> update(@PathVariable Long id,
                                            @Valid @RequestBody SysRolePermissionUpdateRequest request) {
        return Result.success(sysRolePermissionService.updateRolePermission(id, request));
    }

    @Operation(summary = "删除角色权限关联")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(sysRolePermissionService.deleteRolePermission(id));
    }

    @Operation(summary = "分页查询角色权限关联")
    @GetMapping
    public Result<IPage<SysRolePermission>> page(@RequestParam(defaultValue = "1") long current,
                                                 @RequestParam(defaultValue = "10") long size) {
        return Result.success(sysRolePermissionService.pageRolePermissions(current, size));
    }

    @Operation(summary = "查询角色权限关联详情")
    @GetMapping("/{id}")
    public Result<SysRolePermission> getById(@PathVariable Long id) {
        return Result.success(sysRolePermissionService.getById(id));
    }
}
