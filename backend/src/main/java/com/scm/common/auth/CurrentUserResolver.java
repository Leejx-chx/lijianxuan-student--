package com.scm.common.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.scm.auth.entity.SysUser;
import com.scm.auth.mapper.SysUserMapper;
import com.scm.auth.security.JwtAuthenticationFilter;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class CurrentUserResolver {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_CURRENT_USER_ID = "X-Current-User-Id";
    private static final String HEADER_USERNAME = "X-Username";
    private static final String HEADER_CURRENT_USERNAME = "X-Current-Username";
    private static final String HEADER_ROLE = "X-Role";
    private static final String HEADER_CURRENT_ROLE = "X-Current-Role";
    private static final String HEADER_SUPPLIER_ID = "X-Supplier-Id";
    private static final String HEADER_CURRENT_SUPPLIER_ID = "X-Current-Supplier-Id";

    private final SysUserMapper sysUserMapper;

    public CurrentUserResolver(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    public CurrentUser resolve(HttpServletRequest request) {
        CurrentUser securityUser = resolveFromSecurityContext();
        if (securityUser != null) {
            return securityUser;
        }

        CurrentUser currentUser = new CurrentUser();
        currentUser.setUserId(parseLongHeader(request, HEADER_USER_ID, HEADER_CURRENT_USER_ID));
        currentUser.setUsername(readHeader(request, HEADER_USERNAME, HEADER_CURRENT_USERNAME));
        currentUser.setRole(readHeader(request, HEADER_ROLE, HEADER_CURRENT_ROLE));
        currentUser.setSupplierId(parseLongHeader(request, HEADER_SUPPLIER_ID, HEADER_CURRENT_SUPPLIER_ID));

        if (currentUser.getUserId() != null && (!StringUtils.hasText(currentUser.getRole()) || currentUser.getSupplierId() == null)) {
            SysUser user = sysUserMapper.selectById(currentUser.getUserId());
            if (user != null) {
                if (!StringUtils.hasText(currentUser.getUsername())) {
                    currentUser.setUsername(user.getUsername());
                }
                if (!StringUtils.hasText(currentUser.getRole())) {
                    currentUser.setRole(user.getUserType());
                }
                if (currentUser.getSupplierId() == null) {
                    currentUser.setSupplierId(user.getSupplierId());
                }
            }
        }

        if (StringUtils.hasText(currentUser.getUsername()) && !StringUtils.hasText(currentUser.getRole())) {
            SysUser user = sysUserMapper.selectOne(
                    Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, currentUser.getUsername()));
            if (user != null) {
                currentUser.setUserId(user.getId());
                currentUser.setRole(user.getUserType());
                currentUser.setSupplierId(user.getSupplierId());
            }
        }
        return currentUser;
    }

    private CurrentUser resolveFromSecurityContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (!(principal instanceof JwtAuthenticationFilter.JwtAuthenticatedUser jwtUser)) {
            return null;
        }

        CurrentUser currentUser = new CurrentUser();
        currentUser.setUserId(jwtUser.userId());
        currentUser.setUsername(jwtUser.username());
        currentUser.setRole(jwtUser.role());
        currentUser.setSupplierId(jwtUser.supplierId());
        return currentUser;
    }

    private String readHeader(HttpServletRequest request, String primary, String fallback) {
        String value = request.getHeader(primary);
        if (!StringUtils.hasText(value)) {
            value = request.getHeader(fallback);
        }
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private Long parseLongHeader(HttpServletRequest request, String primary, String fallback) {
        String value = readHeader(request, primary, fallback);
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "用户标识格式错误");
        }
    }
}
