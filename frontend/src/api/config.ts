/**
 * 全局数据源开关。
 *
 * - `true`  → 走真实后端（需后端已在 8080 启动；登录、供应商均连真实接口）
 * - `false` → 走前端假数据 / 假登录（演示、离线开发用，永远可跑）
 *
 * 登录（`stores/user.ts`）与供应商（`api/supplierService.ts`）共用这一个开关。
 */
export const USE_REAL_API = true
