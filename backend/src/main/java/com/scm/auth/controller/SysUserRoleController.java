package com.scm.auth.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.auth.dto.SysUserRoleCreateRequest;
import com.scm.auth.dto.SysUserRoleUpdateRequest;
import com.scm.auth.entity.SysUserRole;
import com.scm.auth.service.SysUserRoleService;
import com.scm.common.response.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "用户角色关联")
@RestController
@RequestMapping("/api/system/user-roles")
public class SysUserRoleController {

    private final SysUserRoleService sysUserRoleService;

    public SysUserRoleController(SysUserRoleService sysUserRoleService) {
        this.sysUserRoleService = sysUserRoleService;
    }

    @Operation(summary = "创建用户角色关联")
    @PostMapping
    public Result<SysUserRole> create(@Valid @RequestBody SysUserRoleCreateRequest request) {
        return Result.success(sysUserRoleService.createUserRole(request));
    }

    @Operation(summary = "更新用户角色关联")
    @PutMapping("/{id}")
    public Result<SysUserRole> update(@PathVariable Long id, @Valid @RequestBody SysUserRoleUpdateRequest request) {
        return Result.success(sysUserRoleService.updateUserRole(id, request));
    }

    @Operation(summary = "删除用户角色关联")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(sysUserRoleService.deleteUserRole(id));
    }

    @Operation(summary = "分页查询用户角色关联")
    @GetMapping
    public Result<IPage<SysUserRole>> page(@RequestParam(defaultValue = "1") long current,
                                           @RequestParam(defaultValue = "10") long size) {
        return Result.success(sysUserRoleService.pageUserRoles(current, size));
    }

    @Operation(summary = "查询用户角色关联详情")
    @GetMapping("/{id}")
    public Result<SysUserRole> getById(@PathVariable Long id) {
        return Result.success(sysUserRoleService.getById(id));
    }
}
