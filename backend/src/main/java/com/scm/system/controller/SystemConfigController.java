package com.scm.system.controller;

import com.scm.common.auth.CurrentUserResolver;
import com.scm.common.response.Result;
import com.scm.system.dto.SystemConfigUpdateRequest;
import com.scm.system.dto.SystemConfigView;
import com.scm.system.service.SystemConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "系统配置")
@RestController
@RequestMapping("/api/system/config")
public class SystemConfigController {

    private final SystemConfigService systemConfigService;
    private final CurrentUserResolver currentUserResolver;

    public SystemConfigController(SystemConfigService systemConfigService,
                                  CurrentUserResolver currentUserResolver) {
        this.systemConfigService = systemConfigService;
        this.currentUserResolver = currentUserResolver;
    }

    @Operation(summary = "获取系统关键配置")
    @GetMapping
    public Result<SystemConfigView> getCurrentConfig() {
        return Result.success(systemConfigService.getCurrentConfig());
    }

    @Operation(summary = "更新系统关键配置")
    @PutMapping
    public Result<SystemConfigView> updateConfig(HttpServletRequest request,
                                                 @Valid @RequestBody SystemConfigUpdateRequest body) {
        return Result.success(systemConfigService.updateConfig(body, currentUserResolver.resolve(request)));
    }
}
