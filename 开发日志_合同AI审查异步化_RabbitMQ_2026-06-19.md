# 开发日志：合同 AI 审查异步化（RabbitMQ）阶段二

> 日期：2026-06-19
> 范围：`backend`（合同模块 + 公共配置）、`frontend`（合同详情页 + 仪表盘标签）
> 关联：阶段一资质 OCR 异步化跑通后，按同一模式做合同 AI 审查异步化。设计见《AI解析异步化_RabbitMQ_设计与实施文档_2026-06-19》第 9 节。

## 1. 本次目标

把「触发 AI 合同审查」从同步等待改为异步：触发后秒返回「审查中」，后台消费者异步调 ai-service 审查并写审查记录，前端轮询结果。不改判定规则，没装 RabbitMQ 也能用。

## 2. 改动内容

### 后端（改 RabbitConfig + 新增 2 + 改 3）
- `common/config/RabbitConfig.java`：新增合同审查业务队列 `contract.review.queue` 与死信队列 `contract.review.dlq`（复用交换机 `scm.ai.exchange` / 死信交换机 `scm.ai.dlx`）。
- 新增 `ai/mq/ContractReviewMessage.java`：消息体，携带 `contractId` + 可选 `text`。
- 新增 `ai/mq/ContractReviewConsumer.java`：`@RabbitListener` 消费者；正常队列调 `processReview`，死信队列把合同 `reviewStatus` 标记 `REVIEW_FAILED`。
- 改 `contract/service/ContractAiReviewService.java`：加 `processReview(contractId, text)`、`getReviewResult(contractId)`。
- 改 `contract/service/impl/ContractAiReviewServiceImpl.java`：
  - `parseAndSave` 改为「提交」：把合同置 `REVIEWING` → 发消息 → 立即返回占位记录；**发消息失败则当场同步回落 `processReview`**。
  - 新增 `processReview`：原 AI 审查逻辑（人工模式判断 / AI 解析 / 写审查记录 / 更新 reviewStatus）。**AI 失败改为降级人工、不再抛异常**（避免把正常降级也送进死信）。
  - 新增 `getReviewResult`：`REVIEWING`/`REVIEW_FAILED` 返回占位，终态返回最新一条审查记录（`pageReviewRecords(1,1,contractId)` 取首条）。
  - 注入 `RabbitTemplate`、加 `@Slf4j`。
- 改 `contract/controller/ContractController.java`：加 `GET /api/contracts/{id}/review-result`（前端轮询）。

### 前端（改 5）
- `mock/contracts.ts`：`ReviewStatus` 增加 `REVIEWING`、`REVIEW_FAILED`。
- `api/contractReal.ts`：`parseContract` 返回占位（REVIEWING）；新增 `getContractReviewResult(contractId)`。
- `api/contractService.ts`：开关层透传 `getContractReviewResult`（mock 占位、不会被调用）。
- `views/contract/ContractDetailView.vue`：`handleTriggerReview` 改为触发后轮询（`pollReviewResult`，最多约 30s），`reviewStatusText` 补两个新状态文案。
- `api/dashboardService.ts`：`reviewStatusDist` 的 `Record<ReviewStatus,string>` 补两个新状态键，修类型错误。

### 状态取值
合同 `reviewStatus` 新增 `REVIEWING`、`REVIEW_FAILED`，均为字符串取值，**不改表结构**。

## 3. 验证（JDK17 + 本机 RabbitMQ 4.3.2 / OTP 27）

- 后端编译通过、前端 `vue-tsc` 通过。
- 后端启动连上 broker；触发 `POST /contracts/{id}/parse` 0.049s 返回 `REVIEWING`。
- 带真实合同文本轮询：约 0.5s 后变 `AI_REVIEWED`（riskLevel=HIGH，reviewType=AI），4s 后状态稳定不被覆盖。
- 队列 `contract.review.queue` published/delivered 同步 +1。
- 无 broker 同步回落：发消息失败 → 当场 `processReview`（沿用阶段一同思路，未单独再测，逻辑同构）。

## 4. 过程中发现并修复的关键 bug

**异步线程无 HTTP 请求上下文导致审计报错。**
首次联调时合同消息反复失败进死信、状态被覆盖成 `REVIEW_FAILED`，且产生重复审查记录。根因：`AuditLogHelper` 的自动解析重载会读注入的 `HttpServletRequest`，而消费者是后台线程、无请求上下文，抛 `IllegalStateException: No thread-bound request found`，使 `processReview` 在写审计时异常 → 监听器失败 → 重试 3 次（每次重复写记录）→ 进死信。
修复：`processReview` 三处审计改用 `AuditLogHelper` 的**显式操作人重载**（`operatorId=null, operatorRole="SYSTEM"`），不读请求。语义上异步审查的操作人记为 SYSTEM 合理。
> 阶段一 `processOcr` 未调 `AuditLogHelper`，无此问题。

## 5. 影响与回归
- AI 降级语义（AI 不可用→人工，SRS RR-001/010）保持；只是从请求线程搬到消费者，且审计操作人由具体用户变为 SYSTEM（异步任务）。
- 触发审查接口语义变化：从「同步返回审查记录」改为「返回审查中 + 前端轮询」。
- 审查记录、合同 reviewStatus 更新逻辑复用原方法，判定规则未改。

## 6. 待办 / 备注
- 本批改动（后端 6 文件 + 前端 5 文件）尚未提交，需 `git add` 新增文件后提交。
- 联调期间在合同 `2066401760318152706` 上产生了若干条重复审查记录（修复前重试所致），最新状态为 `AI_REVIEWED`，不影响展示；如需可手动清理多余记录。
- 阶段一、二都依赖本机 RabbitMQ；环境搭建见《RabbitMQ环境搭建指南_发组员_2026-06-19》。
