# scm-ai-service

AI capability service for the SCM platform. This subproject provides:

- OCR-based qualification recognition
- Contract NLP parsing skeleton
- Vector search skeleton

The current OCR path supports both:

- `mock` mode for fast local development
- `paddle` mode for real PaddleOCR-based recognition

## Tech Stack

- FastAPI
- PaddleOCR
- PaddlePaddle
- Pillow + numpy
- PyMuPDF

## Project Structure

```text
app/
├── main.py
├── core/config.py
├── api/
│   ├── ocr.py
│   ├── nlp.py
│   └── search.py
├── services/
│   ├── ocr_service.py
│   ├── nlp_service.py
│   └── vector_service.py
├── models/schemas.py
└── utils/
```

## Recommended Python Version

Use Python `3.11`.

The previous Python `3.13` environment was not suitable for stable PaddleOCR +
PaddlePaddle installation. The current local environment has been rebuilt with
Python `3.11.9`.

## Local Setup

Create the virtual environment:

```bash
py -3.11 -m venv .venv
```

Install base dependencies:

```bash
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
```

Install OCR dependencies:

```bash
.\.venv\Scripts\python.exe -m pip install -r requirements-paddle.txt
```

## Environment Variables

Copy `.env.example` to `.env` if needed.

Current recommended values:

```env
AI_PORT=8000
AI_OCR_LANG=ch
AI_OCR_MODE=paddle
AI_OCR_WARNING_DAYS=30
AI_ENABLE_PADDLE=true
AI_OCR_USE_GPU=false
AI_OCR_PDF_MAX_PAGES=3
AI_OCR_RENDER_SCALE=2.0
AI_LLM_ENABLED=false
AI_LLM_BASE_URL=https://api.openai.com/v1
AI_LLM_API_KEY=
AI_LLM_MODEL=gpt-4o-mini
AI_LLM_TIMEOUT_SECONDS=30
AI_LLM_MAX_CONTRACT_CHARS=6000
```

## Run

```bash
.\.venv\Scripts\python.exe -m uvicorn app.main:app --reload --port 8000
```

## API Docs

- [http://localhost:8000/docs](http://localhost:8000/docs)
- [http://localhost:8000/health](http://localhost:8000/health)

## OCR Endpoint

### `POST /ocr/recognize`

Form fields:

- `file` required
- `supplier_name` optional
- `supplier_credit_code` optional
- `warning_days` optional

The endpoint returns:

- extracted company name
- extracted unified social credit code
- extracted expiry date
- OCR mode and processing message
- match results against supplier master data
- warning result:
  - `normal`
  - `expiring_soon`
  - `expired`
  - `mismatch`
  - `manual_review_required`

## Current Runtime Notes

- `mock` mode is stable and suitable for demos and integration tests
- `paddle` mode runs successfully in the rebuilt Python 3.11 environment
- PaddlePaddle is pinned to `2.6.2` because `3.3.1` raised a Windows CPU `OneDnnContext` runtime error during OCR inference
- The service still returns structured `manual_review_required` responses if OCR execution fails
- PDF OCR is implemented by rendering pages to images before recognition

## Contract NLP Endpoint

### `POST /nlp/parse-contract`

JSON fields:

- `text` required
- `supplier_name` optional
- `contract_amount` optional
- `contract_no` optional
- `contract_name` optional

The endpoint first runs deterministic contract-review rules, then optionally
sends the contract context, original text and rule result to an
OpenAI-compatible external LLM endpoint for second-pass judgement.

LLM mode is disabled by default. To enable it, set:

```env
AI_LLM_ENABLED=true
AI_LLM_BASE_URL=https://api.openai.com/v1
AI_LLM_API_KEY=your_api_key
AI_LLM_MODEL=gpt-4o-mini
```

If the external model is not configured or fails, the endpoint falls back to
the rule-based result so the integration flow stays available.
