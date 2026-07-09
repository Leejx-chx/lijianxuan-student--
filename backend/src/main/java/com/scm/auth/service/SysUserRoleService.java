package com.scm.auth.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.auth.dto.SysUserRoleCreateRequest;
import com.scm.auth.dto.SysUserRoleUpdateRequest;
import com.scm.auth.entity.SysUserRole;

public interface SysUserRoleService extends IService<SysUserRole> {

    SysUserRole createUserRole(SysUserRoleCreateRequest request);

    SysUserRole updateUserRole(Long id, SysUserRoleUpdateRequest request);

    boolean deleteUserRole(Long id);

    IPage<SysUserRole> pageUserRoles(long current, long size);
}
