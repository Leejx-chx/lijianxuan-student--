# 智能供应链核心管理与 AI 赋能平台

面向采购方、系统管理员、企业管理者与供应商等多类角色的供应链协同平台，覆盖**供应商档案、合同管理、AI 审查、RBAC 权限控制与决策支持**。项目采用前后端分离 + 独立 AI 服务架构，通过数字化主数据管理与智能化风险识别，提升供应商管理、合同检索与业务权限控制的效率。

> 大学软件工程课程综合实训项目（第 11 组），本人担任**组长 / 项目负责人**，负责技术选型、任务分工与 3 轮迭代管理，并主导 RBAC 权限体系与 AI-OCR 审查链路的落地。

---

## 技术栈

| 层次 | 技术 |
|------|------|
| 前端 | Vue 3、TypeScript、Element Plus、Pinia、Vue Router、ECharts、Axios、Vite |
| 后端 | Spring Boot、MyBatis-Plus、Spring Security、JWT、JDK 17 |
| AI 服务 | Python、FastAPI、PaddleOCR（资质识别 / 合同解析） |
| 存储与中间件 | MySQL、Redis（缓存）、RabbitMQ（异步）、MinIO（对象存储） |

## 系统架构

```
┌────────────┐     ┌────────────────────┐     ┌─────────────────┐
│  前端 SPA   │──►──│  后端 REST API      │──►──│  AI 服务(FastAPI)│
│ Vue3 + TS  │     │ Spring Boot + RBAC │     │  OCR / 合同解析  │
└────────────┘     └─────────┬──────────┘     └─────────────────┘
                             │
              ┌──────────────┼──────────────┐
           MySQL           Redis         RabbitMQ / MinIO
        (业务主数据)      (权限/缓存)     (异步 / 文件)
```

- **安全与权限层**：JWT 识别当前用户，RBAC 模型控制菜单、页面、接口与数据范围，权限变更**免重新登录实时生效**，并记录审计日志。
- **AI 能力层**：资质证照 OCR 识别、合同文本解析、风险等级 / 风险点 / 审查建议写回业务表；耗时任务通过 RabbitMQ 异步化。

## 核心功能模块

- **供应商管理**：主档案 + 资质 + 绩效 + 风险评估 + 风险预警的全链路档案，支持分页筛选与风险画像。
- **合同管理**：按名称 / 供应商 / 金额区间 / AI 风险结果检索，查看合同详情、履约记录与审查结果；供应商账号按 `supplierId` 自动隔离数据范围。
- **权限与审计（RBAC）**：角色权限、用户角色、数据范围可配置，保存即时生效，变更全程可追踪。
- **AI 审查**：资质 OCR 一致性校验、合同解析与风险提示，支持 AI 降级与人工审核流程。
- **决策看板**：基于 ECharts 的供应链风险概览与图表钻取到明细。
- **系统配置**：系统参数后台管理，结合 Redis 缓存。

## 快速开始

### 环境要求
JDK 17 · Node.js 18+ · Python 3.10+ · MySQL 8 · Redis · RabbitMQ · MinIO

### 1. 后端（端口 8080）
```bash
cd backend
# 先在 MySQL 中创建库 scm_platform 并执行 docs/ 下的初始化 SQL
# 数据库、Redis、RabbitMQ、MinIO 连接信息通过环境变量注入（见 application-dev.yml）
mvn spring-boot:run
```

### 2. 前端（Vite 开发服务器）
```bash
cd frontend
npm install
npm run dev        # 开发
npm run build      # 生产构建
```

### 3. AI 服务（端口 8000）
```bash
cd ai-service
pip install -r requirements.txt
python -m uvicorn app.main:app --reload --port 8000
# 接口文档：http://localhost:8000/docs
```

## 目录结构

```
├── backend/      Spring Boot 后端（REST API、RBAC、业务服务）
├── frontend/     Vue3 + TS 前端（管理端 / 供应商门户）
├── ai-service/   FastAPI AI 服务（OCR、合同解析）
├── deploy/       部署相关
└── docs/         接口设计、数据库脚本等文档
```

## 说明

- 配置项（数据库密码、MinIO、RabbitMQ 等）均通过**环境变量**注入，仓库内仅保留本地开发默认占位值，请在实际部署时通过环境变量覆盖。
- 本项目为课程实训作品，聚焦工程实践：多角色权限、AI 能力集成、缓存与异步中间件的综合运用。
