/**
 * 本地演示用的测试账号（前端假登录）。
 *
 * ⚠️ 仅用于迭代1本地演示与联调，不进数据库、不代表真实安全机制。
 *    接入真实后端登录接口后，这个文件会被删除，登录改为调用 /auth/login。
 *
 * 角色取值与后端 sys_user.user_type 约定保持一致：
 *   PURCHASER（采购员）/ ADMIN（系统管理员）/ EXECUTIVE（企业管理者）/ SUPPLIER（供应商）。
 *
 * 注：本文件的 `Role` 类型是前端角色的「单一来源」，真实登录（USE_REAL_API=true）也复用它，
 *     故新增角色须在此登记；下方 MOCK_ACCOUNTS 仅离线/演示假登录用，真实登录不走。
 */

/** 角色类型：采购员、系统管理员、企业管理者、供应商 */
export type Role = 'PURCHASER' | 'ADMIN' | 'EXECUTIVE' | 'SUPPLIER'

/** 一个测试账号的结构 */
export interface MockAccount {
  username: string
  password: string
  role: Role
  /** 显示用的中文名 */
  displayName: string
}

/** 测试账号，结构一目了然（仅离线/演示假登录用；真实登录以数据库 sys_user 为准） */
export const MOCK_ACCOUNTS: MockAccount[] = [
  { username: 'purchaser', password: '123456', role: 'PURCHASER', displayName: '采购员小张' },
  { username: 'admin', password: '123456', role: 'ADMIN', displayName: '管理员' },
  { username: 'executive', password: '123456', role: 'EXECUTIVE', displayName: '企业管理者' },
  { username: 'supplier', password: '123456', role: 'SUPPLIER', displayName: '供应商账号' }
]
