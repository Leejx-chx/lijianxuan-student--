package com.scm.auth.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.auth.dto.SysRolePermissionCreateRequest;
import com.scm.auth.dto.SysRolePermissionUpdateRequest;
import com.scm.auth.entity.SysRolePermission;

public interface SysRolePermissionService extends IService<SysRolePermission> {

    SysRolePermission createRolePermission(SysRolePermissionCreateRequest request);

    SysRolePermission updateRolePermission(Long id, SysRolePermissionUpdateRequest request);

    boolean deleteRolePermission(Long id);

    IPage<SysRolePermission> pageRolePermissions(long current, long size);
}
