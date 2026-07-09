import request from './request'

/**
 * 后端返回的审计日志记录（与 OperationLog 实体对应）。
 * 注意：后端雪花 ID 序列化为 string，前端一律用 string。
 */
export interface AuditLogRecord {
  id: string
  operatorId: string | null
  operatorRole: string | null
  operationType: string
  bizType: string | null
  bizId: string | null
  beforeValue: string | null
  afterValue: string | null
  operationResult: string
  failReason: string | null
  operationTime: string
  traceId: string | null
}

/** 后端统一分页结构 */
export interface AuditLogPage {
  records: AuditLogRecord[]
  total: string | number
  size: string | number
  current: string | number
}

/** 审计日志查询参数 */
export interface AuditLogQueryParams {
  current: number
  size: number
  operatorId?: string
  operationType?: string
  bizType?: string
  startTime?: string
  endTime?: string
  operationResult?: string
}

/**
 * 调用后端 GET /api/operation-logs 分页查询审计日志。
 */
export async function getOperationLogs(
  params: AuditLogQueryParams
): Promise<AuditLogPage> {
  return request.get<unknown, AuditLogPage>('/operation-logs', { params })
}
