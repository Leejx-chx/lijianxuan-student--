# 修复说明：权限模块 3 处问题（#3 / #4 / #5）
# Fix notes: permission module issues #3 / #4 / #5

> 日期 / Date：2026-06-17 ｜ 第 11 组
> 背景：迭代三权限模块（70883742）联调测试中发现的 3 处问题，现已修复并验证。
> Context: three issues found while testing the iteration-3 RBAC module (70883742); now fixed and verified.

---

## #3 无权限被错误地报成「系统繁忙」→ 已修复
## #3 Access-denied wrongly reported as "system busy" → fixed

- **问题 / Problem**：`@PreAuthorize` 鉴权拒绝抛出的 `AccessDeniedException` 落入兜底 `@ExceptionHandler(Exception.class)`，对外返回 `code=9999「系统繁忙」`，日志还记一条 `ERROR 系统异常`。前端无法区分「无权限」与「服务器出错」。
- **改动 / Change**：`backend/src/main/java/com/scm/common/exception/GlobalExceptionHandler.java` 新增专门的 `@ExceptionHandler(AccessDeniedException.class)`，返回 `code=2003「无访问权限」`（`log.warn` 而非 `error`）。
- **验证 / Verified**：采购员访问 `/api/system/rbac/overview` 现返回 `{"code":2003,"message":"无访问权限"}`；admin 正常 `code=0`；后端日志不再为此记 ERROR（计数 0）。

## #4 RBAC 种子脚本含非幂等 ALTER → 已修复
## #4 Non-idempotent ALTER in RBAC seed → fixed

- **问题 / Problem**：`02-init_rbac_seed.sql` 末尾 `ALTER TABLE supplier ADD COLUMN qualification_status ...` 无 `IF NOT EXISTS`，在已有该列的库上报 `ERROR 1060 Duplicate column` 而中断；该列已在 `01-init_core_tables.sql` 建表中。
- **改动 / Change**：删除该脚本末尾这条 `ALTER`。RBAC 角色/权限/映射 INSERT 本就用 `WHERE NOT EXISTS`，整体保持幂等。

## #5 迁移脚本编号撞车 → 已修复
## #5 Migration file numbering collision → fixed

- **问题 / Problem**：`deploy/sql/` 下两个 `02-` 前缀（`02-init_rbac_seed.sql`、`02-migration-align-columns.sql`），执行顺序不确定。
- **改动 / Change**：`02-init_rbac_seed.sql` → **`04-init_rbac_seed.sql`**（`git mv` 保留历史）；新增 `deploy/sql/README.md` 列明执行顺序 `01→02→03→04` 与各脚本用途、注意事项。

---

## 影响 / Impact
- 仅后端异常处理 + SQL 脚本整理；**不改业务逻辑**，已验证旧功能（账号状态、看板、钻取、系统配置、RBAC、审计）无回归。
- 数据库 schema 唯一权威来源仍为 `deploy/sql/`。

## 需要全体执行 / Action for everyone
- 拉取后无需额外操作即可启动；如需重跑迁移，按 `deploy/sql/README.md` 顺序 `01→02→03→04` 执行。
