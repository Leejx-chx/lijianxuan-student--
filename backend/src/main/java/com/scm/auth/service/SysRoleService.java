package com.scm.auth.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.auth.dto.SysRoleCreateRequest;
import com.scm.auth.dto.SysRoleUpdateRequest;
import com.scm.auth.entity.SysRole;

public interface SysRoleService extends IService<SysRole> {

    SysRole createRole(SysRoleCreateRequest request);

    SysRole updateRole(Long id, SysRoleUpdateRequest request);

    boolean deleteRole(Long id);

    IPage<SysRole> pageRoles(long current, long size, String keyword);
}
