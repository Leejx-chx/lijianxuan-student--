# AI Service Interface Test Report

## 1. Test Overview

This report records the interface test results for `ai-service`, with focus on
the AI qualification OCR review and warning flow.

Test date: 2026-06-14  
Test target: `http://127.0.0.1:8000`  
Test scope: FastAPI health/docs, OCR, NLP skeleton, search skeleton  
Test result: Passed

## 2. Runtime Environment

| Item | Value |
| --- | --- |
| Python | 3.11.9 |
| FastAPI | 0.136.3 |
| Uvicorn | 0.49.0 |
| PaddleOCR | 2.10.0 |
| PaddlePaddle | 2.6.2 |
| OCR mode | paddle |
| GPU | false |
| Service URL | `http://127.0.0.1:8000` |
| Local HTTP client note | `httpx.Client(trust_env=False)` was used to avoid localhost requests being routed through system proxy |

Environment variables:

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

## 3. Test Summary

| Metric | Count |
| --- | ---: |
| Total cases | 12 |
| Passed | 12 |
| Failed | 0 |
| Pass rate | 100% |

## 4. Test Cases

| Case ID | Interface | Scenario | Expected Result | Actual Result | Status |
| --- | --- | --- | --- | --- | --- |
| AI-API-001 | `GET /health` | Health check | HTTP 200 and `status=ok` | Returned `{"status":"ok","service":"scm-ai-service"}` | Pass |
| AI-API-002 | `GET /docs` | Swagger UI | HTTP 200 | Returned HTTP 200 | Pass |
| AI-API-003 | `GET /openapi.json` | OpenAPI schema | Includes OCR/NLP/Search paths | Included `/ocr/recognize`, `/nlp/parse-contract`, `/search/query` | Pass |
| AI-OCR-001 | `POST /ocr/recognize` | Normal qualification image | `ocr_mode=paddle`, `warning_status=normal` | Extracted company, credit code and expiry date; returned `normal` | Pass |
| AI-OCR-002 | `POST /ocr/recognize` | Supplier name mismatch | `warning_status=mismatch` | Returned `mismatch`, `match_supplier_name=false` | Pass |
| AI-OCR-003 | `POST /ocr/recognize` | Qualification expiring in 15 days | `warning_status=expiring_soon` | Returned `expiring_soon` | Pass |
| AI-OCR-004 | `POST /ocr/recognize` | Expired qualification | `warning_status=expired` | Returned `expired` | Pass |
| AI-OCR-005 | `POST /ocr/recognize` | Unsupported file type | `supported=false`, `manual_review_required` | Returned unsupported file response | Pass |
| AI-OCR-006 | `POST /ocr/recognize` | Missing file field | HTTP 422 | Returned FastAPI validation error | Pass |
| AI-OCR-007 | `POST /ocr/recognize` | PDF qualification OCR | `ocr_mode=paddle`, `warning_status=normal` | Rendered PDF and returned `normal` | Pass |
| AI-NLP-001 | `POST /nlp/parse-contract` | Contract parse skeleton | HTTP 200 with schema fields | Returned empty structured schema | Pass |
| AI-SEARCH-001 | `POST /search/query` | Search skeleton | HTTP 200 with list response | Returned empty list | Pass |

Retest note on `2026-06-14`: OCR regression cases were rerun after the Python
environment recovered. The local service started successfully and the OCR
cases below all passed in PaddleOCR mode:

- health check
- OpenAPI schema check
- normal image OCR
- supplier name mismatch
- expiring-soon warning
- expired warning
- unsupported file type downgrade
- PDF OCR

## 5. Key OCR Verification Results

Normal image OCR response highlights:

```json
{
  "company_name": "DemoSupplyChainCompanyLtd",
  "unified_social_credit_code": "91350100MA8MOCK001",
  "expiry_date": "2026-09-12",
  "ocr_mode": "paddle",
  "match_supplier_name": true,
  "match_credit_code": true,
  "warning_status": "normal",
  "manual_review_required": false
}
```

PDF OCR response highlights:

```json
{
  "file_name": "qualification.pdf",
  "file_type": "pdf",
  "ocr_mode": "paddle",
  "warning_status": "normal",
  "processing_message": "PaddleOCR recognition completed successfully."
}
```

## 6. Findings

- No blocking interface defect was found in this test round.
- OCR image and PDF recognition both completed through PaddleOCR.
- The OCR field extraction rules can handle the tested English demo certificate text.
- NLP and search interfaces are reachable, but they are still skeleton implementations and return empty/default results by design.

## 7. Remaining Risks

- Real Chinese business license images may require stronger extraction rules for company name, social credit code and validity period.
- OCR accuracy depends on image quality, scan angle and document layout.
- The current AI service does not persist OCR or warning results.
- Manual review is represented by response status only; there is no workflow endpoint yet.

## 8. Conclusion

The `ai-service` interfaces are runnable and pass the current test matrix.
The AI qualification review story has a demonstrable service-level flow:

`file upload -> PaddleOCR recognition -> structured field extraction -> supplier consistency check -> expiry warning result`.
