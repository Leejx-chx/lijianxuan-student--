package com.scm;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 智能供应链核心管理与 AI 赋能平台 - 后端启动类。
 *
 * <p>采用「模块化单体 + 独立 AI 服务」架构：业务模块（auth/supplier/contract/
 * dashboard/search/audit）沉淀在统一后端中，OCR/NLP/向量检索能力由独立的
 * Python AI 服务承载，本服务通过 {@code com.scm.ai} 网关调用。</p>
 */
@SpringBootApplication
@MapperScan("com.scm.**.mapper")
public class ScmPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScmPlatformApplication.class, args);
    }
}
