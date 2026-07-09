package com.scm.auth.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.auth.dto.SysUserCreateRequest;
import com.scm.auth.dto.SysUserUpdateRequest;
import com.scm.auth.entity.SysUser;
import com.scm.auth.service.SysUserService;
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

@Tag(name = "用户管理")
@RestController
@RequestMapping("/api/system/users")
@PreAuthorize("@rbacPermissionService.hasPermission('system:rbac:manage')")
public class SysUserController {

    private final SysUserService sysUserService;

    public SysUserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    @Operation(summary = "创建系统用户")
    @PostMapping
    public Result<SysUser> create(@Valid @RequestBody SysUserCreateRequest request) {
        return Result.success(sysUserService.createUser(request));
    }

    @Operation(summary = "更新系统用户")
    @PutMapping("/{id}")
    public Result<SysUser> update(@PathVariable Long id, @Valid @RequestBody SysUserUpdateRequest request) {
        return Result.success(sysUserService.updateUser(id, request));
    }

    @Operation(summary = "重置用户密码为 123456")
    @PutMapping("/{id}/reset-password")
    public Result<Boolean> resetPassword(@PathVariable Long id) {
        sysUserService.resetPasswordToDefault(id);
        return Result.success(true);
    }

    @Operation(summary = "分页查询系统用户")
    @GetMapping
    public Result<IPage<SysUser>> page(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        return Result.success(sysUserService.pageUsers(current, size, keyword));
    }

    @Operation(summary = "查询用户详情")
    @GetMapping("/{id}")
    public Result<SysUser> getById(@PathVariable Long id) {
        return Result.success(sysUserService.getById(id));
    }

    @Operation(summary = "删除系统用户")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(sysUserService.deleteUser(id));
    }
}
