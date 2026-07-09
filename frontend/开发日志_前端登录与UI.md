# 前端开发日志 · 登录模块与 UI 设计系统

> 模块:`frontend`(Vue 3 + TypeScript + Vite + Pinia + Element Plus)
> 对应用户故事:US-5.1 角色分配与登录(SCM-AUTH-01)
> 本日志与代码同库,便于团队与 AI 扫项目时直接读取上下文。

## 1. 目标(Goal)

- 完成"角色分配与登录"前端模块,本迭代采用**前端假登录**(预留真实后端接口)。
- 依据 Google Stitch 设计稿,建立**全组共用的前端 UI 设计规范**,保证各模块页面风格统一。

## 2. 已完成工作(Completed Work)

### 2.1 登录模块
- `src/mock/accounts.ts`:3 个测试账号(purchaser / admin / supplier,密码均 123456),含角色类型 `Role`。
- `src/stores/user.ts`(Pinia):`login()` 比对测试账号、写入假 token、持久化到 localStorage;`logout()`;预留 `setSession()` 与真实后端 TODO、MFA 扩展点。
- `src/views/login/LoginView.vue`:登录表单 + 校验,按角色跳转;已按 Stitch 设计稿改造外观(深色背景、品牌渐变按钮、SSO 占位等)。
- `src/router/index.ts`:路由表 + 全局前置守卫(未登录回 /login;供应商→/portal,其余→/dashboard,角色纠偏)。
- `src/layouts/MainLayout.vue`:后台主框架(顶栏 + router-view),供后续内页接入。
- `src/views/portal/SupplierPortalView.vue`:供应商门户(第一人称三卡片);`DashboardView.vue` 占位。

### 2.2 UI 设计系统
- 依据 9 张 Stitch 设计稿 + 其导出的 `design.md`,产出《前端UI设计规范说明》(本目录下同名 md;配色/字体/间距/圆角/组件约定 → Element Plus 对照)。
- 规范 V1.1 已与 Stitch Token 对齐:主蓝统一 `#2563EB`、风险三色 `#EF4444/#F59E0B/#10B981`、背景 `#F8FAFC`、卡片 16px 圆角、侧边栏 240px、字体 Hanken Grotesk/Inter/JetBrains Mono(+中文回退)。

### 2.3 工程改动
- `vite.config.ts`:端口由写死 `5173` 改为 `Number(process.env.PORT) || 5173`(默认仍 5173,不影响 `npm run dev`,便于预览/部署覆盖)。

### 2.4 供应商模块前端页面(迭代一新增,对应 US-1.1 / 1.2 / 1.3)

> ⚠️ **恢复说明**:本节 3 个页面及其 mock/路由曾在一次 IDE 回退事故中被清空(详见第 7 节变更记录最后一条)。
> 由于这部分代码**从未提交过 git**,无法从历史/分支找回,已**依据项目外《开发日志》2.4 蓝图 + 后端实体 + 设计稿原样重建**,并重新通过浏览器实测。

把 3 个占位页替换为真实页面,延续「前端假数据 + 留接口」做法(字段对齐后端实体,接真实后端只改一处):
- 数据层:`src/mock/suppliers.ts`(供应商假数据 + 异步伪 API,字段对齐 `supplier` 等表)、`src/mock/ocr.ts`(资质 OCR 假识别,字段对齐 ai-service `OcrResult`)。
- `src/views/supplier/SupplierListView.vue`(US-1.1):筛选(名称/风险/资质/账号状态)+ 表格(风险三色标签)+ 分页 + 新增供应商对话框(含必填与名称/信用代码唯一性校验)。
- `src/views/supplier/SupplierDetailView.vue`(US-1.3 风险画像):基本信息 + 综合风险仪表盘(`el-progress` dashboard,按等级红橙绿)+ 资质/绩效/履约三因子条 + AI 风险说明 + 档案/资质/绩效/合同标签页。
- `src/views/supplier/QualificationView.vue`(US-1.2):拖拽上传 + 假 OCR 识别公司名/信用代码/有效期 + 与档案一致性校验(✓/✗)+ 到期预警条 + 人工审核(通过/驳回)。
- 路由:`router/index.ts` 新增 `/supplier`(列表)、`/supplier/:id`(详情)、`/supplier/:id/qualification`(资质),仅改供应商自己的路由行,未动 `MainLayout`(遵守 6.1 团队纪律)。
- 风险画像仍是「前端展示」:评分/因子来自假数据;真实评分算法属后端职责,前端只负责呈现。

### 2.5 供应商模块前后端联调（迭代一·真实后端打通）

把供应商模块从「前端假数据」升级为「可切换真实后端」，并完成首次端到端联调验证。

- **数据源开关**：新增 `src/api/supplierReal.ts`（对接后端 `/api/suppliers`）与 `src/api/supplierService.ts`（开关 `USE_REAL_API`）。页面统一从 `supplierService` 取数：`true` 走真实后端，`false` 回退前端假数据，**演示/离线开发两不误，切换一行代码**。
- **页面改动**：列表/详情/资质三页的供应商数据改为从 `supplierService` 获取（资质页 OCR 仍用前端 mock，ai-service 暂未联调）。`vue-tsc` 通过。
- **雪花 ID 精度问题**：后端 MyBatis-Plus 用雪花算法生成 19 位 Long 主键，超出 JS 安全整数范围（2^53-1），前端 `JSON.parse` 会丢精度导致按 ID 查询/删除/改状态对不上。已在后端加 `common/config/JacksonConfig`，把 Long 全局序列化为字符串；前端 `Supplier.id` 同步改为 `string`。
- **联调范围**：列表查询 / 新增 / 删除 / 冻结·解冻（CRUD）走真实后端。供应商详情的资质·绩效·合同明细与风险评分依据后端暂无接口，前端以空列表/占位呈现，待后续迭代。
- **后端唯一性**：新增按 `creditCode`（统一社会信用代码）在后端校验唯一并抛错；前端捕获后提示（名称唯一性为前端 mock 行为，真实后端以信用代码为准）。

### 2.6 真实登录联调（US-5.1 后端打通）

把登录从「前端假登录」升级为「可切换真实后端登录」：

- 后端新增 `auth/controller/AuthController` + `LoginRequest/LoginResponse`：`POST /api/auth/login`，按用户名查 `sys_user`、用 `BCryptPasswordEncoder.matches` 校验密码、校验账号状态，签发简单令牌（`scm-<uuid>`）并返回角色/显示名/supplierId。账号密码错误返回 `LOGIN_FAILED(2002)`，冻结返回 `ACCOUNT_FROZEN(2004)`。
- 前端：新增 `api/config.ts`（统一开关 `USE_REAL_API`，登录与供应商共用）、`api/auth.ts`（`loginApi`）；`stores/user.ts` 的 `login()` 改为异步，按开关走真实/假登录；`LoginView` 改 `await`。
- 账号通过 `POST /api/system/users` 灌入（自动 BCrypt 加密）：`purchaser/admin/supplier`，密码均 `123456`，供应商账号关联真实供应商 ID。
- 浏览器实测：错误密码 → 后端 2002，前端提示「用户名或密码错误」、停在登录页；正确密码 → 后端签发 `scm-` 令牌、按角色跳转（`localStorage.token` 证实为真实令牌而非 `mock-token-`）。
- 说明：当前令牌为简单不透明令牌；`SecurityConfig` 仍 permitAll，后端尚未做令牌强校验与 RBAC，属后续迭代（FR-AUTH-002）。密码已 BCrypt 加密入库（§14 原“密码未加密”已不成立）。

### 2.7 资质上传 + AI OCR 联调（US-1.2，前后端 + AI 服务三端打通）

把资质上传识别从「前端假 OCR」升级为「前端 → 后端 → ai-service」真实联调。

- **AI 服务**：`ai-service`（FastAPI）用 Python venv 起在 8000，**mock OCR 模式**（`ocr_mode=mock`，无需装 PaddleOCR；真实 PaddleOCR 由 ai-service 侧切配置即可，前后端代码不变）。
- **后端新增**（`com.scm`）：
  - `ai/client/OcrClient` + `ai/dto/AiOcrResponse`：用 `RestClient` 把资质文件以 multipart 转发给 ai-service `POST /ocr/recognize`，带供应商名/信用代码做一致性比对。
  - `supplier/mapper/SupplierQualificationMapper`、`SupplierRiskWarningMapper`。
  - `supplier/service/QualificationService(+Impl)`：上传存盘 → 调 OCR → 一致性比对 → 入库（待审核 PENDING）→ 即将/已过期则写入 `supplier_risk_warning`（预警入库）；AI 不可用时降级为「需人工复核」并保留记录（RR-001/010）。
  - `supplier/controller/QualificationController`：`POST /api/suppliers/{id}/qualifications/recognize`（上传识别入库）、`GET /api/suppliers/{id}/qualifications`（列表）、`PUT /api/suppliers/qualifications/{qid}/audit`（通过/驳回）。
  - `application.yml` 放宽 multipart 上传限制到 10MB；文件先存本地磁盘 `uploads/qualifications/`（真实 MinIO 留后续）。
- **前端新增/改动**：`api/qualificationReal.ts` + `api/qualificationService.ts`（共用 `USE_REAL_API` 开关）；`QualificationView` 的上传识别与人工审核改为调真实后端（假 OCR 仍可回退）。
- **踩坑修复**：① 后端 `RestClient` 调 ai-service 多次返回 422——JDK HttpClient 默认 HTTP/2 向只支持 HTTP/1.1 的 uvicorn 发起 h2c 升级导致请求体解析失败，已**强制 HTTP/1.1**；② 多手动设 `Content-Type: multipart/form-data` 会缺 boundary，改为不手动设、交给表单转换器生成。
- **联调范围与现状**：上传 → OCR 识别 → 与供应商档案一致性校验（✓/✗）→ 入库（PENDING）→ 人工审核（通过→VALID/驳回）已端到端打通；预警入库代码就位，遇即将/已过期资质写 `supplier_risk_warning`（mock OCR 固定返回 2026-12-31 属"有效"，故演示时不触发，真实 OCR/近到期文件会触发）。详情页资质标签页接真实列表为紧接的小步。

### 2.8 风险评分算法 + 详情页资质列表接真实数据（US-1.3 收尾，2026-06-14）

迭代一最后两块收尾，迭代一供应商相关 4 个故事（登录/建档/资质/风险画像）至此全部落地。

- **详情页资质列表接真实数据（小步）**：
  - 前端 `api/qualificationReal.ts` 新增 `listQualifications(supplierId)`（调后端已就绪的 `GET /api/suppliers/{id}/qualifications`，把后端实体映射为前端 `Qualification`）；`qualificationService.ts` 加同名封装（mock 模式返回空数组）。
  - `SupplierDetailView` 加载供应商后并发拉取资质列表填入「资质文件」标签页，并据列表派生概览资质状态徽标（取最严重：已过期>即将过期>待审核>有效）。
- **风险评分算法（US-1.3 后端，重点）**：
  - 后端新增 `supplier/dto/RiskProfile`、`supplier/mapper/SupplierPerformanceMapper`、`supplier/service/RiskScoreService(+Impl)`，并在 `SupplierController` 加 `GET /api/suppliers/{id}/risk`。
  - **评分模型**（0~100 越高越安全，与前端三因子画像完全对齐）：资质因子（满分 100，已过期 −30/即将过期 −15/待审核 −5，叠加未处理预警 HIGH −20/MEDIUM −10/LOW −5，无资质记录封顶 70）；绩效因子（绩效记录均分，无则中性 70）；履约因子（合同属迭代二，暂中性 70）。综合分 = 资质×0.5 + 绩效×0.3 + 履约×0.2；等级 ≥80 低 / 60~79 中 / <60 高。自动生成中文 `riskBasis` 说明。
  - **实时评估**：资质上传识别（`recognizeAndSave`）与人工审核（`audit`）后自动调 `riskScoreService.evaluate()` 重算并把综合分/等级**回写供应商主档**，列表与详情同步更新——这是 US-1.3「上传资质即重算风险」的价值点。
  - 前端 `api/supplierReal.ts` 加 `fetchRiskProfile(id)` + `RiskProfile` 类型，`supplierService.ts` 加封装（mock 返回 null）；`SupplierDetailView` 加载后用真实画像覆盖仪表盘分数、三因子条、AI 风险说明。
- **三因子含义**：资质因子＝资质的合规性与有效性（是否过期/待审核/有预警）；绩效因子＝历史绩效评估均分；履约因子＝合同履约表现（迭代二接入）。
- **⚠️ 权重为迭代一临时方案**：`0.5 / 0.3 / 0.2`（资质/绩效/履约）是**临时加权**，原因是迭代一只有资质数据真实可靠，故占比最高，绩效/履约多为中性占位。待迭代二绩效（US-1.4）与合同履约（US-2.x）真实数据接入后，会**重新校准三因子权重**（乃至细化评分规则），届时该比例会调整。
- **设计取舍（keep-it-simple）**：算法只用迭代一真实有的数据（资质 + 预警 + 绩效），合同/履约因子先中性占位，待迭代二合同模块落地再细化。无资质/绩效记录的种子供应商首次调 `/risk` 会被重算为中性 70 分（属诚实状态：尚未充分评估），其原种子展示分会被覆盖——若需演示多彩分值，可后续为种子供应商补资质/绩效样本数据。
- **验证**：后端 JDK17 编译通过；`GET /{id}/risk` 实测——有 2 项资质（1 VALID+1 PENDING）的供应商得资质因子 95、综合 83·低风险；无资质记录的供应商得三因子 70、综合 70·中风险，说明文字均正确；分数回写列表已生效。前端 `vue-tsc --noEmit` 通过。

## 3. 运行状态(Runtime Status)

- 启动:`npm install` 后 `npm run dev`(默认 http://localhost:5173)。
- `vue-tsc --noEmit` 类型检查通过(IDEA 偶报 TS7016 为编辑器误报,以命令行 vue-tsc 结果为准)。
- 依赖已锁定版本,已移除导致 `workspace:` 报错的 `@antv/g6`。

## 4. 已验证的测试(Test Coverage Performed)

浏览器实测(假登录):
- purchaser/123456 → 登录成功 → 跳转 `/dashboard`,role=PURCHASER、token 写入 localStorage。
- supplier 账号 → 跳转 `/portal`;非供应商访问 /portal 被纠偏到 /dashboard。
- 错误密码 → 提示"用户名或密码错误"。
- 未登录访问内页 → 守卫重定向回 /login;刷新后登录态保持;退出登录清空缓存。

供应商三页面实测(2.4,重建后于 2026-06-12 复测,`npm run dev`):
- `vue-tsc --noEmit` 类型检查通过(exit 0)。
- `/supplier`:6 条假数据正常加载,风险三色标签、资质状态、账号开关、分页(Total 6)正常;新增对话框填入**重复名称**时被唯一性校验拦截(对话框不关闭、列表不新增)。
- `/supplier/1`:风险仪表盘(88 分·低风险绿)、资质/绩效/履约三因子条、AI 风险说明、四标签页均正常。
- `/supplier/2/qualification`:上传图片触发假 OCR → 识别公司名/信用代码**✓一致**、有效期、置信度 91%、橙色"即将到期"预警条、人工审核按钮均正常。
- 控制台无业务报错(仅 favicon 404,与功能无关)。

## 5. 设计规范引用(Design Spec)

详见同目录 **`前端UI设计规范说明.md`**(配色 Token、布局、组件 → Element Plus 对照、各页面要点)。各模块页面开发前请先读该文件,统一风格。

## 6. 待办 / 下一步(Pending)

- ~~共用外壳~~ **已完成**:`MainLayout`(侧边栏 240px + 顶栏)与 `theme.css` 已落地并浏览器验证;未实现模块已加占位路由。
- 各模块负责人按规范实现自己页面(供应商管理 / 合同中心 / 看板 / AI 搜索 / 用户管理):把 `src/router/index.ts` 中自己路由上的 `PlaceholderView` 换成真实页面即可,外壳/菜单/主题色自动继承。
- 接真实后端时,只替换 `user.ts` 的 `login()` 内部实现(已留 TODO),其余文件不动。

### 6.1 队友如何接入自己的页面(零冲突)

**⚠️ 团队纪律(重要——共用外壳曾因此被覆盖)**

1. **谁都不要改 `MainLayout.vue`**(它是共用外壳/公共地基,改它会冲掉别人的外壳)。
2. **各模块只改自己的页面文件 + `router/index.ts` 里自己那一行**。

> 说明:共用外壳 `MainLayout.vue` 曾被某位队友的旧版本覆盖(回退成无侧边栏的老版),已从 `backup-李建轩` 分支恢复。请严格遵守以上两条,避免再次发生。

**关键设计**:每个未实现模块都已配好独立路由 + 占位组件(`PlaceholderView`)。负责人接入自己页面的步骤:

1. 在 `src/views/` 下新建自己的页面组件(如 `views/supplier/SupplierListView.vue`);
2. 在 `src/router/index.ts` 把自己那条路由的 `component` 由 `PlaceholderView` 换成自己的组件;
3. 完成——外壳(`MainLayout` 侧边栏/顶栏)、菜单高亮、主题配色全部自动继承。

**为什么零冲突**:
- 队友**完全不用碰 `MainLayout`,也不用自己搭框架**,只写自己的"内容页";
- 每人只改 `router/index.ts` 里**自己那一行** + 自己的页面文件,改的是不同文件/不同行,**git 能自动合并,互不冲突**;
- 配色统一用 `theme.css` 里的 `--scm-*` 变量或 Element Plus 组件,风格自动一致。

各模块占位路由与负责人对照:

| 模块 | 路由 path | 负责人 |
| --- | --- | --- |
| 供应商管理 | `/supplier` | 周江 / 吴子桐 |
| 合同中心 | `/contract` | 陈家玮 / 赵泽全 / 邢奕洋 |
| AI 搜索 | `/search` | 陈家玮 |
| 用户管理 | `/system/user` | 邢奕洋 |
| 系统设置 | `/system/config` | 系统管理员 |

## 7. 变更记录(Changelog)

- 完成登录模块假登录与路由守卫,浏览器验证通过。
- 修正供应商门户文案为第一人称(对应 SRS 4.2.3)。
- 建立 UI 设计规范 V1.0 → V1.1(对齐 Stitch design.md)。
- 登录页按设计稿改造外观;`vite.config.ts` 端口支持 PORT 环境变量。
- 搭建共用外壳:`MainLayout`(可收起 240px 侧边栏 + 64px 顶栏、按角色显隐菜单、全局搜索/通知/用户下拉)+ `src/styles/theme.css`(覆盖 Element Plus 变量 + 项目 Token)+ `PlaceholderView` 及占位子路由。浏览器验证通过(管理员可见全部菜单含用户管理/设置,导航与高亮正常)。
- 共用外壳 `MainLayout.vue` 曾被旧版本覆盖,已从 `backup-李建轩` 分支恢复(保留 master 干净的 package-lock,未带回 g6);`vue-tsc` 通过。明确团队纪律:**不改 `MainLayout.vue`,各人只改自己页面 + 自己那行路由**(详见 6.1)。
- 实现供应商模块 3 个前端页面(列表 / 详情风险画像 / 资质上传识别,对应 US-1.1/1.2/1.3),前端假数据 + 留接口;`vue-tsc` 通过,浏览器逐页验证(列表筛选/新增、风险仪表盘、OCR 识别+一致性校验+到期预警、人工审核均正常)。详见 2.4。
- **(2026-06-12 恢复)** 上述供应商三页面 + `mock/suppliers.ts` + `mock/ocr.ts` + 路由曾因一次 IDE 回退事故被清空,且因从未提交 git 无法找回;已依据项目外《开发日志》2.4 蓝图、后端 `Supplier/SupplierQualification/SupplierPerformance/SupplierRiskAssessment` 实体与 ai-service `OcrResult` 原样重建,`vue-tsc` 通过并重新浏览器实测全部正常(见第 4 节)。
- **(2026-06-13 联调)** 供应商模块前后端首次打通:新增 `api/supplierReal.ts` + `api/supplierService.ts`(`USE_REAL_API` 开关),后端加 `JacksonConfig` 解决雪花 ID 精度丢失,前端 `Supplier.id` 改 `string`。后端以 JDK17 + IDEA 自带 Maven 编译启动(8080),MySQL 建 `scm_platform` 库;浏览器实测:供应商列表从数据库取数正常显示 6 家(中文正确)、风险三色、新增/删除/冻结走真实接口。详见 2.5 及项目外《迭代1_供应商前后端联调说明》。
- **(2026-06-14 迭代一收尾)** ① 详情页「资质文件」标签页接真实后端列表(`listQualifications` → `GET /suppliers/{id}/qualifications`);② 实现 US-1.3 风险评分算法:后端新增 `RiskProfile`/`SupplierPerformanceMapper`/`RiskScoreService(+Impl)` + `GET /suppliers/{id}/risk`,三因子(资质0.5/绩效0.3/履约0.2)加权评分并回写主档,资质上传/审核后自动重算;前端 `fetchRiskProfile` 覆盖详情页画像。后端编译 + 接口实测 + `vue-tsc` 均通过。详见 2.8 及项目外《迭代1_供应商前后端联调说明》§7.3。
