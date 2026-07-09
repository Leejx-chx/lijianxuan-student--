# 开发日志：资质 OCR 异步化（RabbitMQ）阶段一

> 日期：2026-06-19
> 范围：`backend`（资质模块 + 公共配置）、`frontend`（资质上传页）
> 关联：老师推荐使用 RabbitMQ；落地为「资质 OCR 异步解析」。设计见项目外《AI解析异步化_RabbitMQ_设计与实施文档_2026-06-19》。

## 1. 本次目标（阶段一）

把资质上传时「同步等 AI OCR」改为「异步」：上传秒返回「解析中」，后台消费者异步调 ai-service 解析并回填，前端轮询结果。要求改动小、不改判定规则、没装 RabbitMQ 也能用。

## 2. 改动内容

### 后端（新增 3）
- `common/config/RabbitConfig.java`：交换机 `scm.ai.exchange`、业务队列 `qualification.ocr.queue`、死信交换机/队列 `qualification.ocr.dlq`、JSON 消息转换器。
- `ai/mq/QualificationOcrMessage.java`：消息体，仅携带 `qualificationId`。
- `ai/mq/QualificationOcrConsumer.java`：`@RabbitListener` 消费者；正常队列调 `processOcr`，死信队列把记录标记 `PARSE_FAILED`。

### 后端（改 4）
- `supplier/service/impl/QualificationServiceImpl.java`：
  - `recognizeAndSave` 拆为「提交」：存文件 → 落 `PARSING` 记录 → 发消息 → 立即返回；**发消息失败则当场同步回落 `processOcr`**（没装 RabbitMQ 也能用）。
  - 新增 `processOcr(id)`：消费者/同步回落共用，调 OCR（失败降级人工，语义同原实现）→ 更新记录为 `PENDING`/写预警/重算评分。
  - 新增 `getResult(id)`：供前端轮询；`PARSING`/`PARSE_FAILED` 带状态返回，完成则由存储的 `extractedData` 还原 OCR 结果复用 `buildResult`。
  - 注入 `RabbitTemplate`、加 `@Slf4j`；新增 `readStoredFile/filenameFromUrl/parseStoredOcr` 私有方法。
- `supplier/service/QualificationService.java`：接口加 `processOcr`、`getResult`。
- `supplier/controller/QualificationController.java`：加 `GET /api/suppliers/qualifications/{id}/result`。
- `resources/application-dev.yml`：加监听器重试参数（max-attempts=3、退避、`default-requeue-rejected=false` 转死信）。

### 前端（改 3）
- `api/qualificationReal.ts`：加 `getQualificationResult(id)`。
- `api/qualificationService.ts`：开关层透传 `getQualificationResult`。
- `views/supplier/QualificationView.vue`：上传后改为拉取/轮询结果（`warningStatus==='parsing'` 触发轮询；先立即查一次，未完成再每 2s 轮询，最多约 30s；`PARSE_FAILED` 提示重试）。

### 状态取值
新增 `PARSING`（解析中）、`PARSE_FAILED`（解析失败），均为 `qualification_status` 字符串取值，**不改表结构**。

> 对设计文档的一处据实改进：原文档说「前端轮询列表」，但该页是就地展示单条 OCR 富结果（列表不含这些字段），故新增 `getResult` 单条结果接口供轮询。方向不变。

## 3. 验证过程与结果（JDK17）

### 3.1 编译 / 类型检查
- 后端 `mvn compile` 通过；前端 `vue-tsc --noEmit` 通过。

### 3.2 无 RabbitMQ（同步回落）
- 后端在没有 broker 时正常启动（@RabbitListener 连接重试告警非致命）。
- 上传 `code=0`、约 0.05~0.09s 返回；发消息失败 → 同步回落 `processOcr` → 记录变 `PENDING`；`getResult` 还原出完整识别结果（公司名/信用代码/有效期/置信度/ocrMode=mock）。
- 不存在的 id → 业务码 `1002`（非 500）。

### 3.3 有 RabbitMQ（真·异步）
本机当天装好 RabbitMQ 4.3.2 + Erlang OTP 27.3.4.12（详见项目外《RabbitMQ环境搭建指南》与本机记忆）。
- 后端启动连上 broker：`Created new connection ... amqp://guest@127.0.0.1:5672/`。
- 上传 0.087s 返回 `status=PARSING`（走队列，非同步回落）；约 0.4s 后 `getResult` 变 `PENDING` 并回填公司名。
- 队列计数：`qualification.ocr.queue` published=3/delivered=3。
- 死信验证：上传后删其磁盘文件 → 重投该 id 消息 → 消费者读不到文件抛异常 → 重试耗尽 → 进 `qualification.ocr.dlq`（delivered=1）→ 记录标记 `PARSE_FAILED`。

## 4. 影响与回归
- AI 降级语义（AI 不可用 → 人工复核，SRS RR-001/010）保持不变，仅从上传线程搬到消费者。
- 资质审核、风险评分、到期预警逻辑复用原私有方法，判定规则未改。
- 上传接口语义变化：从「同步返回 OCR 结果」改为「返回解析中 + 前端轮询」。

## 5. 待办 / 后续
- 阶段二：合同 AI 审查同模式异步化（`contract.review.queue` 等），跑通阶段一后再做。
- 本批改动（后端 7 文件 + 前端 3 文件）尚未提交，需 `git add` 新增文件后提交。
- 装 RabbitMQ 的踩坑（中文主机名 nodistribution、Erlang 版本、cookie）已整理为组员指南。
