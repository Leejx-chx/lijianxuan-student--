package com.scm.auth.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.scm.audit.service.AuditLogHelper;
import com.scm.auth.dto.LoginRequest;
import com.scm.auth.dto.LoginResponse;
import com.scm.auth.dto.SessionStatusResponse;
import com.scm.auth.dto.JwtUserClaims;
import com.scm.auth.entity.SysUser;
import com.scm.auth.mapper.SysUserMapper;
import com.scm.auth.security.RoleCodeNormalizer;
import com.scm.auth.security.JwtTokenService;
import com.scm.auth.service.AuthSessionService;
import com.scm.auth.service.RbacPermissionService;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.Result;
import com.scm.common.response.ResultCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * 认证接口。
 */
@Tag(name = "认证")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthSessionService authSessionService;
    private final AuditLogHelper auditLogHelper;
    private final JwtTokenService jwtTokenService;
    private final RbacPermissionService rbacPermissionService;

    public AuthController(SysUserMapper sysUserMapper,
                          PasswordEncoder passwordEncoder,
                          AuthSessionService authSessionService,
                          AuditLogHelper auditLogHelper,
                          JwtTokenService jwtTokenService,
                          RbacPermissionService rbacPermissionService) {
        this.sysUserMapper = sysUserMapper;
        this.passwordEncoder = passwordEncoder;
        this.authSessionService = authSessionService;
        this.auditLogHelper = auditLogHelper;
        this.jwtTokenService = jwtTokenService;
        this.rbacPermissionService = rbacPermissionService;
    }

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        // 1. 按用户名查用户（逻辑删除已自动过滤）
        SysUser user = sysUserMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, request.getUsername()));
        if (user == null) {
            auditLogHelper.auditFailure(null, null,
                    "LOGIN", "AUTH", null,
                    "username=" + request.getUsername(), null,
                    "用户名不存在");
            throw new BusinessException(ResultCode.LOGIN_FAILED);
        }

        // 2. 校验密码（BCrypt 比对）
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            auditLogHelper.auditFailure(user.getId(), user.getUserType(),
                    "LOGIN", "AUTH", user.getId(),
                    "username=" + user.getUsername(), null,
                    "密码错误");
            throw new BusinessException(ResultCode.LOGIN_FAILED);
        }

        // 3. 校验账号状态
        if (!"ACTIVE".equalsIgnoreCase(user.getAccountStatus())) {
            auditLogHelper.auditFailure(user.getId(), user.getUserType(),
                    "LOGIN", "AUTH", user.getId(),
                    "username=" + user.getUsername() + ";status=" + user.getAccountStatus(), null,
                    "账号已冻结");
            throw new BusinessException(ResultCode.ACCOUNT_FROZEN);
        }

        // 4. 记录最后登录时间
        user.setLastLoginTime(LocalDateTime.now());
        sysUserMapper.updateById(user);

        // 5. 组装响应（JWT）
        LoginResponse resp = new LoginResponse();
        String token = jwtTokenService.generateToken(user);
        resp.setToken(token);
        resp.setUsername(user.getUsername());
        resp.setDisplayName(user.getRealName());
        resp.setRole(RoleCodeNormalizer.normalize(user.getUserType()));
        resp.setSupplierId(user.getSupplierId());
        authSessionService.register(token, user);

        // 5. 审计：登录成功
        auditLogHelper.auditSuccess(user.getId(), user.getUserType(),
                "LOGIN", "AUTH", user.getId(),
                null, "login success");

        return Result.success(resp);
    }

    @Operation(summary = "校验当前登录会话是否仍有效")
    @GetMapping("/session")
    public Result<SessionStatusResponse> session(HttpServletRequest request) {
        String token = resolveToken(request);
        SysUser user = null;
        if (StringUtils.hasText(token)) {
            try {
                JwtUserClaims claims = jwtTokenService.parseToken(token);
                user = sysUserMapper.selectById(claims.getUserId());
            } catch (Exception ignored) {
                AuthSessionService.SessionUser sessionUser = authSessionService.findByToken(token);
                if (sessionUser != null && sessionUser.userId() != null) {
                    user = sysUserMapper.selectById(sessionUser.userId());
                }
            }
        }
        if (user == null) {
            String username = request.getHeader("X-Username");
            if (!StringUtils.hasText(username)) {
                username = request.getHeader("X-Current-Username");
            }
            if (StringUtils.hasText(username)) {
                user = sysUserMapper.selectOne(
                        Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username.trim()));
            }
        }
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        if (!"ACTIVE".equalsIgnoreCase(user.getAccountStatus())) {
            authSessionService.revokeToken(token);
            throw new BusinessException(ResultCode.ACCOUNT_FROZEN);
        }

        SessionStatusResponse response = new SessionStatusResponse();
        response.setUsername(user.getUsername());
        response.setDisplayName(user.getRealName());
        response.setRole(RoleCodeNormalizer.normalize(user.getUserType()));
        response.setSupplierId(user.getSupplierId());
        response.setAccountStatus(user.getAccountStatus());
        response.setActive(true);
        return Result.success(response);
    }

    @Operation(summary = "查询当前登录用户权限编码")
    @GetMapping("/permissions")
    public Result<Set<String>> permissions() {
        return Result.success(rbacPermissionService.getCurrentPermissionCodes());
    }

    private String resolveToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }
        return null;
    }
}
