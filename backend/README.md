# scm-platform-backend

智能供应链核心管理与 AI 赋能平台 —— 后端服务。

## 技术栈（依据《技术选型说明文档》）

- Spring Boot 3.2 / Java 17
- Spring Security + JWT（RBAC 鉴权）
- MyBatis-Plus（ORM）
- MySQL（事务数据） / Redis（缓存） / RabbitMQ（异步任务）
- MinIO（对象存储，资质附件与合同原文）
- SpringDoc OpenAPI 3（接口文档）

## 架构

采用「模块化单体 + 独立 AI 服务」。业务按领域分包，OCR/NLP/向量检索由独立的
Python AI 服务（`../ai-service`）承载，后端通过 `com.scm.ai` 网关调用。

```
com.scm
├── ScmPlatformApplication.java   启动类
├── common                        公共能力
│   ├── base/        实体基类（BaseEntity）
│   ├── config/      MyBatisPlus / OpenAPI / Security / CORS 配置
│   ├── controller/  健康检查
│   ├── exception/   业务异常 + 全局异常处理
│   ├── response/    统一响应 Result / ResultCode
│   └── util/        工具类
├── auth        用户、角色、权限（RBAC）、登录、账号冻结/解冻、审计支撑
├── supplier    供应商档案、资质上传与 OCR 审核、有效期预警、绩效、风险画像
├── contract    合同上传与关联、NLP 解析、智能审查报告、检索、履约跟踪
├── dashboard   首页风险概览看板、统计分析、图表钻取
├── search      自然语言全局搜索、跨模块聚合
├── audit       关键操作审计日志、AI 决策过程日志
└── ai          AI 网关：调用 Python AI 服务的 OCR / NLP / 向量检索能力
```

每个业务模块按 `controller / service(impl) / mapper / entity / dto` 分层。
MyBatis XML 放在 `src/main/resources/mapper/`。

> 当前为 MVP 脚手架：各业务模块为空目录（含 `.gitkeep`），由对应负责人按
> 《用户故事清单 V1.1.0》填充。Security 暂放行全部请求，待 JWT 过滤器接入后收紧。

## 本地启动

依赖 MySQL / Redis / RabbitMQ / MinIO，可用 `../deploy/docker-compose.yml` 一键拉起。

```bash
mvn spring-boot:run
```

- 接口文档：http://localhost:8080/swagger-ui.html
- 探活：http://localhost:8080/api/system/health
