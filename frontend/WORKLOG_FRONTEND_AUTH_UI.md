# Frontend Worklog — Auth Module & UI Design System

> Module: `frontend` (Vue 3 + TypeScript + Vite + Pinia + Element Plus)
> User story: US-5.1 Role assignment & login (SCM-AUTH-01)
> (English version for AI/tooling. Human-facing Chinese version: `开发日志_前端登录与UI.md`.)
> Kept in-repo so teammates and AI can read the context when scanning the project.

## 1. Goal

- Complete the "role assignment & login" frontend module; this iteration uses **frontend mock login** (real backend interface reserved).
- Based on the Google Stitch mockups, establish a **shared team-wide frontend UI design spec** so all module pages stay visually consistent.

## 2. Completed Work

### 2.1 Auth module
- `src/mock/accounts.ts`: 3 test accounts (purchaser / admin / supplier, all password 123456), with `Role` type.
- `src/stores/user.ts` (Pinia): `login()` matches test accounts, writes a mock token, persists to localStorage; `logout()`; reserved `setSession()` plus real-backend TODO and an MFA extension hook.
- `src/views/login/LoginView.vue`: login form + validation, role-based redirect; restyled to match the Stitch mockup (dark background, gradient brand button, SSO placeholders).
- `src/router/index.ts`: route table + global navigation guard (not logged in → /login; supplier → /portal, others → /dashboard, role correction).
- `src/layouts/MainLayout.vue`: admin shell (top bar + router-view) for later inner pages.
- `src/views/portal/SupplierPortalView.vue`: supplier portal (first-person, 3 cards); `DashboardView.vue` placeholder.

### 2.2 UI design system
- From the 9 Stitch mockups + Stitch's exported `design.md`, produced the UI design spec (same-named md in this directory; colors/fonts/spacing/radius/components → Element Plus mapping).
- Spec V1.1 aligned with Stitch tokens: primary blue unified to `#2563EB`, risk tri-color `#EF4444/#F59E0B/#10B981`, background `#F8FAFC`, card radius 16px, sidebar 240px, fonts Hanken Grotesk/Inter/JetBrains Mono (+ Chinese fallback).

### 2.3 Engineering changes
- `vite.config.ts`: port changed from hardcoded `5173` to `Number(process.env.PORT) || 5173` (defaults to 5173, does not affect `npm run dev`; lets preview/deploy override).

### 2.4 Supplier module frontend pages (iteration 1, US-1.1 / 1.2 / 1.3)

> ⚠️ **Recovery note**: These 3 pages and their mock/routes were once wiped by an IDE-rollback incident (see the last changelog entry in section 7).
> Because this code **was never committed to git**, it could not be recovered from history/branches. It was **rebuilt from the section-2.4 blueprint in the external worklog + backend entities + design mockups**, and re-verified in the browser.

Replaced the 3 placeholder pages with real pages, keeping the "frontend mock data + reserved interface" approach (fields aligned to backend entities; switching to the real backend changes only one place):
- Data layer: `src/mock/suppliers.ts` (supplier mock data + async fake API, fields aligned to the `supplier` tables), `src/mock/ocr.ts` (qualification OCR mock, fields aligned to ai-service `OcrResult`).
- `src/views/supplier/SupplierListView.vue` (US-1.1): filters (name/risk/qualification/account status) + table (risk tri-color tags) + pagination + create-supplier dialog (required-field + name/credit-code uniqueness validation).
- `src/views/supplier/SupplierDetailView.vue` (US-1.3 risk profile): basic info + overall risk gauge (`el-progress` dashboard, red/orange/green by level) + qualification/performance/fulfillment factor bars + AI risk note + profile/qualification/performance/contract tabs.
- `src/views/supplier/QualificationView.vue` (US-1.2): drag-upload + mock OCR of company name/credit code/expiry + consistency check vs. profile (✓/✗) + expiry warning bar + manual review (approve/reject).
- Routes: `router/index.ts` adds `/supplier` (list), `/supplier/:id` (detail), `/supplier/:id/qualification` (qualification); only the supplier's own route lines changed, `MainLayout` untouched (per the 6.1 team rule).
- The risk profile is still "frontend display": scores/factors come from mock data; the real scoring algorithm is backend responsibility, the frontend only renders.

### 2.5 Supplier module frontend-backend integration (iteration 1 · real backend)

Upgraded the supplier module from "frontend mock" to "switchable real backend", and completed the first end-to-end integration test.

- **Data-source switch**: added `src/api/supplierReal.ts` (calls backend `/api/suppliers`) and `src/api/supplierService.ts` (the `USE_REAL_API` switch). Pages fetch from `supplierService`: `true` → real backend, `false` → frontend mock fallback. Demo and offline dev both keep working; switching is a one-line change.
- **Page changes**: list/detail/qualification pages now get supplier data from `supplierService` (the qualification OCR still uses the frontend mock; ai-service not yet integrated). `vue-tsc` passes.
- **Snowflake ID precision**: the backend's MyBatis-Plus generates 19-digit Long primary keys (snowflake) that exceed JS's safe-integer range (2^53-1); the frontend `JSON.parse` would lose precision, breaking get-by-id/delete/update. Added `common/config/JacksonConfig` on the backend to serialize all Longs as strings; the frontend `Supplier.id` is now `string`.
- **Integration scope**: list / create / delete / freeze-unfreeze (CRUD) go through the real backend. The supplier detail's qualification/performance/contract details and risk-scoring basis have no backend endpoints yet, so the frontend shows empty lists/placeholders pending a later iteration.
- **Backend uniqueness**: create is validated by `creditCode` uniqueness on the backend (throws on duplicate); the frontend catches and shows it (name-uniqueness was mock-only; the real backend keys on credit code).

### 2.6 Real login integration (US-5.1 backend)

Upgraded login from "frontend mock login" to "switchable real backend login":

- Backend: added `auth/controller/AuthController` + `LoginRequest/LoginResponse`: `POST /api/auth/login` looks up `sys_user` by username, verifies the password with `BCryptPasswordEncoder.matches`, checks account status, issues a simple token (`scm-<uuid>`) and returns role/displayName/supplierId. Wrong credentials → `LOGIN_FAILED(2002)`, frozen → `ACCOUNT_FROZEN(2004)`.
- Frontend: added `api/config.ts` (shared `USE_REAL_API` switch for login + supplier), `api/auth.ts` (`loginApi`); `stores/user.ts` `login()` is now async and branches on the switch; `LoginView` uses `await`.
- Accounts seeded via `POST /api/system/users` (auto BCrypt): `purchaser/admin/supplier`, all password `123456`, the supplier account linked to a real supplier id.
- Browser-verified: wrong password → backend 2002, frontend shows "用户名或密码错误" and stays on login; correct password → backend issues a `scm-` token and redirects by role (`localStorage.token` confirms a real token, not `mock-token-`).
- Note: the token is currently a simple opaque token; `SecurityConfig` is still permitAll, so the backend does not yet enforce the token or RBAC (later iteration, FR-AUTH-002). Passwords are BCrypt-hashed at rest (§14's "passwords not encrypted" no longer holds).

### 2.7 Qualification upload + AI OCR integration (US-1.2, frontend + backend + AI service)

Upgraded qualification recognition from "frontend mock OCR" to a real "frontend → backend → ai-service" chain.

- **AI service**: `ai-service` (FastAPI) started on port 8000 via a Python venv, in **mock OCR mode** (`ocr_mode=mock`, no PaddleOCR install needed; switching to real PaddleOCR is an ai-service config change, no front/back code change).
- **Backend (new)**: `ai/client/OcrClient` + `ai/dto/AiOcrResponse` (forward the file as multipart to ai-service `POST /ocr/recognize` via `RestClient`); `SupplierQualificationMapper` / `SupplierRiskWarningMapper`; `QualificationService(+Impl)` (store file → OCR → consistency check → persist as PENDING → write `supplier_risk_warning` if expiring/expired; degrade to manual review if AI unavailable, RR-001/010); `QualificationController` (`/recognize`, list, `/audit`). `application.yml` raises the multipart limit to 10MB; files are stored on local disk `uploads/qualifications/` (real MinIO later).
- **Frontend (new/changed)**: `api/qualificationReal.ts` + `api/qualificationService.ts` (shared `USE_REAL_API` switch); `QualificationView` now calls the real backend for recognition and manual review (mock OCR still as fallback).
- **Bugs fixed**: (1) backend `RestClient` → ai-service returned 422 repeatedly — the JDK HttpClient defaults to HTTP/2 and attempts an h2c upgrade against HTTP/1.1-only uvicorn, breaking body parsing; **forced HTTP/1.1**; (2) manually setting `Content-Type: multipart/form-data` drops the boundary — removed it and let the form converter generate it.
- **Scope/status**: upload → OCR → consistency check (✓/✗) → persist (PENDING) → manual review (approve→VALID/reject) verified end to end; the expiry-warning insert is in place (writes `supplier_risk_warning` for expiring/expired; mock OCR returns a fixed far-future date so it doesn't trigger in the demo, but real OCR / near-expiry docs will). Wiring the detail page's qualification tab to the real list is the next small step.

### 2.8 Risk-scoring algorithm + detail-page qualification list on real data (US-1.3 wrap-up, 2026-06-14)

The final two pieces of iteration 1; all four supplier-related stories (login / profile / qualification / risk profile) are now landed.

- **Detail-page qualification list on real data (small step)**: frontend `api/qualificationReal.ts` adds `listQualifications(supplierId)` (calls the already-built `GET /api/suppliers/{id}/qualifications`, maps backend entity → frontend `Qualification`); `qualificationService.ts` adds the same wrapper (returns `[]` in mock mode). `SupplierDetailView` fetches the list after loading the supplier and fills the "Qualifications" tab, and derives the overview qualification badge from the list (worst-of: EXPIRED > EXPIRING > PENDING > VALID).
- **Risk-scoring algorithm (US-1.3 backend, main item)**: new `supplier/dto/RiskProfile`, `supplier/mapper/SupplierPerformanceMapper`, `supplier/service/RiskScoreService(+Impl)`; `SupplierController` adds `GET /api/suppliers/{id}/risk`.
  - **Model** (0~100, higher = safer, aligned with the frontend three-factor profile): qualification factor (start 100; EXPIRED −30 / EXPIRING −15 / PENDING −5; plus active warnings HIGH −20 / MEDIUM −10 / LOW −5; capped at 70 if no qualification records); performance factor (avg of performance records, neutral 70 if none); contract factor (neutral 70 for now, contract module is iteration 2). Overall = qualification×0.5 + performance×0.3 + contract×0.2; level ≥80 LOW / 60~79 MEDIUM / <60 HIGH. Auto-generates a Chinese `riskBasis` explanation.
  - **Real-time evaluation**: after qualification recognize (`recognizeAndSave`) and manual audit (`audit`), `riskScoreService.evaluate()` runs and **writes the score/level back to the supplier record**, so list and detail stay in sync — the core value of US-1.3 ("upload a qualification → risk re-computed").
  - Frontend `api/supplierReal.ts` adds `fetchRiskProfile(id)` + `RiskProfile` type; `supplierService.ts` adds the wrapper (returns null in mock); `SupplierDetailView` overlays the real profile onto the gauge score, three-factor bars and AI risk note.
- **Three factors mean**: qualification factor = qualification compliance & validity (expired / pending / has warnings); performance factor = average of historical performance reviews; contract factor = contract-fulfillment behavior (wired in iteration 2).
- **⚠️ Weights are an iteration-1 temporary choice**: `0.5 / 0.3 / 0.2` (qualification / performance / contract) is a **provisional weighting** — in iteration 1 only qualification data is genuinely reliable, so it carries the most weight, while performance/contract are mostly neutral placeholders. Once iteration-2 performance (US-1.4) and contract-fulfillment (US-2.x) real data are wired in, the three-factor weights will be **re-calibrated** (and the scoring rules refined); this ratio will change then.
- **Design trade-off (keep-it-simple)**: the algorithm only uses data that actually exists in iteration 1 (qualifications + warnings + performance); contract/fulfillment factor is a neutral placeholder until the iteration-2 contract module lands. A seed supplier with no qualification/performance rows re-computes to a neutral 70 on its first `/risk` call (an honest "not yet fully assessed" state), overwriting its original seeded display score — sample qualification/performance rows can be seeded later if colorful demo scores are wanted.
- **Verification**: backend compiles under JDK17; `GET /{id}/risk` tested — a supplier with 2 qualifications (1 VALID + 1 PENDING) scores qualification-factor 95, overall 83 · LOW; a supplier with no qualification rows scores all factors 70, overall 70 · MEDIUM, both with correct basis text; score write-back to the list confirmed. Frontend `vue-tsc --noEmit` passes.

## 3. Runtime Status

- Start: `npm install` then `npm run dev` (defaults to http://localhost:5173).
- `vue-tsc --noEmit` type check passes (IDEA's occasional TS7016 is an editor false positive; trust the CLI vue-tsc result).
- Dependency versions locked; removed `@antv/g6` which caused the `workspace:` install error.

## 4. Test Coverage Performed

Browser-tested (mock login):
- purchaser/123456 → login success → redirect `/dashboard`, role=PURCHASER, token written to localStorage.
- supplier account → redirect `/portal`; non-supplier accessing /portal is corrected to /dashboard.
- Wrong password → message "用户名或密码错误".
- Accessing inner page while logged out → guard redirects to /login; session persists after refresh; logout clears cache.

Supplier pages (2.4) — re-tested after rebuild on 2026-06-12 via `npm run dev`:
- `vue-tsc --noEmit` passes (exit 0).
- `/supplier`: 6 mock rows load; risk tri-color tags, qualification status, account switch, pagination (Total 6) all work; submitting the create dialog with a **duplicate name** is blocked by uniqueness validation (dialog stays open, list unchanged).
- `/supplier/1`: risk gauge (88, low/green), qualification/performance/fulfillment factor bars, AI risk note, four tabs all render.
- `/supplier/2/qualification`: uploading an image triggers mock OCR → company name/credit code **✓ match**, expiry date, confidence 91%, orange "expiring" warning bar, manual-review buttons all work.
- No business errors in console (only favicon 404, unrelated).

## 5. Design Spec Reference

See `UI_DESIGN_SPEC.md` / `前端UI设计规范说明.md` in this directory (color tokens, layout, components → Element Plus mapping, per-page notes). Read it before implementing any module page to keep the style unified.

## 6. Pending / Next

- ~~Shared shell~~ **DONE**: `MainLayout` (sidebar 240px + top bar) and `theme.css` implemented and browser-verified; placeholder routes added for unbuilt modules.
- Each module owner implements their page (supplier mgmt / contract center / dashboard / AI search / user mgmt): replace the `PlaceholderView` component on your route in `src/router/index.ts` with your real page — sidebar/top bar/theme are inherited automatically.
- For the real backend, only replace the body of `login()` in `user.ts` (TODO marked); no other files change.

### 6.1 How teammates plug in their pages (zero-conflict)

**⚠️ Team rule (important — the shared shell was overwritten because of this)**

1. **Nobody edits `MainLayout.vue`** (it is the shared shell / common foundation; editing it clobbers everyone's shell).
2. **Each module edits only its own page file + its own single line in `router/index.ts`**.

> Note: `MainLayout.vue` was once overwritten by a teammate's stale version (reverted to the old sidebar-less layout) and restored from the `backup-李建轩` branch. Follow the two rules above to prevent a recurrence.

**Key design**: every unbuilt module already has its own route + a placeholder component (`PlaceholderView`). To plug in your real page:

1. Create your page component under `src/views/` (e.g. `views/supplier/SupplierListView.vue`).
2. In `src/router/index.ts`, change the `component` of your route from `PlaceholderView` to your component.
3. Done — the shell (`MainLayout` sidebar/top bar), active menu highlight, and theme colors are all inherited automatically.

**Why it's conflict-free**:
- Teammates **never touch `MainLayout` and never build their own framework**; they only write their own "content page".
- Each person edits only **their own single line** in `router/index.ts` plus their own page file — different files/lines, so **git merges automatically, no conflicts**.
- Colors come from the `--scm-*` variables in `theme.css` or Element Plus components, so the style stays consistent.

Placeholder routes ↔ owners:

| Module | Route path | Owner |
| --- | --- | --- |
| Supplier mgmt | `/supplier` | 周江 / 吴子桐 |
| Contract center | `/contract` | 陈家玮 / 赵泽全 / 邢奕洋 |
| AI search | `/search` | 陈家玮 |
| User mgmt | `/system/user` | 邢奕洋 |
| System settings | `/system/config` | 系统管理员 |

## 7. Changelog

- Implemented mock login and route guard; browser-verified.
- Fixed supplier portal copy to first-person (per SRS 4.2.3).
- Established UI design spec V1.0 → V1.1 (aligned with Stitch design.md).
- Restyled login page to the mockup; `vite.config.ts` port now honors the PORT env var.
- Built shared admin shell: `MainLayout` (collapsible 240px sidebar + 64px top bar, role-based menu, global search/notify/user-dropdown) + `src/styles/theme.css` (Element Plus variable overrides + project tokens) + `PlaceholderView` and placeholder child routes. Browser-verified (admin sees all menus incl. user mgmt/settings; navigation + active highlight work).
- `MainLayout.vue` was overwritten by a stale version and restored from the `backup-李建轩` branch (kept master's clean package-lock, did not bring back g6); `vue-tsc` passes. Established team rule: **do not edit `MainLayout.vue`; each person edits only their own page + their own router line** (see 6.1).
- Implemented the 3 supplier frontend pages (list / detail risk profile / qualification upload, US-1.1/1.2/1.3), frontend mock data + reserved interface; `vue-tsc` passes, browser-verified page by page (list filter/create, risk gauge, OCR + consistency check + expiry warning, manual review all work). See 2.4.
- **(2026-06-12 recovery)** The 3 supplier pages + `mock/suppliers.ts` + `mock/ocr.ts` + routes were wiped by an IDE-rollback incident and could not be recovered (never committed to git); rebuilt from the external worklog's section-2.4 blueprint, the backend `Supplier/SupplierQualification/SupplierPerformance/SupplierRiskAssessment` entities and ai-service `OcrResult`; `vue-tsc` passes and re-verified in the browser (see section 4).
- **(2026-06-13 integration)** First frontend-backend integration of the supplier module: added `api/supplierReal.ts` + `api/supplierService.ts` (`USE_REAL_API` switch); added backend `JacksonConfig` to fix snowflake-ID precision loss; changed frontend `Supplier.id` to `string`. Backend built/started with JDK17 + IntelliJ's bundled Maven (8080), MySQL `scm_platform` schema created; browser-verified: supplier list loads 6 rows from the database (Chinese correct), tri-color risk, create/delete/freeze go through real endpoints. See 2.5 and the external doc "迭代1_供应商前后端联调说明".
- **(2026-06-14 iteration-1 wrap-up)** (1) Detail-page "Qualifications" tab now loads the real backend list (`listQualifications` → `GET /suppliers/{id}/qualifications`); (2) implemented the US-1.3 risk-scoring algorithm: backend adds `RiskProfile` / `SupplierPerformanceMapper` / `RiskScoreService(+Impl)` + `GET /suppliers/{id}/risk`, three-factor weighted score (qualification 0.5 / performance 0.3 / contract 0.2) written back to the supplier record, auto-recomputed after qualification upload/audit; frontend `fetchRiskProfile` overlays the detail-page profile. Backend compile + endpoint test + `vue-tsc` all pass. See 2.8 and the external doc "迭代1_供应商前后端联调说明" §7.3.
