package com.scm.common.controller;

import com.scm.common.response.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 健康检查 / 首页探活接口。用于部署后验证服务是否成功启动。
 */
@Tag(name = "系统", description = "健康检查")
@RestController
@RequestMapping("/api/system")
public class HealthController {

    @Operation(summary = "服务探活")
    @GetMapping("/health")
    public Result<String> health() {
        return Result.success("🎉 智能供应链核心管理与 AI 赋能平台后端已成功启动");
    }
}
