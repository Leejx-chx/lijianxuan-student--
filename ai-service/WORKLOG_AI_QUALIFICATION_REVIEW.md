# AI Qualification Review Worklog

## 1. Goal

Complete the basic AI qualification review and warning flow inside
`ai-service` only, with an independently runnable OCR endpoint.

## 2. Completed Work

- Implemented `POST /ocr/recognize`
- Added structured OCR response fields
- Added supplier consistency checks
- Added expiry warning logic
- Added manual review downgrade status
- Implemented mock OCR mode
- Implemented real PaddleOCR pipeline
- Added PDF-to-image OCR flow through PyMuPDF
- Rebuilt local runtime from Python `3.13` to Python `3.11`
- Installed PaddleOCR and PaddlePaddle successfully in the new `.venv`
- Added `.env.example` and `.env` for OCR runtime configuration

## 3. Runtime Status

Current local runtime:

- Python `3.11.9`
- virtual environment: `ai-service/.venv`
- PaddleOCR import: passed
- PaddleOCR initialization: passed
- PaddleOCR image recognition: passed after pinning PaddlePaddle to `2.6.2`
- Paddle model download: completed

## 4. Environment Variables

Current local `.env` values:

```env
AI_PORT=8000
AI_OCR_LANG=ch
AI_OCR_MODE=paddle
AI_OCR_WARNING_DAYS=30
AI_ENABLE_PADDLE=true
AI_OCR_USE_GPU=false
AI_OCR_PDF_MAX_PAGES=3
AI_OCR_RENDER_SCALE=2.0
```

## 5. Test Coverage Performed

Verified locally:

- Python environment rebuilt successfully
- base dependencies installed
- OCR dependencies installed
- `paddle` import passed
- `PaddleOCR` import passed
- `PaddleOCR(...)` initialization passed
- service code compiles successfully
- direct PaddleOCR image recognition passed with `paddlepaddle==2.6.2`
- `pip check` reported no broken requirements
- `/health` returned `{"status":"ok","service":"scm-ai-service"}`
- `/docs` returned HTTP `200`
- `/ocr/recognize` returned `ocr_mode=paddle` through the HTTP API
- HTTP OCR test extracted company name, credit code and expiry date successfully
- HTTP OCR test returned `warning_status=normal`
- `/ocr/recognize` with PDF input returned `ocr_mode=paddle`
- supplier name mismatch returned `warning_status=mismatch`
- qualification expiring in 15 days returned `warning_status=expiring_soon`
- expired qualification returned `warning_status=expired`
- unsupported file type returned `supported=false` and `manual_review_required=true`

Latest retest on `2026-06-14`:

- `.venv` recovered and runs with Python `3.11.9`
- `fastapi`, `uvicorn`, `paddleocr`, `paddlepaddle`, `pymupdf`, `pillow`, `numpy` and `httpx` imports passed
- local FastAPI service started successfully on `http://127.0.0.1:8000`
- OCR HTTP regression checks passed in PaddleOCR mode
- local HTTP test client must bypass system proxy for localhost requests, for example `httpx.Client(trust_env=False)`

## 6. Known Limitations

- OCR extraction rules for company name, credit code and expiry date are still basic
- non-OCR modules (`nlp`, `search`) remain skeleton implementations
- no database persistence is implemented
- manual review is represented by status only, not a full workflow
- PaddlePaddle `3.3.1` caused a Windows CPU `OneDnnContext` runtime error, so the project currently pins `paddlepaddle==2.6.2`

## 7. Team Collaboration Notes

- Team members should use Python `3.11`
- Do not share `.venv`
- Rebuild the environment locally using the documented commands in `README.md`
- Use `.env.example` as the template for local setup

## 8. Recommended Start Commands

```bash
.\.venv\Scripts\python.exe -m uvicorn app.main:app --reload --port 8000
```

If needed, switch to mock mode by editing `.env`:

```env
AI_OCR_MODE=mock
AI_ENABLE_PADDLE=false
```

## 9. 2026-06-15 LLM Observability Update

Added explicit runtime logging in `app/services/nlp_service.py` for the AI
review second-pass path:

- log when LLM review is skipped because it is not configured
- log when LLM review succeeds and returns normalized JSON
- log when LLM review fails and the service falls back to the rule result

This makes it easier to tell whether the review flow is:

- not using LLM at all
- successfully using LLM
- or hitting an external runtime failure and degrading safely
