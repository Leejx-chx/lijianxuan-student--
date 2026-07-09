package com.scm.auth.controller;

import com.scm.auth.dto.RbacAuditLogItem;
import com.scm.auth.dto.RbacCurrentUserProfileResponse;
import com.scm.auth.dto.RbacOverviewResponse;
import com.scm.auth.dto.RbacRolePermissionUpdateRequest;
import com.scm.auth.dto.RbacUserRoleUpdateRequest;
import com.scm.auth.service.RbacPermissionService;
import com.scm.common.response.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@Tag(name = "RBAC权限配置")
@RestController
@RequestMapping("/api/system/rbac")
public class RbacController {

    private final RbacPermissionService rbacPermissionService;

    public RbacController(RbacPermissionService rbacPermissionService) {
        this.rbacPermissionService = rbacPermissionService;
    }

    @Operation(summary = "查询当前登录用户权限编码")
    @GetMapping("/current-permissions")
    public Result<Set<String>> currentPermissions() {
        return Result.success(rbacPermissionService.getCurrentPermissionCodes());
    }

    @Operation(summary = "查询当前登录用户RBAC画像")
    @GetMapping("/current-profile")
    public Result<RbacCurrentUserProfileResponse> currentProfile() {
        return Result.success(rbacPermissionService.getCurrentUserProfile());
    }

    @Operation(summary = "查询RBAC配置总览")
    @PreAuthorize("@rbacPermissionService.hasPermission('system:rbac:manage')")
    @GetMapping("/overview")
    public Result<RbacOverviewResponse> overview() {
        return Result.success(rbacPermissionService.getOverview());
    }

    @Operation(summary = "查询RBAC变更日志")
    @PreAuthorize("@rbacPermissionService.hasPermission('system:rbac:manage')")
    @GetMapping("/audit-logs")
    public Result<List<RbacAuditLogItem>> auditLogs() {
        return Result.success(rbacPermissionService.getAuditLogs(12));
    }

    @Operation(summary = "删除最近一条RBAC变更日志")
    @PreAuthorize("@rbacPermissionService.hasPermission('system:rbac:manage')")
    @DeleteMapping("/audit-logs/latest")
    public Result<Boolean> deleteLatestAuditLog() {
        return Result.success(rbacPermissionService.deleteLatestAuditLog());
    }

    @Operation(summary = "替换角色权限配置")
    @PreAuthorize("@rbacPermissionService.hasPermission('system:rbac:manage')")
    @PutMapping("/roles/{roleId}/permissions")
    public Result<Boolean> replaceRolePermissions(@PathVariable Long roleId,
                                                  @Valid @RequestBody RbacRolePermissionUpdateRequest request) {
        rbacPermissionService.replaceRolePermissions(roleId, request.getPermissionIds());
        return Result.success(true);
    }

    @Operation(summary = "替换用户角色配置")
    @PreAuthorize("@rbacPermissionService.hasPermission('system:rbac:manage')")
    @PutMapping("/users/{userId}/roles")
    public Result<Boolean> replaceUserRoles(@PathVariable Long userId,
                                            @Valid @RequestBody RbacUserRoleUpdateRequest request) {
        rbacPermissionService.replaceUserRoles(userId, request.getRoleIds());
        return Result.success(true);
    }
}
