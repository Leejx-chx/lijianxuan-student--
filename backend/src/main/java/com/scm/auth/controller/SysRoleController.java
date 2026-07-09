package com.scm.auth.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.auth.dto.SysRoleCreateRequest;
import com.scm.auth.dto.SysRoleUpdateRequest;
import com.scm.auth.entity.SysRole;
import com.scm.auth.service.SysRoleService;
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

@Tag(name = "角色管理")
@RestController
@RequestMapping("/api/system/roles")
@PreAuthorize("@rbacPermissionService.hasPermission('system:rbac:manage')")
public class SysRoleController {

    private final SysRoleService sysRoleService;

    public SysRoleController(SysRoleService sysRoleService) {
        this.sysRoleService = sysRoleService;
    }

    @Operation(summary = "创建角色")
    @PostMapping
    public Result<SysRole> create(@Valid @RequestBody SysRoleCreateRequest request) {
        return Result.success(sysRoleService.createRole(request));
    }

    @Operation(summary = "更新角色")
    @PutMapping("/{id}")
    public Result<SysRole> update(@PathVariable Long id, @Valid @RequestBody SysRoleUpdateRequest request) {
        return Result.success(sysRoleService.updateRole(id, request));
    }

    @Operation(summary = "删除角色")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(sysRoleService.deleteRole(id));
    }

    @Operation(summary = "分页查询角色")
    @GetMapping
    public Result<IPage<SysRole>> page(@RequestParam(defaultValue = "1") long current,
                                       @RequestParam(defaultValue = "10") long size,
                                       @RequestParam(required = false) String keyword) {
        return Result.success(sysRoleService.pageRoles(current, size, keyword));
    }

    @Operation(summary = "查询角色详情")
    @GetMapping("/{id}")
    public Result<SysRole> getById(@PathVariable Long id) {
        return Result.success(sysRoleService.getById(id));
    }
}
