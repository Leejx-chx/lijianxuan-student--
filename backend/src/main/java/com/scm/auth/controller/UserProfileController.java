package com.scm.auth.controller;

import com.scm.auth.dto.ChangePasswordRequest;
import com.scm.auth.dto.UserProfileResponse;
import com.scm.auth.dto.UserProfileUpdateRequest;
import com.scm.auth.service.SysUserService;
import com.scm.common.auth.CurrentUserResolver;
import com.scm.common.response.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "个人中心")
@RestController
@RequestMapping("/api/profile")
public class UserProfileController {

    private final SysUserService sysUserService;
    private final CurrentUserResolver currentUserResolver;

    public UserProfileController(SysUserService sysUserService, CurrentUserResolver currentUserResolver) {
        this.sysUserService = sysUserService;
        this.currentUserResolver = currentUserResolver;
    }

    @Operation(summary = "查询当前登录用户个人资料")
    @GetMapping("/me")
    public Result<UserProfileResponse> getProfile(HttpServletRequest request) {
        return Result.success(sysUserService.getCurrentProfile(currentUserResolver.resolve(request)));
    }

    @Operation(summary = "更新当前登录用户个人资料")
    @PutMapping("/me")
    public Result<UserProfileResponse> updateProfile(HttpServletRequest request,
                                                     @Valid @RequestBody UserProfileUpdateRequest updateRequest) {
        return Result.success(sysUserService.updateCurrentProfile(currentUserResolver.resolve(request), updateRequest));
    }

    @Operation(summary = "修改当前登录用户密码")
    @PutMapping("/me/password")
    public Result<Boolean> changePassword(HttpServletRequest request,
                                          @Valid @RequestBody ChangePasswordRequest changePasswordRequest) {
        sysUserService.changeCurrentPassword(currentUserResolver.resolve(request), changePasswordRequest);
        return Result.success(true);
    }
}
