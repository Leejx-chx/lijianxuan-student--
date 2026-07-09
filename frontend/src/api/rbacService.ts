import request from './request'

export interface RbacUserItem {
  id: string
  username: string
  realName: string
  userType: string
  accountStatus: string
  supplierId: string | null
  roleIds: string[]
  roleCodes: string[]
}

export interface RbacRoleItem {
  id: string
  roleCode: string
  roleName: string
  roleStatus: string
  remark: string | null
  permissionIds: string[]
  permissionCodes: string[]
}

export interface RbacPermissionItem {
  id: string
  parentId: string | null
  permissionCode: string
  permissionName: string
  permissionType: string
  resourceScope: string | null
  actionScope: string | null
  path: string | null
}

export interface RbacOverviewResponse {
  users: RbacUserItem[]
  roles: RbacRoleItem[]
  permissions: RbacPermissionItem[]
}

export interface RbacAuditLogItem {
  id: string
  operatorId: string | null
  operatorRole: string | null
  operationType: string
  bizType: string | null
  bizId: string | null
  beforeValue: string | null
  afterValue: string | null
  operationResult: string | null
  failReason: string | null
  operationTime: string | null
  traceId: string | null
}

export interface RbacCurrentUserProfileResponse {
  userId: string | null
  username: string
  role: string
  roleCodes: string[]
  supplierId: string | null
  permissions: string[]
  dataScopes: string[]
}

export function fetchCurrentPermissions(): Promise<string[]> {
  return request.get<unknown, string[]>('/system/rbac/current-permissions')
}

export function fetchRbacOverview(): Promise<RbacOverviewResponse> {
  return request.get<unknown, RbacOverviewResponse>('/system/rbac/overview')
}

export function fetchRbacAuditLogs(): Promise<RbacAuditLogItem[]> {
  return request.get<unknown, RbacAuditLogItem[]>('/system/rbac/audit-logs')
}

export function deleteLatestRbacAuditLog(): Promise<boolean> {
  return request.delete<unknown, boolean>('/system/rbac/audit-logs/latest')
}

export function fetchRbacCurrentProfile(): Promise<RbacCurrentUserProfileResponse> {
  return request.get<unknown, RbacCurrentUserProfileResponse>('/system/rbac/current-profile')
}

export function updateRolePermissions(roleId: string, permissionIds: string[]): Promise<boolean> {
  return request.put<unknown, boolean>(`/system/rbac/roles/${roleId}/permissions`, { permissionIds })
}

export function updateUserRoles(userId: string, roleIds: string[]): Promise<boolean> {
  return request.put<unknown, boolean>(`/system/rbac/users/${userId}/roles`, { roleIds })
}

export function resetUserPassword(userId: string): Promise<boolean> {
  return request.put<unknown, boolean>(`/system/users/${userId}/reset-password`)
}

/** 管理员新建账号入参（对应后端 SysUserCreateRequest） */
export interface SysUserCreatePayload {
  username: string
  password: string
  realName: string
  phone?: string
  email?: string
  /** ADMIN / PURCHASER / EXECUTIVE / SUPPLIER */
  userType: string
  /** 默认 ACTIVE，可建为 FROZEN（冻结） */
  accountStatus?: string
  /** userType=SUPPLIER 时必填，关联供应商档案 */
  supplierId?: string
}

/** 新建账号返回的用户（后端返回 SysUser 实体，id 为雪花号字符串） */
export interface SysUserCreated {
  id: string
  username: string
  userType: string
  accountStatus: string
  supplierId: string | null
}

/**
 * 管理员新建账号。后端会做用户名唯一校验、密码 BCrypt 加密、
 * 供应商类型强制关联校验；返回新建用户（含 id）。
 */
export function createUser(payload: SysUserCreatePayload): Promise<SysUserCreated> {
  return request.post<unknown, SysUserCreated>('/system/users', payload)
}

/** 新建角色入参（对应后端 SysRoleCreateRequest） */
export interface SysRoleCreatePayload {
  /** 角色编码，大写，如 MANAGER；建账号时按账户类型同名自动绑定 */
  roleCode: string
  roleName: string
  remark?: string
  /** 默认 ACTIVE */
  roleStatus?: string
}

/** 新建角色返回（后端返回 SysRole，id 为雪花号字符串） */
export interface SysRoleCreated {
  id: string
  roleCode: string
  roleName: string
  roleStatus: string
  remark: string | null
}

/**
 * 管理员新建角色（如供应链管理人员 MANAGER）。建好后可在「角色权限配置」里给它勾权限，
 * 再用「新建账号」建同名类型账号即可自动绑定该角色。
 */
export function createRole(payload: SysRoleCreatePayload): Promise<SysRoleCreated> {
  return request.post<unknown, SysRoleCreated>('/system/roles', payload)
}
