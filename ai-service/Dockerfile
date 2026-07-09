# SCM ai-service real-OCR image (FastAPI + PaddleOCR).
# 构建上下文 = 本目录 ai-service/。
# 用法见 deploy/docker-compose.yml 的 ai-service 服务块。
FROM python:3.11-slim

# OpenCV / PaddlePaddle 运行期需要系统库；部分 PaddleOCR 依赖在
# slim 镜像里可能需要本地编译 wheel，因此保留最小编译工具链。
RUN apt-get update && apt-get install -y --no-install-recommends \
        build-essential \
        libgl1 \
        libglib2.0-0 \
        libgomp1 \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# 先装依赖（利用分层缓存）。PaddleOCR 一套较大，构建会拉几 GB、较慢。
COPY requirements.txt requirements-paddle.txt ./
RUN pip install --no-cache-dir --upgrade pip setuptools wheel \
    && pip install --no-cache-dir -r requirements.txt -r requirements-paddle.txt

# 再拷应用代码（改代码不必重装依赖）。
COPY app ./app

# 默认真实 PaddleOCR 模式；可在 compose / -e 覆盖回 mock。
ENV AI_OCR_MODE=paddle \
    AI_ENABLE_PADDLE=true \
    AI_OCR_LANG=ch \
    PYTHONUNBUFFERED=1

EXPOSE 8000

# 首次收到识别请求时会自动下载 PP-OCRv4 模型到 /root/.paddleocr，
# compose 用命名卷缓存，避免每次重启重下。
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
