# 智能供应链核心管理与 AI 赋能平台 —— 项目结构

本仓库采用 monorepo，按《技术选型说明文档》划分为三层：Java 后端、Vue 前端、Python AI 服务。

```
11group/
├── backend/        Spring Boot 3 后端（模块化单体）—— 见 backend/README.md
├── frontend/       Vue 3 + TS 前端 —— 见 frontend/README.md
├── ai-service/     FastAPI AI 能力服务（OCR/NLP/向量检索）—— 见 ai-service/README.md
├── deploy/         docker-compose（MySQL/Redis/RabbitMQ/MinIO/Milvus）+ sql 初始化脚本
└── （根目录的 pom.xml / src / README.md 为华为 CloudArts 部署 Demo，保留以备验证）
```

## 端口约定

| 服务 | 端口 |
| --- | --- |
| 后端 backend | 8080 |
| 前端 frontend (Vite) | 5173 |
| AI 服务 ai-service | 8000 |
| MySQL | 3306 |
| Redis | 6379 |
| RabbitMQ | 5672 / 15672 |
| MinIO | 9000 / 9001 |
| Milvus | 19530 |

## 启动顺序

1. `docker compose -f deploy/docker-compose.yml up -d` 拉起基础设施
2. `cd ai-service && uvicorn app.main:app --reload --port 8000`
3. `cd backend && mvn spring-boot:run`
4. `cd frontend && npm install && npm run dev`

## 模块与负责人（依据《用户故事清单 V1.1.0》）

| 模块 | 后端包 / 前端目录 | 主要负责人 |
| --- | --- | --- |
| 供应商全生命周期 | `supplier` | 周江、陈家玮、吴子桐 |
| 智能合同管理 | `contract` | 邢奕洋、周江、陈家玮、赵泽全 |
| 可视化看板 | `dashboard` | 吴子桐 |
| 智能搜索 | `search` | 陈家玮 |
| 用户与权限 | `auth` | 邢奕洋 |
| 审计日志 | `audit` | 现有文档未明确 |

> 当前为 MVP 脚手架：各业务模块为空目录（含 `.gitkeep`），按迭代计划逐步填充。
