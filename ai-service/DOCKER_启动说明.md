# ai-service Docker 一键启动说明 / Docker Quick Start

> 日期：2026-06-14
> 目的：把资质 OCR 微服务（ai-service，真实 PaddleOCR）容器化，做到 **一键启动、长期稳定运行**，不用每次手动开窗口跑 uvicorn。
> 背景：之前用命令行手动起 uvicorn，窗口一关或进程被回收服务就停，后端会报"AI 服务暂不可用"。容器化后由 Docker 守护，`restart: unless-stopped` 自动拉起。

## 改了什么（本次新增，均不影响队友已有服务）

| 文件 | 说明 |
| --- | --- |
| `ai-service/Dockerfile`（新增） | python:3.11-slim 基础镜像 + 系统库(libgl1/libglib2.0-0/libgomp1) + 装 `requirements.txt`+`requirements-paddle.txt` + 应用代码；默认真实 OCR 模式 |
| `ai-service/.dockerignore`（新增） | 排除 `.venv/`、`.env`、测试脚手架(`_*`)、日志、md，避免进镜像 |
| `deploy/docker-compose.yml`（**仅新增** `ai-service` 服务块 + `paddle-models` 卷） | 队友原有 mysql/redis/rabbitmq/minio/milvus 服务一行未动 |

> 真实 OCR 开关（`AI_OCR_MODE=paddle`/`AI_ENABLE_PADDLE=true`）直接写在 compose 的 `environment`，**不依赖 `.env` 文件**（`.env` 是 gitignore 的本地文件，队友机器上没有）。所以队友拉代码后无需手动建 .env、也无需在本机装 paddle 依赖——**镜像里已经装好**。

## 怎么用

> 前提：装了 Docker Desktop 并已启动。本服务只容器化 ai-service，**后端/前端仍在主机直接跑**（后端通过 `http://localhost:8000` 调用本容器）。

在项目根 `11group/` 下执行：

```bash
# 构建并后台启动（首次构建会拉 paddle 一套，几 GB、较慢，耐心等）
docker compose -f deploy/docker-compose.yml up -d --build ai-service

# 看日志（确认 Uvicorn running）
docker compose -f deploy/docker-compose.yml logs -f ai-service

# 停止
docker compose -f deploy/docker-compose.yml stop ai-service

# 重启
docker compose -f deploy/docker-compose.yml restart ai-service
```

> 只起 ai-service 用 `... up -d ai-service`；要连基础设施一起起就去掉末尾的 `ai-service`。

## 怎么验证是真实 OCR

1. 浏览器开 [http://localhost:8000/docs](http://localhost:8000/docs) → `POST /ocr/recognize` → Try it out → 传一张资质图 → Execute
2. 或命令行：
   ```bash
   curl.exe http://localhost:8000/health
   # {"status":"ok","service":"scm-ai-service"}
   ```
3. 看返回里 **`"ocr_mode":"paddle"`** = 真实识别；`processing_message` 显示 `PaddleOCR recognition completed successfully.`

## 说明 / 注意

- **首次识别**会自动下载 PP-OCRv4 模型(~17MB)到容器内 `/root/.paddleocr`，已用命名卷 `paddle-models` 缓存，**重启不会重下**。
- 想临时回 mock 模式：`docker compose ... run -e AI_OCR_MODE=mock ...`，或改 compose 里 environment。
- **本说明文件由本机环境产出，尚未在装了 Docker 的机器上实跑构建验证**（本机未装 Docker）。请装了 Docker 的队友首次 `up --build` 跑一遍确认；若 paddle linux wheel 或系统库有出入，按报错微调 Dockerfile 即可。
- 端口固定 8000，与主机手动起 uvicorn 二选一，别同时占用。
