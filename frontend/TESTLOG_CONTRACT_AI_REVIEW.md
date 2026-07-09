# Contract AI Review Test Log

> Date: 2026-06-14  
> Story: US-2.2 AI 智能合同审查  
> Scope: Backend trigger/write-back, AI rule parsing, frontend review actions.

## Test Matrix

| Area | Case | Expected Result | Status |
| --- | --- | --- | --- |
| Backend | `mvn -q -DskipTests compile` | Backend compiles with updated AI request/client/service code | Blocked: `mvn` not installed/in PATH on this machine |
| AI service | Python syntax check for `app/api/nlp.py` and `app/models/schemas.py` | Files pass syntax validation | Passed |
| Frontend | `npm run build` | TypeScript and Vite production build pass | Passed |
| AI risk rules | Party B differs from associated supplier | Returns `HIGH` risk and supplier mismatch point | Passed |
| AI risk rules | Text/system amount mismatch | Returns `MEDIUM` amount consistency point | Passed |
| AI risk rules | Missing payment/signature/liability | Returns completeness warnings or medium risk | Passed |
| AI risk rules | Complete low-risk text | Returns `LOW` or informational review point | Passed |
| AI LLM mode | `AI_LLM_ENABLED=false` or no API key | Skips external model and returns rule result | Passed |
| AI LLM mode | OpenAI-compatible endpoint configured | Sends contract context + rule result to `/chat/completions` | Passed with DeepSeek OpenAI-compatible endpoint |
| Backend degradation | AI service unavailable | Creates manual review record and sets contract `MANUAL_REVIEW` | Manual/API scenario |
| Frontend | Trigger review with empty text | Shows warning and does not call API | Manual UI scenario |
| Frontend | Trigger review with text | Calls parse endpoint and refreshes report | Manual UI scenario |
| Frontend | Manual review confirmation | Updates latest review to `APPROVED` and refreshes status | Manual UI scenario |

## API Scenarios

### Trigger AI Review

```http
POST /api/contracts/{id}/parse
Content-Type: application/json

{
  "contractId": "{id}",
  "text": "甲方：采购方。乙方：错误供应商。合同金额：10000元。付款方式：尽快付款。"
}
```

Expected:

- backend calls `POST /nlp/parse-contract`
- response writes `contract_review_record`
- high-risk supplier/payment points appear in `riskPoints`
- contract `reviewStatus` becomes `AI_REVIEWED`

### Confirm Manual Review

```http
PUT /api/contract-review-records/{recordId}
Content-Type: application/json

{
  "contractId": "{contractId}",
  "reviewType": "MANUAL",
  "reviewStatus": "APPROVED",
  "riskLevel": "HIGH",
  "reviewSummary": "人工复核已确认。",
  "riskPoints": "[]",
  "reviewedTime": "2026-06-14T00:00:00"
}
```

Expected:

- review record updates to `APPROVED`
- contract master `reviewStatus` also becomes `APPROVED`

## Known Limits

- Real contract file parsing is not covered here.
- Text input is currently supplied by the detail-page dialog or future parsing output.
- AI logic is rule-based for course acceptance and demo use.
- Optional external LLM judgement is supported but disabled by default.
- Backend Maven compile could not be run in this environment because neither
  `mvn` nor a Maven wrapper exists under `11group/backend`.

## Executed Commands

```bash
python -m py_compile app\api\nlp.py app\models\schemas.py
.\.venv\Scripts\python.exe - <AI rule scenario script>
npm run build
mvn -q -DskipTests compile
```

`mvn -q -DskipTests compile` failed before compilation with:

```text
mvn : The term 'mvn' is not recognized as the name of a cmdlet...
```

AI rule scenario results:

```text
supplier_mismatch HIGH ['合同乙方与关联供应商不匹配']
amount_mismatch MEDIUM ['合同文本金额与系统登记金额不一致']
missing_clauses MEDIUM ['缺少违约责任条款', '缺少付款方式', '缺少签章或签署信息']
low_risk LOW ['关键条款已初步识别']
```

LLM fallback configuration checked:

```text
AI_LLM_ENABLED default false; without AI_LLM_API_KEY, ai-service returns the rule result and does not call an external endpoint.
```

External LLM scenario result:

```text
AI_LLM_ENABLED=true
AI_LLM_BASE_URL=https://api.deepseek.com
AI_LLM_MODEL=deepseek-v4-flash
risk_level=HIGH
review_summary=二次判别确认：合同主体不一致（乙方为错误供应商，关联供应商为正确供应商），付款条件模糊（尽快付款），缺少违约责任及签章信息，存在高风险。（已结合规则初筛与大模型判别）
risk_points=['付款条件表述模糊', '合同乙方与关联供应商不匹配', '缺少违约责任条款', '缺少签章或签署信息']
```

The API key was supplied through temporary environment variables for the test
and was not written into repository files.

## 2026-06-14 Retest After Teammate Upload Merge

Context:

- The teammate's upload/fulfillment changes were pulled, and conflict sections were resolved by keeping the git version.
- Re-tested the AI contract review chain before backend/frontend integration.
- DeepSeek credentials were injected only through temporary PowerShell environment variables and were not persisted in repo files.

### Independent AI Service Checks

| Case | Command / Target | Result |
| --- | --- | --- |
| Python syntax check | `.\.venv\Scripts\python.exe -m py_compile app\api\nlp.py app\models\schemas.py app\services\nlp_service.py app\core\config.py` | Passed |
| Function-level LLM review | Direct call to `parse_contract(...)` with supplier mismatch + vague payment text | Passed: `risk_level=HIGH`; risk points included payment ambiguity, supplier mismatch, missing liability, missing signature |
| Function-level amount mismatch | Direct call to `parse_contract(...)` with text amount `20000` and system amount `10000` | Passed: `risk_level=MEDIUM`; risk points included amount mismatch and missing liability |
| HTTP health check | `GET http://127.0.0.1:8000/health` | Passed: `{"status":"ok","service":"scm-ai-service"}` |
| HTTP contract parse | `POST http://127.0.0.1:8000/nlp/parse-contract` | Passed: `risk_level=HIGH`; response included LLM summary suffix `已结合规则初筛与大模型判别` |

Representative HTTP parse result:

```text
risk_level=HIGH
party_b=错误供应商
amount=10000元
review_summary=合同存在主体不一致、付款条件模糊、缺少违约责任及签章信息等多项风险，需立即人工复核并修正。（已结合规则初筛与大模型判别）
risk_titles=['付款条件表述模糊', '合同乙方与关联供应商不匹配', '缺少违约责任条款', '缺少签章或签署信息']
```

### Frontend / Backend Integration Readiness

| Check | Result |
| --- | --- |
| Frontend dev server | Port `5173` is listening and `GET http://localhost:5173` returns `200 OK` |
| Frontend build | `npm run build` passed |
| Frontend API mode | `frontend/src/api/config.ts` has `USE_REAL_API = true`, so the app expects backend `8080` |
| Frontend proxy to backend | `GET http://localhost:5173/api/system/health` failed because backend `8080` is unavailable |
| Backend health | `GET http://127.0.0.1:8080/api/system/health` failed: unable to connect |
| Backend local run tools | `java`, `mvn`, and Maven wrapper are not available in PATH/project |
| Docker infrastructure | Docker CLI exists, but Docker Desktop daemon is not running |
| Backend runnable artifact | `backend/target` contains compiled classes only; no runnable jar/war was found |

### Integration Status

The AI service is ready for integration at `http://127.0.0.1:8000`.

Full end-to-end integration through:

```text
frontend -> /api/contracts/{id}/parse -> backend 8080 -> ai-service 8000 -> DeepSeek
```

is currently blocked because backend `8080` is not running and this machine does not currently expose Java/Maven or a runnable backend artifact.

Additional frontend note after the merge:

- `frontend/src/mock/contracts.ts` still contains mock `parseContract(...)` and `confirmReview(...)`.
- `frontend/src/api/contractReal.ts` and `frontend/src/api/contractService.ts` currently do not export real `parseContract(...)` / `confirmReview(...)`.
- `frontend/src/views/contract/ContractDetailView.vue` currently shows a manual review button, but it has no click handler; the AI trigger button from the earlier implementation is not present in the pulled version.
- Therefore, even after backend starts, the current frontend code cannot trigger AI review from the detail page until those frontend bindings are restored/merged with the teammate's fulfillment UI.

## 2026-06-15 Closing Test Round

This round was executed after restoring the frontend AI review bindings and
fixing backend logical-delete default fill.

### Environment

- Date: `2026-06-15`
- Frontend: `http://localhost:5173`
- Backend: `http://127.0.0.1:8080`
- AI service: `http://127.0.0.1:8000`
- LLM provider: DeepSeek OpenAI-compatible endpoint

### Build / Service Checks

| Area | Command / Check | Result |
| --- | --- | --- |
| Frontend | `npm run build` | Passed |
| Backend | `mvn -q -DskipTests compile` | Passed |
| AI service | `GET /health` | Passed |
| Backend | `GET /api/system/health` | Passed |

### Real Integration Checks

| Case | Result |
| --- | --- |
| Create real contract master | Passed |
| Trigger `POST /api/contracts/{id}/parse` | Passed |
| Review record inserted into `contract_review_record` | Passed |
| Review record query by `contractId` | Passed after backend `deleted=0` fill fix |
| Manual review confirmation `PUT /api/contract-review-records/{id}` | Passed |
| Contract master `reviewStatus` synced to `APPROVED` | Passed |

### Acceptance Mapping

| AC | Verification Result |
| --- | --- |
| AC1: upload完成后生成“智能审查报告” | Passed at module/system level: real `parse` call generated review record and detail page now has refresh path |
| AC2: 金额大小写不一致标记中风险 | Passed at AI rule level in prior rule tests; real API path is available |
| AC3: 乙方与关联供应商不匹配标记高级风险 | Passed at AI rule/LLM level in prior tests; real backend parse path is available |
| AC4: 缺签章页或关键条款给出完整性警告 | Passed in real `parse` integration round; returned completeness warnings |
| AC5: 报告保留人工复核入口 | Passed: frontend detail page now exposes manual confirmation action and backend updates status |

### Important Defect Fixed During Closing

Root cause:

- inserted rows in `contract` / `contract_review_record` could have
  `deleted=null`
- MyBatis-Plus logical delete filtering then excluded them from page queries

Fix:

- added default insert fill `deleted=0` in
  `backend/src/main/java/com/scm/common/config/MybatisMetaObjectHandler.java`

Impact:

- contract list query can now return newly created contracts
- review record list query can now return newly inserted AI review results
- frontend detail refresh can now see the latest AI report

### Real Test Data Used

- supplier id: `2065995285531049986`
- contract id: `2066367401623363585`
- review record id: `2066367488487399425`
- contract no: `CON-AI-TEST-001`

### Executed Commands

```bash
npm run build
mvn -q -DskipTests compile
GET  http://127.0.0.1:8000/health
GET  http://127.0.0.1:8080/api/system/health
POST http://127.0.0.1:8080/api/contracts
POST http://127.0.0.1:8080/api/contracts/{id}/parse
GET  http://127.0.0.1:8080/api/contract-review-records?contractId={id}
PUT  http://127.0.0.1:8080/api/contract-review-records/{recordId}
GET  http://127.0.0.1:8080/api/contracts/{id}
```

### Remaining Risks

- Full end-to-end “上传文件 -> 自动抽取正文 -> 自动触发审查” still depends on the
  teammate upload/text-extraction workstream.
- The local environment still has no Redis / RabbitMQ running, but the current
  US-2.2 contract review path can be demonstrated without them.
