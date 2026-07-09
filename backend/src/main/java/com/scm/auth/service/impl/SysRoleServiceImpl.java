package com.scm.auth.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.auth.dto.SysRoleCreateRequest;
import com.scm.auth.dto.SysRoleUpdateRequest;
import com.scm.auth.entity.SysRole;
import com.scm.auth.mapper.SysRoleMapper;
import com.scm.auth.service.SysRoleService;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {

    @Override
    public SysRole createRole(SysRoleCreateRequest request) {
        if (lambdaQuery().eq(SysRole::getRoleCode, request.getRoleCode()).count() > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该角色编码已存在");
        }
        // 清掉同 role_code 的逻辑删除残行，避免撞唯一键导致 9999（详见 mapper 注释）。
        baseMapper.physicalDeleteSoftDeletedByRoleCode(request.getRoleCode());
        SysRole entity = new SysRole();
        entity.setRoleCode(request.getRoleCode());
        entity.setRoleName(request.getRoleName());
        entity.setRoleStatus(StringUtils.hasText(request.getRoleStatus()) ? request.getRoleStatus() : "ACTIVE");
        entity.setRemark(request.getRemark());
        save(entity);
        return entity;
    }

    @Override
    public SysRole updateRole(Long id, SysRoleUpdateRequest request) {
        SysRole entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (lambdaQuery().eq(SysRole::getRoleCode, request.getRoleCode()).ne(SysRole::getId, id).count() > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该角色编码已存在");
        }
        entity.setRoleCode(request.getRoleCode());
        entity.setRoleName(request.getRoleName());
        entity.setRoleStatus(request.getRoleStatus());
        entity.setRemark(request.getRemark());
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deleteRole(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return removeById(id);
    }

    @Override
    public IPage<SysRole> pageRoles(long current, long size, String keyword) {
        return page(new Page<>(current, size), Wrappers.<SysRole>lambdaQuery()
                .and(StringUtils.hasText(keyword), w -> w.like(SysRole::getRoleCode, keyword)
                        .or().like(SysRole::getRoleName, keyword))
                .orderByDesc(SysRole::getId));
    }
}
