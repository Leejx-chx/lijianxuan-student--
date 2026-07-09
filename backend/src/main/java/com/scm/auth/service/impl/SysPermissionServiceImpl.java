package com.scm.auth.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.auth.dto.SysPermissionCreateRequest;
import com.scm.auth.dto.SysPermissionUpdateRequest;
import com.scm.auth.entity.SysPermission;
import com.scm.auth.mapper.SysPermissionMapper;
import com.scm.auth.service.SysPermissionService;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SysPermissionServiceImpl extends ServiceImpl<SysPermissionMapper, SysPermission>
        implements SysPermissionService {

    @Override
    public SysPermission createPermission(SysPermissionCreateRequest request) {
        if (lambdaQuery().eq(SysPermission::getPermissionCode, request.getPermissionCode()).count() > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该权限编码已存在");
        }
        SysPermission entity = new SysPermission();
        entity.setParentId(request.getParentId());
        entity.setPermissionCode(request.getPermissionCode());
        entity.setPermissionName(request.getPermissionName());
        entity.setPermissionType(request.getPermissionType());
        entity.setResourceScope(request.getResourceScope());
        entity.setActionScope(request.getActionScope());
        entity.setPath(request.getPath());
        entity.setSort(request.getSort());
        save(entity);
        return entity;
    }

    @Override
    public SysPermission updatePermission(Long id, SysPermissionUpdateRequest request) {
        SysPermission entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (lambdaQuery().eq(SysPermission::getPermissionCode, request.getPermissionCode())
                .ne(SysPermission::getId, id).count() > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该权限编码已存在");
        }
        entity.setParentId(request.getParentId());
        entity.setPermissionCode(request.getPermissionCode());
        entity.setPermissionName(request.getPermissionName());
        entity.setPermissionType(request.getPermissionType());
        entity.setResourceScope(request.getResourceScope());
        entity.setActionScope(request.getActionScope());
        entity.setPath(request.getPath());
        entity.setSort(request.getSort());
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deletePermission(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return removeById(id);
    }

    @Override
    public IPage<SysPermission> pagePermissions(long current, long size, String keyword) {
        return page(new Page<>(current, size), Wrappers.<SysPermission>lambdaQuery()
                .and(StringUtils.hasText(keyword), w -> w.like(SysPermission::getPermissionCode, keyword)
                        .or().like(SysPermission::getPermissionName, keyword))
                .orderByAsc(SysPermission::getSort)
                .orderByDesc(SysPermission::getId));
    }
}
