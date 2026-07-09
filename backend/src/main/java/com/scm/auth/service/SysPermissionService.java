package com.scm.auth.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.auth.dto.SysPermissionCreateRequest;
import com.scm.auth.dto.SysPermissionUpdateRequest;
import com.scm.auth.entity.SysPermission;

public interface SysPermissionService extends IService<SysPermission> {

    SysPermission createPermission(SysPermissionCreateRequest request);

    SysPermission updatePermission(Long id, SysPermissionUpdateRequest request);

    boolean deletePermission(Long id);

    IPage<SysPermission> pagePermissions(long current, long size, String keyword);
}
