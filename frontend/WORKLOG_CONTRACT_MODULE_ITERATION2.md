# Contract Module Iteration 2 Worklog

## 1. Scope

This worklog records the current implementation progress for Iteration 2
contract-related stories, mainly:

- US-2.1 Contract upload and supplier association
- US-2.2 AI contract review
- US-2.3 Contract search and detail view
- partial support for US-2.4 fulfillment display

It is written for teammates who need to continue frontend/backend/AI
development and integration work.

## 2. Completed Work

### US-2.1 Update: Contract Upload and Supplier Association

Completed the Iteration 2 acceptance path for US-2.1:

- added real contract file upload endpoint `POST /api/contracts/upload`
- stored uploaded contract files under `backend/uploads/contracts`
- exposed `/uploads/**` static access for uploaded files
- added frontend file picker in the contract upload dialog
- blocked unsupported file formats before saving
- blocked files larger than 10MB before saving
- required supplier association before saving, with the exact prompt `请选择此合同关联的供应商`
- created the contract master record only after file upload succeeds
- showed `合同上传成功` after a successful upload and master-record creation
- loaded supplier selector options from supplier master data, not only suppliers already present in contracts
- updated supplier detail page to load related contracts via `fetchContracts({ supplierId })`

Main updated files:

- `backend/src/main/java/com/scm/contract/controller/ContractController.java`
- `backend/src/main/java/com/scm/common/config/UploadResourceConfig.java`
- `frontend/src/views/contract/ContractListView.vue`
- `frontend/src/views/supplier/SupplierDetailView.vue`
- `frontend/src/api/contractService.ts`
- `frontend/src/api/contractReal.ts`
- `frontend/src/mock/contracts.ts`

### Frontend

Implemented contract module page skeletons under:

- [ContractListView.vue](D:/scm/11group/frontend/src/views/contract/ContractListView.vue:1)
- [ContractDetailView.vue](D:/scm/11group/frontend/src/views/contract/ContractDetailView.vue:1)

Added contract data service layer:

- [contractService.ts](D:/scm/11group/frontend/src/api/contractService.ts:1)
- [contractReal.ts](D:/scm/11group/frontend/src/api/contractReal.ts:1)
- [contracts.ts](D:/scm/11group/frontend/src/mock/contracts.ts:1)

Integrated routes:

- `/contract`
- `/contract/:id`

Frontend capabilities now include:

- contract list page
- contract filters
- contract upload dialog
- supplier association selector
- contract detail page
- AI review report area
- supplier info area
- fulfillment timeline area
- mock/real API switch compatibility

### Backend

Enhanced contract query capability:

- added supplier name filtering
- added amount range filtering
- added contract status filtering
- added review status filtering
- added risk-level-based filtering

Main updated files:

- [ContractController.java](D:/scm/11group/backend/src/main/java/com/scm/contract/controller/ContractController.java:1)
- [ContractService.java](D:/scm/11group/backend/src/main/java/com/scm/contract/service/ContractService.java:1)
- [ContractServiceImpl.java](D:/scm/11group/backend/src/main/java/com/scm/contract/service/impl/ContractServiceImpl.java:1)
- [ContractQueryRequest.java](D:/scm/11group/backend/src/main/java/com/scm/contract/dto/ContractQueryRequest.java:1)

Added lightweight current-user resolver for row-level filtering:

- [CurrentUser.java](D:/scm/11group/backend/src/main/java/com/scm/common/auth/CurrentUser.java:1)
- [CurrentUserResolver.java](D:/scm/11group/backend/src/main/java/com/scm/common/auth/CurrentUserResolver.java:1)

Added AI contract review write-back flow:

- [ContractParseRequest.java](D:/scm/11group/backend/src/main/java/com/scm/contract/dto/ContractParseRequest.java:1)
- [ContractParseClient.java](D:/scm/11group/backend/src/main/java/com/scm/ai/client/ContractParseClient.java:1)
- [AiContractParseRequest.java](D:/scm/11group/backend/src/main/java/com/scm/ai/dto/AiContractParseRequest.java:1)
- [AiContractParseResponse.java](D:/scm/11group/backend/src/main/java/com/scm/ai/dto/AiContractParseResponse.java:1)
- [ContractAiReviewService.java](D:/scm/11group/backend/src/main/java/com/scm/contract/service/ContractAiReviewService.java:1)
- [ContractAiReviewServiceImpl.java](D:/scm/11group/backend/src/main/java/com/scm/contract/service/impl/ContractAiReviewServiceImpl.java:1)

New backend capability:

- `POST /api/contracts/{id}/parse`

This endpoint:

- sends contract text to `ai-service`
- receives parsed review result
- writes a `contract_review_record`
- updates contract `reviewStatus` to `AI_REVIEWED`

### AI Service

Extended contract parse skeleton to return usable review structure:

- [nlp.py](D:/scm/11group/ai-service/app/api/nlp.py:1)
- [schemas.py](D:/scm/11group/ai-service/app/models/schemas.py:1)

Current AI contract parsing now returns:

- `risk_level`
- `review_summary`
- `risk_points`
- extracted amount / dates / party_b / payment / liability

The current implementation is rule-based and demo-oriented, not production NLP.

## 3. Permission and Data Isolation Status

Supplier-side contract isolation has been partially completed.

Mechanism:

- frontend request layer now sends:
  - `X-Username`
  - `X-Role`
  - `X-Supplier-Id`
- backend contract query resolves current user from headers
- when role is `SUPPLIER`, contract list query is forced to current `supplierId`

This currently applies to:

- `GET /api/contracts`

Important note:

This is a lightweight transition solution before full JWT authentication and
server-side principal enforcement are implemented.

## 4. Real Test Data Added

For frontend supplier-portal and contract-view testing, the following demo data
was created through backend APIs:

- supplier:
  - name: `前端联调用供应商`
  - id: `2066064501446807553`
- supplier user:
  - username: `supplier_demo`
  - password: `123456`
- contract:
  - no: `CON-PORTAL-001`

Current issue:

- user creation succeeded
- contract creation succeeded
- but `POST /api/auth/login` for `supplier_demo / 123456` still returned
  login failure and needs further debugging

## 5. Validation Status

Verified successfully:

- backend tests
  - `mvn test`
- frontend type check
  - `npx vue-tsc --noEmit`
- AI Python syntax check for updated files

This means the current code is statically valid.

Current local-environment note:

- `npm run build` and `npm run dev` are currently blocked in this Codex sandbox by Vite/esbuild config loading with `Cannot read directory "../../..": Access is denied`.
- The frontend TypeScript/Vue check passes; the remaining build failure is an environment permission issue during Vite config loading, not a type error from the US-2.1 changes.

## 6. What Teammates Can Use Now

Teammates can already continue with:

- frontend contract page demo and UI polishing
- backend contract query API integration
- contract review record viewing
- fulfillment record viewing
- supplier-role contract isolation testing

## 7. Known Issues

### Issue 1: Supplier demo account login still fails

The record exists in database and password hash is written, but real login
still failed during test.

Recommended next debugging direction:

- re-check `sys_user` row content
- re-check BCrypt password hash versus login password
- verify backend login reads the same database and same row
- verify no dirty duplicate account exists

### Issue 2: Contract detail is still frontend-aggregated

Frontend currently aggregates data by calling:

- `/api/contracts/{id}`
- `/api/suppliers/{supplierId}`
- `/api/contract-review-records?contractId=...`
- `/api/contract-fulfillment-records?contractId=...`

Recommended next step:

- create a backend aggregate endpoint such as `/api/contracts/{id}/detail`

### Issue 3: AI contract parsing is still rule-based

Current `parse-contract` is only suitable for demo and integration testing.

Recommended next step:

- replace with stronger NLP extraction logic
- normalize `risk_points` structure

## 8. Recommended Next Steps

Priority order for teammates:

1. Fix `supplier_demo` real login issue
2. Add backend contract detail aggregate endpoint
3. Add frontend “trigger AI review” button using `POST /api/contracts/{id}/parse`
4. Replace local contract file storage with the final unified MinIO upload flow when the shared upload service is ready
5. Tighten supplier-role isolation from lightweight headers to proper auth context

## 9. Quick Start for Teammates

### Backend

```bash
mvn -q -DskipTests compile
```

### Frontend

```bash
npm run build
```

### AI Service

```bash
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

### Main contract endpoints

- `GET /api/contracts`
- `POST /api/contracts`
- `GET /api/contracts/{id}`
- `POST /api/contracts/{id}/parse`
- `GET /api/contract-review-records?contractId=...`
- `GET /api/contract-fulfillment-records?contractId=...`

## 10. 2026-06-14 US-2.2 AI Contract Review Implementation

### Scope

Implemented the US-2.2 AI intelligent contract review flow across backend,
AI service and frontend. This work does not implement real file upload,
MinIO storage, PDF/DOCX parsing or contract text extraction. Those parts are
owned by the file parsing/upload workstream. The review flow consumes contract
text once it is available.

### Backend Changes

- Fixed backend AI client path from `/parse-contract` to `/nlp/parse-contract`.
- Extended the backend AI request with contract context:
  - supplier name
  - contract amount
  - contract number
  - contract name
- Kept frontend-facing `POST /api/contracts/{id}/parse` input as `contractId + text`.
- On AI review success:
  - writes `contract_review_record`
  - stores structured `riskPoints` JSON
  - updates contract `reviewStatus` to `AI_REVIEWED`
- On AI service failure:
  - creates a manual review record
  - updates contract `reviewStatus` to `MANUAL_REVIEW`
  - returns the existing friendly degradation message
- When a review record is updated to `APPROVED`, the contract master
  `reviewStatus` is also updated to `APPROVED`.

### AI Service Changes

Enhanced `/nlp/parse-contract` rule-based parsing for demo and acceptance use:

- supplier consistency check: party B vs associated supplier
- amount consistency check: text amount vs system amount
- Chinese uppercase amount vs numeric amount check
- missing payment method warning
- missing seal/signature warning
- missing liability clause warning
- vague payment wording high-risk detection

The AI response continues to return:

- `risk_level`
- `review_summary`
- `risk_points`
- `party_b`
- `amount`
- `key_dates`
- `payment_method`
- `liability`

### Frontend Changes

- Added contract detail actions:
  - trigger AI review / rerun review
  - manual review confirmation
- Added a review text dialog. It accepts contract text from the user or future
  file parsing output. Empty text is rejected before calling the API.
- Contract review cards are sorted with high-risk issues first.
- Real API and mock API now expose matching functions:
  - `parseContract(contractId, text)`
  - `confirmReview(recordId, payload)`

### Known Limits

- Contract text is still manually supplied on the detail page until the file
  parsing/upload workstream exposes parsed text.
- AI parsing now uses a two-stage flow: rule-based baseline review plus optional
  OpenAI-compatible LLM second-pass judgement. If no LLM key is configured, it
  falls back to the rule result.
- Review record data is still frontend-aggregated from multiple endpoints.

### 2026-06-14 LLM Review Enhancement

The AI service now sends the rule review result and contract context to an
external LLM when configured.

Configuration is controlled by `ai-service` environment variables:

- `AI_LLM_ENABLED`
- `AI_LLM_BASE_URL`
- `AI_LLM_API_KEY`
- `AI_LLM_MODEL`
- `AI_LLM_TIMEOUT_SECONDS`
- `AI_LLM_MAX_CONTRACT_CHARS`

Default behavior remains safe for local development: `AI_LLM_ENABLED=false`,
so `/nlp/parse-contract` returns the deterministic rule result without trying
to call an external provider.

## 11. 2026-06-15 US-2.2 Closing Integration Update

### Closing Scope

Finished the story closing work for `SCM-CON-02 / US-2.2` by reconnecting the
frontend detail page with the backend and AI service, validating the real
database write-back flow, and updating logs based on actual integration
results.

### Frontend Closing Changes

Updated the real contract service and contract detail page so the frontend can
complete the full review loop:

- restored real API exports:
  - `parseContract(contractId, text)`
  - `confirmReview(recordId, payload)`
- switched the frontend contract module back to real API mode
- added detail-page actions:
  - `触发 AI 审查`
  - `重新审查`
  - `人工复核确认`
- added contract review text dialog
- blocked empty contract text before submitting review
- refreshed the detail page after review / manual confirmation
- sorted review cards with high-risk items first
- fixed the fulfillment delete call mismatch between mock and real API

Main updated frontend files:

- `frontend/src/api/config.ts`
- `frontend/src/api/contractService.ts`
- `frontend/src/api/contractReal.ts`
- `frontend/src/views/contract/ContractDetailView.vue`

### Backend Closing Fix

During real integration testing, a backend data-layer issue was found:

- newly inserted `contract` and `contract_review_record` rows could keep
  `deleted=null`
- because MyBatis-Plus logic delete filtering expects `deleted=0`, those rows
  could be created successfully and still disappear from paged list queries

Fixed by auto-filling `deleted=0` on insert in:

- `backend/src/main/java/com/scm/common/config/MybatisMetaObjectHandler.java`

This fix is important for US-2.2 because the frontend detail page aggregates
review results from list/query interfaces. Without it, AI review records could
be written but not visible to the frontend after refresh.

### Real Integration Result

Real local integration was completed on `2026-06-15` with:

- frontend build passed
- backend compile passed
- AI service health check passed
- backend health check passed
- real contract creation succeeded
- real `POST /api/contracts/{id}/parse` succeeded
- real review record write-back succeeded
- real manual confirmation update succeeded
- contract master `reviewStatus` synced to `APPROVED`

### Remaining Limits

- Contract正文 still depends on manual text input or future text extraction
  output from the upload/parsing workstream.
- The current AI result quality still depends on input text readability. When
  garbled or incomplete text is submitted, the service falls back to structural
  completeness risks rather than precise clause matching.

## 12. 2026-06-15 Real API Contract ID Precision Fix

### Scope

During real API integration testing, contract detail actions failed for large
snowflake IDs because the frontend request layer converted `contractId` to a
JavaScript number before sending it to the backend. That caused precision loss
and the backend responded with `关联合同不存在`.

### Fix

Updated `frontend/src/api/contractReal.ts` so these flows now keep
`contractId` as a string:

- `parseContract(contractId, text)`
- `confirmReview(recordId, payload)`
- `createContractFulfillment(payload)`
- `updateContractFulfillment(id, payload)`

### Impact

- contract review submit now keeps the original contract ID
- manual review confirmation now keeps the original contract ID
- fulfillment create/update now keeps the original contract ID
- real API mode no longer depends on unsafe numeric conversion for snowflake IDs

### Verification

- frontend build passed again
- real contract detail actions no longer fail because of ID precision loss
- the existing `reviewerId` numeric conversion was kept unchanged where needed
