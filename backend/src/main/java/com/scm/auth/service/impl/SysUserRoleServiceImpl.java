package com.scm.auth.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.auth.dto.SysUserRoleCreateRequest;
import com.scm.auth.dto.SysUserRoleUpdateRequest;
import com.scm.auth.entity.SysUserRole;
import com.scm.auth.mapper.SysUserRoleMapper;
import com.scm.auth.service.SysRoleService;
import com.scm.auth.service.SysUserRoleService;
import com.scm.auth.service.SysUserService;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import org.springframework.stereotype.Service;

@Service
public class SysUserRoleServiceImpl extends ServiceImpl<SysUserRoleMapper, SysUserRole> implements SysUserRoleService {

    private final SysUserService sysUserService;
    private final SysRoleService sysRoleService;

    public SysUserRoleServiceImpl(SysUserService sysUserService, SysRoleService sysRoleService) {
        this.sysUserService = sysUserService;
        this.sysRoleService = sysRoleService;
    }

    @Override
    public SysUserRole createUserRole(SysUserRoleCreateRequest request) {
        validateRelation(request.getUserId(), request.getRoleId());
        SysUserRole entity = new SysUserRole();
        entity.setUserId(request.getUserId());
        entity.setRoleId(request.getRoleId());
        save(entity);
        return entity;
    }

    @Override
    public SysUserRole updateUserRole(Long id, SysUserRoleUpdateRequest request) {
        SysUserRole entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        validateRelation(request.getUserId(), request.getRoleId());
        entity.setUserId(request.getUserId());
        entity.setRoleId(request.getRoleId());
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deleteUserRole(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return removeById(id);
    }

    @Override
    public IPage<SysUserRole> pageUserRoles(long current, long size) {
        return page(new Page<>(current, size), lambdaQuery().orderByDesc(SysUserRole::getId).getWrapper());
    }

    private void validateRelation(Long userId, Long roleId) {
        if (sysUserService.getById(userId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联用户不存在");
        }
        if (sysRoleService.getById(roleId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联角色不存在");
        }
    }
}
