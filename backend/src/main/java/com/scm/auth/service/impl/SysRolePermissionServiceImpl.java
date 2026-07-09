package com.scm.auth.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.auth.dto.SysRolePermissionCreateRequest;
import com.scm.auth.dto.SysRolePermissionUpdateRequest;
import com.scm.auth.entity.SysRolePermission;
import com.scm.auth.mapper.SysRolePermissionMapper;
import com.scm.auth.service.SysPermissionService;
import com.scm.auth.service.SysRolePermissionService;
import com.scm.auth.service.SysRoleService;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import org.springframework.stereotype.Service;

@Service
public class SysRolePermissionServiceImpl extends ServiceImpl<SysRolePermissionMapper, SysRolePermission>
        implements SysRolePermissionService {

    private final SysRoleService sysRoleService;
    private final SysPermissionService sysPermissionService;

    public SysRolePermissionServiceImpl(SysRoleService sysRoleService, SysPermissionService sysPermissionService) {
        this.sysRoleService = sysRoleService;
        this.sysPermissionService = sysPermissionService;
    }

    @Override
    public SysRolePermission createRolePermission(SysRolePermissionCreateRequest request) {
        validateRelation(request.getRoleId(), request.getPermissionId());
        SysRolePermission entity = new SysRolePermission();
        entity.setRoleId(request.getRoleId());
        entity.setPermissionId(request.getPermissionId());
        save(entity);
        return entity;
    }

    @Override
    public SysRolePermission updateRolePermission(Long id, SysRolePermissionUpdateRequest request) {
        SysRolePermission entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        validateRelation(request.getRoleId(), request.getPermissionId());
        entity.setRoleId(request.getRoleId());
        entity.setPermissionId(request.getPermissionId());
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deleteRolePermission(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return removeById(id);
    }

    @Override
    public IPage<SysRolePermission> pageRolePermissions(long current, long size) {
        return page(new Page<>(current, size), lambdaQuery().orderByDesc(SysRolePermission::getId).getWrapper());
    }

    private void validateRelation(Long roleId, Long permissionId) {
        if (sysRoleService.getById(roleId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联角色不存在");
        }
        if (sysPermissionService.getById(permissionId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联权限不存在");
        }
    }
}
