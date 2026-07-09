import { USE_REAL_API } from './config'
import * as real from './auditReal'
import type { AuditLogQueryParams, AuditLogPage } from './auditReal'

export type { AuditLogRecord, AuditLogPage, AuditLogQueryParams } from './auditReal'

/**
 * 查询审计日志（USE_REAL_API 开关控制真实/Mock 数据源）。
 *
 * @param params 分页 & 筛选条件
 * @returns 分页结果
 */
export function getAuditLogs(params: AuditLogQueryParams): Promise<AuditLogPage> {
  if (USE_REAL_API) {
    return real.getOperationLogs(params)
  }
  return mockGetAuditLogs(params)
}

// ====== Mock（USE_REAL_API=false 时使用） ======

async function mockGetAuditLogs(
  params: AuditLogQueryParams
): Promise<AuditLogPage> {
  // 模拟网络延迟
  await new Promise((r) => setTimeout(r, 300))
  return {
    records: [],
    total: 0,
    size: params.size,
    current: params.current
  }
}
