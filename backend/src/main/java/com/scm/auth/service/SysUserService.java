package com.scm.auth.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.auth.dto.ChangePasswordRequest;
import com.scm.auth.dto.SysUserCreateRequest;
import com.scm.auth.dto.SysUserUpdateRequest;
import com.scm.auth.dto.UserProfileResponse;
import com.scm.auth.dto.UserProfileUpdateRequest;
import com.scm.auth.entity.SysUser;
import com.scm.common.auth.CurrentUser;

/**
 * 系统用户服务。
 */
public interface SysUserService extends IService<SysUser> {

    SysUser createUser(SysUserCreateRequest request);

    SysUser updateUser(Long id, SysUserUpdateRequest request);

    boolean deleteUser(Long id);

    IPage<SysUser> pageUsers(long current, long size, String keyword);

    UserProfileResponse getCurrentProfile(CurrentUser currentUser);

    UserProfileResponse updateCurrentProfile(CurrentUser currentUser, UserProfileUpdateRequest request);

    void changeCurrentPassword(CurrentUser currentUser, ChangePasswordRequest request);

    void resetPasswordToDefault(Long id);
}
