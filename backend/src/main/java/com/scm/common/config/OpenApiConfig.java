package com.scm.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI 3 文档配置。访问路径：/swagger-ui.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI scmOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("智能供应链核心管理与 AI 赋能平台 API")
                .description("供应商全生命周期管理、智能合同管理、风险看板、智能搜索、权限与审计")
                .version("v1.0.0"));
    }
}
