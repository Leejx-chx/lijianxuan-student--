package com.scm.auth.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.scm.audit.entity.OperationLog;
import com.scm.audit.mapper.OperationLogMapper;
import com.scm.auth.dto.RbacAuditLogItem;
import com.scm.auth.dto.RbacCurrentUserProfileResponse;
import com.scm.auth.dto.RbacOverviewResponse;
import com.scm.auth.entity.SysPermission;
import com.scm.auth.entity.SysRole;
import com.scm.auth.entity.SysRolePermission;
import com.scm.auth.entity.SysUser;
import com.scm.auth.entity.SysUserRole;
import com.scm.auth.mapper.SysPermissionMapper;
import com.scm.auth.mapper.SysRoleMapper;
import com.scm.auth.mapper.SysRolePermissionMapper;
import com.scm.auth.mapper.SysUserMapper;
import com.scm.auth.mapper.SysUserRoleMapper;
import com.scm.auth.security.JwtAuthenticationFilter;
import com.scm.auth.security.RoleCodeNormalizer;
import com.scm.auth.service.RbacPermissionService;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service("rbacPermissionService")
public class RbacPermissionServiceImpl implements RbacPermissionService {

    private static final String ROLE_ACTIVE = "ACTIVE";

    private static final Map<String, Set<String>> DEFAULT_ROLE_PERMISSIONS = Map.of(
            "ADMIN", Set.of("*"),
            "PURCHASER", Set.of(
                    "dashboard:view",
                    "supplier:view",
                    "contract:view",
                    "contract:review",
                    "search:view"
            ),
            "EXECUTIVE", Set.of(
                    "dashboard:view",
                    "dashboard:executive:view"
            ),
            "SUPPLIER", Set.of(
                    "portal:view",
                    "contract:view:self"
            )
    );

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final OperationLogMapper operationLogMapper;

    public RbacPermissionServiceImpl(SysUserMapper sysUserMapper,
                                     SysRoleMapper sysRoleMapper,
                                     SysPermissionMapper sysPermissionMapper,
                                     SysUserRoleMapper sysUserRoleMapper,
                                     SysRolePermissionMapper sysRolePermissionMapper,
                                     OperationLogMapper operationLogMapper) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysPermissionMapper = sysPermissionMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysRolePermissionMapper = sysRolePermissionMapper;
        this.operationLogMapper = operationLogMapper;
    }

    @Override
    public boolean hasPermission(String permissionCode) {
        if (!StringUtils.hasText(permissionCode)) {
            return false;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !(authentication.getPrincipal() instanceof JwtAuthenticationFilter.JwtAuthenticatedUser jwtUser)) {
            return false;
        }

        Set<String> permissions = getPermissionCodesByUser(jwtUser.userId(), jwtUser.role());
        return permissions.contains("*") || permissions.contains(permissionCode);
    }

    @Override
    public Set<String> getCurrentPermissionCodes() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !(authentication.getPrincipal() instanceof JwtAuthenticationFilter.JwtAuthenticatedUser jwtUser)) {
            return Collections.emptySet();
        }
        return getPermissionCodesByUser(jwtUser.userId(), jwtUser.role());
    }

    @Override
    public Set<String> getPermissionCodesByUser(Long userId, String fallbackRoleCode) {
        Set<String> permissionCodes = new LinkedHashSet<>();
        if (userId == null) {
            return mergeDefaultPermissions(permissionCodes, fallbackRoleCode);
        }

        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, userId));
        Set<Long> roleIds = userRoles.stream()
                .map(SysUserRole::getRoleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<Long, SysRole> roleMap = new LinkedHashMap<>();
        if (!roleIds.isEmpty()) {
            List<SysRole> roles = sysRoleMapper.selectBatchIds(roleIds);
            for (SysRole role : roles) {
                if (role != null && ROLE_ACTIVE.equalsIgnoreCase(role.getRoleStatus())) {
                    roleMap.put(role.getId(), role);
                }
            }
        }

        if (roleMap.isEmpty() && StringUtils.hasText(fallbackRoleCode)) {
            SysRole role = sysRoleMapper.selectOne(
                    Wrappers.<SysRole>lambdaQuery()
                            .eq(SysRole::getRoleCode, fallbackRoleCode)
                            .eq(SysRole::getRoleStatus, ROLE_ACTIVE)
                            .last("limit 1"));
            if (role != null) {
                roleMap.put(role.getId(), role);
            }
        }

        if (!roleMap.isEmpty()) {
            List<SysRolePermission> rolePermissions = sysRolePermissionMapper.selectList(
                    Wrappers.<SysRolePermission>lambdaQuery().in(SysRolePermission::getRoleId, roleMap.keySet()));
            Set<Long> permissionIds = rolePermissions.stream()
                    .map(SysRolePermission::getPermissionId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (!permissionIds.isEmpty()) {
                List<SysPermission> permissions = sysPermissionMapper.selectBatchIds(permissionIds);
                permissions.stream()
                        .filter(Objects::nonNull)
                        .map(SysPermission::getPermissionCode)
                        .filter(StringUtils::hasText)
                        .forEach(permissionCodes::add);
            }
        }

        if (permissionCodes.isEmpty()) {
            mergeDefaultPermissions(permissionCodes, fallbackRoleCode);
        }
        return permissionCodes;
    }

    @Override
    public RbacOverviewResponse getOverview() {
        RbacOverviewResponse response = new RbacOverviewResponse();

        List<SysRole> roles = sysRoleMapper.selectList(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getId));
        List<SysPermission> permissions = sysPermissionMapper.selectList(
                Wrappers.<SysPermission>lambdaQuery().orderByAsc(SysPermission::getSort).orderByAsc(SysPermission::getId));
        List<SysUser> users = sysUserMapper.selectList(Wrappers.<SysUser>lambdaQuery().orderByAsc(SysUser::getId));
        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(Wrappers.emptyWrapper());
        List<SysRolePermission> rolePermissions = sysRolePermissionMapper.selectList(Wrappers.emptyWrapper());

        Map<Long, List<Long>> userRoleMap = userRoles.stream()
                .collect(Collectors.groupingBy(
                        SysUserRole::getUserId,
                        LinkedHashMap::new,
                        Collectors.mapping(SysUserRole::getRoleId, Collectors.toList())));
        Map<Long, List<Long>> rolePermissionMap = rolePermissions.stream()
                .collect(Collectors.groupingBy(
                        SysRolePermission::getRoleId,
                        LinkedHashMap::new,
                        Collectors.mapping(SysRolePermission::getPermissionId, Collectors.toList())));
        Map<Long, SysRole> roleById = roles.stream()
                .collect(Collectors.toMap(SysRole::getId, role -> role, (a, b) -> a, LinkedHashMap::new));
        Map<Long, SysPermission> permissionById = permissions.stream()
                .collect(Collectors.toMap(SysPermission::getId, permission -> permission, (a, b) -> a, LinkedHashMap::new));

        response.setUsers(users.stream().map(user -> {
            RbacOverviewResponse.UserItem item = new RbacOverviewResponse.UserItem();
            item.setId(user.getId());
            item.setUsername(user.getUsername());
            item.setRealName(user.getRealName());
            item.setUserType(user.getUserType());
            item.setAccountStatus(user.getAccountStatus());
            item.setSupplierId(user.getSupplierId());
            List<Long> roleIds = distinctIds(userRoleMap.get(user.getId()));
            item.setRoleIds(roleIds);
            item.setRoleCodes(roleIds.stream()
                    .map(roleById::get)
                    .filter(Objects::nonNull)
                    .map(SysRole::getRoleCode)
                    .filter(StringUtils::hasText)
                    .toList());
            return item;
        }).toList());

        response.setRoles(roles.stream().map(role -> {
            RbacOverviewResponse.RoleItem item = new RbacOverviewResponse.RoleItem();
            item.setId(role.getId());
            item.setRoleCode(role.getRoleCode());
            item.setRoleName(role.getRoleName());
            item.setRoleStatus(role.getRoleStatus());
            item.setRemark(role.getRemark());
            List<Long> permissionIds = distinctIds(rolePermissionMap.get(role.getId()));
            item.setPermissionIds(permissionIds);
            item.setPermissionCodes(permissionIds.stream()
                    .map(permissionById::get)
                    .filter(Objects::nonNull)
                    .map(SysPermission::getPermissionCode)
                    .filter(StringUtils::hasText)
                    .toList());
            return item;
        }).toList());

        response.setPermissions(permissions.stream().map(permission -> {
            RbacOverviewResponse.PermissionItem item = new RbacOverviewResponse.PermissionItem();
            item.setId(permission.getId());
            item.setParentId(permission.getParentId());
            item.setPermissionCode(permission.getPermissionCode());
            item.setPermissionName(permission.getPermissionName());
            item.setPermissionType(permission.getPermissionType());
            item.setResourceScope(permission.getResourceScope());
            item.setActionScope(permission.getActionScope());
            item.setPath(permission.getPath());
            return item;
        }).toList());

        return response;
    }

    @Override
    public List<RbacAuditLogItem> getAuditLogs(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return operationLogMapper.selectList(
                        Wrappers.<OperationLog>lambdaQuery()
                                .in(OperationLog::getOperationType,
                                        "RBAC_ROLE_PERMISSION_UPDATE",
                                        "RBAC_USER_ROLE_UPDATE")
                                .orderByDesc(OperationLog::getOperationTime)
                                .last("limit " + safeLimit))
                .stream()
                .map(this::toAuditItem)
                .toList();
    }

    @Override
    @Transactional
    public boolean deleteLatestAuditLog() {
        OperationLog latest = operationLogMapper.selectOne(
                Wrappers.<OperationLog>lambdaQuery()
                        .in(OperationLog::getOperationType,
                                "RBAC_ROLE_PERMISSION_UPDATE",
                                "RBAC_USER_ROLE_UPDATE")
                        .orderByDesc(OperationLog::getOperationTime)
                        .last("limit 1"));
        if (latest == null || latest.getId() == null) {
            return false;
        }
        return operationLogMapper.deleteById(latest.getId()) > 0;
    }

    @Override
    public RbacCurrentUserProfileResponse getCurrentUserProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !(authentication.getPrincipal() instanceof JwtAuthenticationFilter.JwtAuthenticatedUser jwtUser)) {
            return new RbacCurrentUserProfileResponse();
        }

        RbacCurrentUserProfileResponse response = new RbacCurrentUserProfileResponse();
        response.setUserId(jwtUser.userId());
        response.setUsername(jwtUser.username());
        List<String> roleCodes = getRoleCodesByUser(jwtUser.userId(), jwtUser.role());
        response.setRole(resolvePrimaryRole(roleCodes, jwtUser.role()));
        response.setRoleCodes(roleCodes);
        response.setSupplierId(jwtUser.supplierId());
        response.setPermissions(new ArrayList<>(getPermissionCodesByUser(jwtUser.userId(), jwtUser.role())));
        response.setDataScopes(resolveDataScopes(response.getRole(), response.getSupplierId(), response.getPermissions()));
        return response;
    }

    @Override
    @Transactional
    public void replaceRolePermissions(Long roleId, List<Long> permissionIds) {
        SysRole role = sysRoleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "角色不存在");
        }
        List<Long> distinctPermissionIds = distinctIds(permissionIds);
        validatePermissionIds(distinctPermissionIds);
        List<Long> beforePermissionIds = sysRolePermissionMapper.selectList(
                        Wrappers.<SysRolePermission>lambdaQuery().eq(SysRolePermission::getRoleId, roleId))
                .stream()
                .map(SysRolePermission::getPermissionId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        sysRolePermissionMapper.deletePhysicalByRoleId(roleId);
        for (Long permissionId : distinctPermissionIds) {
            SysRolePermission relation = new SysRolePermission();
            relation.setRoleId(roleId);
            relation.setPermissionId(permissionId);
            sysRolePermissionMapper.insert(relation);
        }
        writeAuditLog(
                "RBAC_ROLE_PERMISSION_UPDATE",
                "RBAC_ROLE",
                roleId,
                "roleCode=" + role.getRoleCode() + ";permissionIds=" + beforePermissionIds,
                "roleCode=" + role.getRoleCode() + ";permissionIds=" + distinctPermissionIds
        );
    }

    @Override
    @Transactional
    public void replaceUserRoles(Long userId, List<Long> roleIds) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }
        List<Long> distinctRoleIds = distinctIds(roleIds);
        validateRoleIds(distinctRoleIds);
        List<Long> beforeRoleIds = sysUserRoleMapper.selectList(
                        Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, userId))
                .stream()
                .map(SysUserRole::getRoleId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        sysUserRoleMapper.deletePhysicalByUserId(userId);
        for (Long roleId : distinctRoleIds) {
            SysUserRole relation = new SysUserRole();
            relation.setUserId(userId);
            relation.setRoleId(roleId);
            sysUserRoleMapper.insert(relation);
        }
        writeAuditLog(
                "RBAC_USER_ROLE_UPDATE",
                "RBAC_USER",
                userId,
                "username=" + user.getUsername() + ";roleIds=" + beforeRoleIds,
                "username=" + user.getUsername() + ";roleIds=" + distinctRoleIds
        );
    }

    private Set<String> mergeDefaultPermissions(Set<String> permissionCodes, String fallbackRoleCode) {
        String normalizedRoleCode = RoleCodeNormalizer.normalize(fallbackRoleCode);
        if (StringUtils.hasText(normalizedRoleCode)) {
            permissionCodes.addAll(DEFAULT_ROLE_PERMISSIONS.getOrDefault(
                    normalizedRoleCode,
                    Collections.emptySet()));
        }
        return permissionCodes;
    }

    private List<String> getRoleCodesByUser(Long userId, String fallbackRoleCode) {
        if (userId == null) {
            return StringUtils.hasText(fallbackRoleCode)
                    ? List.of(RoleCodeNormalizer.normalize(fallbackRoleCode))
                    : List.of();
        }

        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, userId));
        Set<Long> roleIds = userRoles.stream()
                .map(SysUserRole::getRoleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (roleIds.isEmpty()) {
            return StringUtils.hasText(fallbackRoleCode)
                    ? List.of(RoleCodeNormalizer.normalize(fallbackRoleCode))
                    : List.of();
        }

        List<String> codes = sysRoleMapper.selectBatchIds(roleIds).stream()
                .filter(Objects::nonNull)
                .filter(role -> ROLE_ACTIVE.equalsIgnoreCase(role.getRoleStatus()))
                .map(SysRole::getRoleCode)
                .filter(StringUtils::hasText)
                .map(RoleCodeNormalizer::normalize)
                .distinct()
                .toList();

        if (!codes.isEmpty()) {
            return codes;
        }
        return StringUtils.hasText(fallbackRoleCode)
                ? List.of(RoleCodeNormalizer.normalize(fallbackRoleCode))
                : List.of();
    }

    private String resolvePrimaryRole(List<String> roleCodes, String fallbackRoleCode) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return RoleCodeNormalizer.normalize(fallbackRoleCode);
        }
        if (roleCodes.contains("SUPPLIER")) {
            return "SUPPLIER";
        }
        if (roleCodes.contains("ADMIN")) {
            return "ADMIN";
        }
        if (roleCodes.contains("EXECUTIVE")) {
            return "EXECUTIVE";
        }
        if (roleCodes.contains("PURCHASER")) {
            return "PURCHASER";
        }
        return roleCodes.get(0);
    }

    private List<Long> distinctIds(Collection<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return new ArrayList<>();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private void validatePermissionIds(List<Long> permissionIds) {
        if (permissionIds.isEmpty()) {
            return;
        }
        List<SysPermission> permissions = sysPermissionMapper.selectBatchIds(permissionIds);
        if (permissions.size() != permissionIds.size()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "存在无效的权限ID");
        }
    }

    private void validateRoleIds(List<Long> roleIds) {
        if (roleIds.isEmpty()) {
            return;
        }
        List<SysRole> roles = sysRoleMapper.selectBatchIds(roleIds);
        if (roles.size() != roleIds.size()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "存在无效的角色ID");
        }
    }

    private List<String> resolveDataScopes(String roleCode, Long supplierId, List<String> permissions) {
        List<String> scopes = new ArrayList<>();
        String normalizedRole = RoleCodeNormalizer.normalize(roleCode);
        if ("ADMIN".equalsIgnoreCase(normalizedRole)) {
            scopes.add("ALL_DATA");
        } else if ("SUPPLIER".equalsIgnoreCase(normalizedRole)) {
            scopes.add("SUPPLIER_SELF_ONLY");
            if (supplierId != null) {
                scopes.add("SUPPLIER_ID=" + supplierId);
            }
        } else if ("PURCHASER".equalsIgnoreCase(normalizedRole)) {
            scopes.add("PROCUREMENT_DOMAIN");
        } else if ("EXECUTIVE".equalsIgnoreCase(normalizedRole)) {
            scopes.add("DASHBOARD_READ_ONLY");
        }
        if (permissions.contains("contract:view:self")) {
            scopes.add("CONTRACT_SELF_ONLY");
        }
        return scopes.stream().distinct().toList();
    }

    private RbacAuditLogItem toAuditItem(OperationLog log) {
        RbacAuditLogItem item = new RbacAuditLogItem();
        item.setId(log.getId());
        item.setOperatorId(log.getOperatorId());
        item.setOperatorRole(log.getOperatorRole());
        item.setOperationType(log.getOperationType());
        item.setBizType(log.getBizType());
        item.setBizId(log.getBizId());
        item.setBeforeValue(log.getBeforeValue());
        item.setAfterValue(log.getAfterValue());
        item.setOperationResult(log.getOperationResult());
        item.setFailReason(log.getFailReason());
        item.setOperationTime(log.getOperationTime());
        item.setTraceId(log.getTraceId());
        return item;
    }

    private void writeAuditLog(String operationType,
                               String bizType,
                               Long bizId,
                               String beforeValue,
                               String afterValue) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long operatorId = null;
        String operatorRole = null;
        if (authentication != null
                && authentication.getPrincipal() instanceof JwtAuthenticationFilter.JwtAuthenticatedUser jwtUser) {
            operatorId = jwtUser.userId();
            operatorRole = jwtUser.role();
        }

        LocalDateTime now = LocalDateTime.now();
        OperationLog log = new OperationLog();
        log.setOperatorId(operatorId);
        log.setOperatorRole(operatorRole);
        log.setOperationType(operationType);
        log.setBizType(bizType);
        log.setBizId(bizId);
        log.setBeforeValue(beforeValue);
        log.setAfterValue(afterValue);
        log.setOperationResult("SUCCESS");
        log.setOperationTime(now);
        log.setCreatedTime(now);
        log.setTraceId(operationType + "_" + bizId + "_" + System.currentTimeMillis());
        operationLogMapper.insert(log);
    }
}
