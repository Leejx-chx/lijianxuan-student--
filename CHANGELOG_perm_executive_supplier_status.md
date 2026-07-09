# Changelog: Enterprise-Manager role + supplier account-status permission
# 变更说明：企业管理者角色 + 供应商账号状态权限

> 2026-06-15 · Group 11 · Aligns code with revised SRS §4 (roles) and §8 (permission matrix).
> 使代码与已修订《需求规格说明书》第 4 章角色、第 8 章权限矩阵一致。

## Why / 背景
- EN: Any logged-in account could freeze/unfreeze suppliers, but the matrix allows this **only for the system admin**. Also the **Enterprise Manager (EXECUTIVE)** role — a read-only decision role defined in SRS §4.2.4 — did not exist in code.
- 中: 任意账号都能冻结/解冻供应商，但权限矩阵规定**仅系统管理员可操作**；且规格 §4.2.4 定义的**企业管理者（决策、只读角色）**在代码中缺失。
- Role split / 角色区分: `ADMIN` = IT administration (users, account status, config). `EXECUTIVE` = business decision (view dashboards, risk overview, analysis only). 系统管理员管 IT，企业管理者管经营决策、只看不做。

## What changed / 改动

### Backend / 后端
- `SupplierController`: new `PUT /api/suppliers/{id}/status`; resolves current user and **rejects non-ADMIN with code 2003**. 新增状态专用接口并做仅管理员校验。
- `SupplierStatusUpdateRequest` (new DTO): carries only `supplierStatus`. 仅承载状态字段。
- `SupplierService(+Impl).updateSupplierStatus(id, status)`: status-only update, validates `ACTIVE`/`FROZEN`. 状态专用更新，避免走通用全字段更新。

### Frontend / 前端
- `mock/accounts.ts`: `Role` type adds `'EXECUTIVE'` (single source of truth, also used by real login). 角色类型新增 EXECUTIVE。
- `api/supplierReal.ts`: `toggleSupplierStatus` now calls `/suppliers/{id}/status`. 改调专用接口。
- `views/supplier/SupplierListView.vue`: account-status switch shown only to ADMIN; others see a read-only tag. 仅管理员显示开关，其余只读标签。
- `views/executive/ExecutiveDashboardView.vue` (new): read-only decision dashboard (supplier/contract KPIs + risk/review distribution), aggregated client-side from existing APIs. 新增企业管理者决策看板（只读，前端聚合，不新增后端统计接口）。
- `router/index.ts`: `/executive` route + guard sends EXECUTIVE to the dashboard. 新增路由与守卫跳转。
- `views/login/LoginView.vue`: EXECUTIVE redirects to `/executive` after login. 登录后跳转看板。
- `layouts/MainLayout.vue`: EXECUTIVE menu shows "决策看板" instead of "仪表盘"; role labels updated. **Edited with team-lead approval** (this file is normally untouched). 经负责人授权破例修改菜单显隐与角色文案。

### Database / 数据库
- New real account for real login (BCrypt password `123456`). 新增真实登录账号：
  - `username=executive`, `user_type=EXECUTIVE`, `account_status=ACTIVE`.

## Verified / 验证（real backend, USE_REAL_API=true）
- EXECUTIVE login OK → lands on decision dashboard; menu has no 用户管理/仪表盘.
- Status change: EXECUTIVE & no-role → 2003 rejected; ADMIN → success.
- Supplier list: 0 switches for EXECUTIVE (read-only tags), switches present for ADMIN.
- Dashboard loads real data, no console errors.

## Not in this change / 本次未处理
- `供应链管理人员` (supply-chain manager) role still not created in code. 该角色尚未建立。
- Purchaser can still see the Contract menu (SRS says it should be hidden). 采购员仍能看到合同中心。
- Natural-language global search (iteration 3 / story 70883513) deferred. AI 全局搜索属迭代三，暂缓。
