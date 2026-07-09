package com.scm.auth.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.auth.dto.ChangePasswordRequest;
import com.scm.auth.dto.SysUserCreateRequest;
import com.scm.auth.dto.SysUserUpdateRequest;
import com.scm.auth.dto.UserProfileResponse;
import com.scm.auth.dto.UserProfileUpdateRequest;
import com.scm.auth.entity.SysUser;
import com.scm.auth.mapper.SysUserMapper;
import com.scm.auth.service.SysUserService;
import com.scm.common.auth.CurrentUser;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.supplier.service.SupplierService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 系统用户服务实现。
 */
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    private static final String DEFAULT_RESET_PASSWORD = "123456";

    private final SupplierService supplierService;
    private final PasswordEncoder passwordEncoder;

    public SysUserServiceImpl(SupplierService supplierService, PasswordEncoder passwordEncoder) {
        this.supplierService = supplierService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public SysUser createUser(SysUserCreateRequest request) {
        boolean existed = lambdaQuery().eq(SysUser::getUsername, request.getUsername()).count() > 0;
        if (existed) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该用户名已存在");
        }

        if ("SUPPLIER".equalsIgnoreCase(request.getUserType())) {
            if (request.getSupplierId() == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "供应商账号必须关联供应商档案");
            }
            if (supplierService.getById(request.getSupplierId()) == null) {
                throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联供应商不存在");
            }
        }

        // 清掉同 username 的逻辑删除残行，避免撞唯一键导致 9999（详见 mapper 注释）。
        baseMapper.physicalDeleteSoftDeletedByUsername(request.getUsername());

        SysUser entity = new SysUser();
        entity.setUsername(request.getUsername());
        entity.setPassword(passwordEncoder.encode(request.getPassword()));
        entity.setRealName(request.getRealName());
        entity.setPhone(request.getPhone());
        entity.setEmail(request.getEmail());
        entity.setUserType(request.getUserType());
        entity.setAccountStatus(
                StringUtils.hasText(request.getAccountStatus()) ? request.getAccountStatus() : "ACTIVE");
        entity.setSupplierId(request.getSupplierId());
        save(entity);
        return entity;
    }

    @Override
    public SysUser updateUser(Long id, SysUserUpdateRequest request) {
        SysUser entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }

        boolean existed = lambdaQuery()
                .eq(SysUser::getUsername, request.getUsername())
                .ne(SysUser::getId, id)
                .count() > 0;
        if (existed) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该用户名已存在");
        }

        if ("SUPPLIER".equalsIgnoreCase(request.getUserType())) {
            if (request.getSupplierId() == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "供应商账号必须关联供应商档案");
            }
            if (supplierService.getById(request.getSupplierId()) == null) {
                throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联供应商不存在");
            }
        }

        entity.setUsername(request.getUsername());
        if (StringUtils.hasText(request.getPassword())) {
            entity.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        entity.setRealName(request.getRealName());
        entity.setPhone(request.getPhone());
        entity.setEmail(request.getEmail());
        entity.setUserType(request.getUserType());
        entity.setAccountStatus(request.getAccountStatus());
        entity.setSupplierId(request.getSupplierId());
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deleteUser(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return removeById(id);
    }

    @Override
    public IPage<SysUser> pageUsers(long current, long size, String keyword) {
        Page<SysUser> page = new Page<>(current, size);
        return page(page, Wrappers.<SysUser>lambdaQuery()
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(SysUser::getUsername, keyword)
                        .or()
                        .like(SysUser::getRealName, keyword))
                .orderByDesc(SysUser::getId));
    }

    @Override
    public UserProfileResponse getCurrentProfile(CurrentUser currentUser) {
        SysUser user = requireCurrentUser(currentUser);
        return toProfileResponse(user);
    }

    @Override
    public UserProfileResponse updateCurrentProfile(CurrentUser currentUser, UserProfileUpdateRequest request) {
        SysUser user = requireCurrentUser(currentUser);
        user.setRealName(request.getRealName().trim());
        user.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : null);
        user.setEmail(StringUtils.hasText(request.getEmail()) ? request.getEmail().trim() : null);
        updateById(user);
        return toProfileResponse(user);
    }

    @Override
    public void changeCurrentPassword(CurrentUser currentUser, ChangePasswordRequest request) {
        SysUser user = requireCurrentUser(currentUser);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.LOGIN_FAILED.getCode(), "原密码错误");
        }
        if (request.getNewPassword().trim().length() < 6) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "新密码长度不能少于 6 位");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword().trim()));
        updateById(user);
    }

    @Override
    public void resetPasswordToDefault(Long id) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        user.setPassword(passwordEncoder.encode(DEFAULT_RESET_PASSWORD));
        updateById(user);
    }

    private SysUser requireCurrentUser(CurrentUser currentUser) {
        if (currentUser == null || currentUser.getUserId() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        SysUser user = getById(currentUser.getUserId());
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }

    private UserProfileResponse toProfileResponse(SysUser user) {
        UserProfileResponse response = new UserProfileResponse();
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setRealName(user.getRealName());
        response.setPhone(user.getPhone());
        response.setEmail(user.getEmail());
        response.setUserType(user.getUserType());
        response.setAccountStatus(user.getAccountStatus());
        response.setSupplierId(user.getSupplierId());
        return response;
    }
}
