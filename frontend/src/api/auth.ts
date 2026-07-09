/**
 * 认证接口（真实后端）。对接 `POST /api/auth/login`。
 */
import request from './request'
import type { Role } from '@/mock/accounts'

/** 后端登录返回（经 request 拦截器解包 Result.data 后的结构） */
export interface LoginResult {
  token: string
  username: string
  displayName: string
  role: Role
  supplierId: string | null
}

/**
 * 真实登录：账号密码不对 / 账号被冻结时，后端返回非 0 code，
 * request 拦截器会 reject 出带后端 message 的 Error（如「用户名或密码错误」）。
 */
export function loginApi(username: string, password: string): Promise<LoginResult> {
  return request.post<unknown, LoginResult>('/auth/login', { username, password })
}
