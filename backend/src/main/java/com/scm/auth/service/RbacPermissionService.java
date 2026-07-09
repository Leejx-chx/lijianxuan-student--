package com.scm.auth.service;

import com.scm.auth.dto.RbacOverviewResponse;
import com.scm.auth.dto.RbacAuditLogItem;
import com.scm.auth.dto.RbacCurrentUserProfileResponse;

import java.util.List;
import java.util.Set;

public interface RbacPermissionService {

    boolean hasPermission(String permissionCode);

    Set<String> getCurrentPermissionCodes();

    Set<String> getPermissionCodesByUser(Long userId, String fallbackRoleCode);

    RbacOverviewResponse getOverview();

    List<RbacAuditLogItem> getAuditLogs(int limit);

    boolean deleteLatestAuditLog();

    RbacCurrentUserProfileResponse getCurrentUserProfile();

    void replaceRolePermissions(Long roleId, List<Long> permissionIds);

    void replaceUserRoles(Long userId, List<Long> roleIds);
}
