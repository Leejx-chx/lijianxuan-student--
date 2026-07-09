package com.scm.common.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.scm.auth.entity.SysUser;
import com.scm.auth.mapper.SysUserMapper;
import com.scm.auth.security.JwtAuthenticationFilter;
import com.scm.auth.service.AuthSessionService;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

@Component
public class AccountStatusInterceptor implements HandlerInterceptor {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final List<String> SKIP_PREFIXES = List.of(
            "/api/auth/login",
            "/swagger-ui",
            "/v3/api-docs",
            "/actuator/health"
    );

    private final SysUserMapper sysUserMapper;
    private final AuthSessionService authSessionService;

    public AccountStatusInterceptor(SysUserMapper sysUserMapper, AuthSessionService authSessionService) {
        this.sysUserMapper = sysUserMapper;
        this.authSessionService = authSessionService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/") || shouldSkip(path)) {
            return true;
        }

        SysUser user = resolveUser(request);
        if (user != null && !STATUS_ACTIVE.equalsIgnoreCase(user.getAccountStatus())) {
            authSessionService.revokeToken(resolveToken(request));
            throw new BusinessException(ResultCode.ACCOUNT_FROZEN);
        }
        return true;
    }

    private boolean shouldSkip(String path) {
        return SKIP_PREFIXES.stream().anyMatch(path::startsWith);
    }

    private SysUser resolveUser(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof JwtAuthenticationFilter.JwtAuthenticatedUser jwtUser) {
            return sysUserMapper.selectById(jwtUser.userId());
        }

        String token = resolveToken(request);
        AuthSessionService.SessionUser sessionUser = authSessionService.findByToken(token);
        if (sessionUser != null && sessionUser.userId() != null) {
            return sysUserMapper.selectById(sessionUser.userId());
        }

        Long userId = parseLongHeader(readHeader(request, "X-User-Id", "X-Current-User-Id"));
        if (userId != null) {
            return sysUserMapper.selectById(userId);
        }

        String username = readHeader(request, "X-Username", "X-Current-Username");
        if (StringUtils.hasText(username)) {
            return sysUserMapper.selectOne(
                    Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        }
        return null;
    }

    private String resolveToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }
        return null;
    }

    private String readHeader(HttpServletRequest request, String primary, String fallback) {
        String value = request.getHeader(primary);
        if (!StringUtils.hasText(value)) {
            value = request.getHeader(fallback);
        }
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private Long parseLongHeader(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "User id format is invalid");
        }
    }
}
