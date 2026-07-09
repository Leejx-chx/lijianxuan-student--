import request from './request'
import type { ContractQuery, ContractRecord } from '@/mock/contracts'
import type {
  ContractCreatePayload,
  ContractFileUploadResult,
  ContractFulfillmentNode,
  ContractFulfillmentPayload,
  ContractReviewRecord
} from '@/mock/contracts'

interface BackendPage<T> {
  records: T[]
  total: string | number
  size: string | number
  current: string | number
}

interface BackendContract {
  id: string
  contractNo: string
  contractName: string
  contractType: string
  supplierId: string
  contractAmount: number
  signingDate: string
  effectiveDate: string
  expiryDate: string
  contractStatus: string
  reviewStatus: string
  fileUrl: string
}

interface BackendSupplier {
  id: string
  supplierCode: string
  supplierName: string
  contactPerson?: string
  contactPhone?: string
}

interface BackendReviewRecord {
  id: string
  contractId: string
  reviewType: string
  reviewStatus: string
  riskLevel: string
  reviewSummary?: string
  riskPoints?: string
  reviewerId?: string
  reviewedTime?: string
}

interface BackendFulfillmentRecord {
  id: string
  contractId: string
  fulfillmentStatus?: string
  plannedDate?: string
  actualDate?: string
  fulfillmentRemark?: string
}

interface BackendFulfillmentMutation {
  id: string | number
  contractId: string | number
  fulfillmentStatus?: string
  plannedDate?: string
  actualDate?: string
  fulfillmentRemark?: string
}

interface BackendSystemConfigState {
  aiManualModeEnabled: boolean
}

function mapRiskLevel(reviewStatus: string): ContractRecord['riskLevel'] {
  if (reviewStatus === 'MANUAL_REVIEW') return 'HIGH'
  if (reviewStatus === 'AI_REVIEWED') return 'MEDIUM'
  return 'LOW'
}

function resolveRiskLevel(row: BackendContract, review?: BackendReviewRecord): ContractRecord['riskLevel'] {
  if (row.reviewStatus === 'MANUAL_REVIEW' && !review?.riskLevel) {
    return 'LOW'
  }
  return mapRiskLevel(row.reviewStatus)
}

function resolveOverallLevel(review?: BackendReviewRecord, fallback?: ContractRecord['riskLevel']): ContractRecord['reviewSummary']['overallLevel'] {
  if (review?.reviewStatus === 'MANUAL_REVIEW' && !review.riskLevel) {
    return 'INFO' as unknown as ContractRecord['reviewSummary']['overallLevel']
  }
  return (review?.riskLevel as ContractRecord['reviewSummary']['overallLevel']) ?? fallback ?? 'LOW'
}

function pendingConclusion(reviewStatus: string) {
  if (reviewStatus === 'PENDING' || reviewStatus === 'DRAFT') {
    return '合同已录入，但尚未完成 AI 审查，请先触发审查后再查看风险结论。'
  }
  return 'AI 审查报告待生成。'
}

function safeParseRiskItems(raw?: string): ContractRecord['reviewSummary']['items'] {
  if (!raw) return []
  try {
    const parsed = JSON.parse(raw)
    if (!Array.isArray(parsed)) return []
    return parsed.map((item, index) => ({
      id: String(item.id ?? `risk-${index}`),
      level: (item.level ?? item.riskLevel ?? 'INFO') as ContractRecord['reviewSummary']['items'][number]['level'],
      type: item.type ?? '风险项',
      title: item.title ?? item.name ?? '待补充风险点',
      description: item.description ?? item.desc ?? String(item),
      suggestion: item.suggestion ?? item.advice ?? '建议人工复核确认。'
    }))
  } catch {
    return [
      {
        id: 'risk-raw',
        level: 'INFO',
        type: '结构化结果',
        title: '后端返回原始风险内容',
        description: raw,
        suggestion: '建议后续将 riskPoints 规范为 JSON 数组。'
      }
    ]
  }
}

function buildFallbackPreview(fileUrl?: string): string {
  return fileUrl ? `合同文件已上传：${fileUrl}` : '暂无合同全文预览'
}

function buildDefaultReviewSummary(row: BackendContract, riskLevel: ContractRecord['riskLevel']): ContractRecord['reviewSummary'] {
  const pending = row.reviewStatus === 'PENDING' || row.reviewStatus === 'DRAFT'
  return {
    id: `review-${row.id}`,
    overallLevel: riskLevel,
    reviewedAt: '',
    reviewer: pending ? '待审查' : '待补充',
    conclusion: pendingConclusion(row.reviewStatus),
    items: pending
      ? [
          {
            id: `pending-${row.id}`,
            level: 'INFO',
            type: '审查状态',
            title: '待审查',
            description: '当前合同尚未完成 AI 审查，风险结果不能等同于低风险。',
            suggestion: '请先触发 AI 审查或安排人工复核。'
          }
        ]
      : []
  }
}

function toContractRecord(
  row: BackendContract,
  supplier?: BackendSupplier,
  review?: BackendReviewRecord,
  fulfillmentRecords: ContractFulfillmentNode[] = []
): ContractRecord {
  const riskLevel = resolveRiskLevel(row, review)
  const defaultReviewSummary = buildDefaultReviewSummary(row, riskLevel)
  return {
    id: String(row.id),
    contractNo: row.contractNo,
    contractName: row.contractName,
    contractType: row.contractType,
    supplierId: String(row.supplierId),
    supplierName: supplier?.supplierName ?? `供应商${row.supplierId}`,
    contractAmount: Number(row.contractAmount ?? 0),
    signingDate: row.signingDate,
    effectiveDate: row.effectiveDate,
    expiryDate: row.expiryDate,
    contractStatus: row.contractStatus as ContractRecord['contractStatus'],
    reviewStatus: row.reviewStatus as ContractRecord['reviewStatus'],
    riskLevel,
    fileUrl: row.fileUrl ?? '',
    fullTextPreview: buildFallbackPreview(row.fileUrl),
    supplier: {
      id: String(row.supplierId),
      supplierName: supplier?.supplierName ?? `供应商${row.supplierId}`,
      supplierCode: supplier?.supplierCode ?? `SUP-${row.supplierId}`,
      contactPerson: supplier?.contactPerson ?? '待补充',
      contactPhone: supplier?.contactPhone ?? '待补充'
    },
    reviewSummary: review
      ? {
          id: String(review.id),
          overallLevel: resolveOverallLevel(review, riskLevel),
          reviewedAt: review.reviewedTime ?? '',
          reviewer: review.reviewType ?? '待补充',
          conclusion: review.reviewSummary ?? defaultReviewSummary.conclusion,
          items: safeParseRiskItems(review.riskPoints)
        }
      : defaultReviewSummary,
    fulfillmentRecords
  }
}

export async function fetchContracts(query: ContractQuery = {}): Promise<{ list: ContractRecord[]; total: number }> {
  const data = await request.get<unknown, BackendPage<BackendContract>>('/contracts', {
    params: {
      current: query.page ?? 1,
      size: query.pageSize ?? 10,
      keyword: query.keyword || undefined,
      supplierId: query.supplierId || undefined,
      supplierName: query.supplierName || undefined,
      minAmount: query.minAmount ?? undefined,
      maxAmount: query.maxAmount ?? undefined,
      contractStatus: query.contractStatus || undefined,
      reviewStatus: query.reviewStatus || undefined,
      riskLevel: query.riskLevel || undefined
    }
  })

  return {
    list: data.records.map((row) => toContractRecord(row)),
    total: Number(data.total ?? data.records.length)
  }
}

export async function fetchContractById(id: string): Promise<ContractRecord | undefined> {
  const row = await request.get<unknown, BackendContract>(`/contracts/${id}`)
  const [supplier, reviews, fulfillments, contractText] = await Promise.all([
    request.get<unknown, BackendSupplier>(`/suppliers/${row.supplierId}`).catch(() => null),
    request.get<unknown, BackendPage<BackendReviewRecord>>('/contract-review-records', {
      params: { current: 1, size: 20, contractId: row.id }
    }).catch(() => ({ records: [] })),
    request.get<unknown, BackendPage<BackendFulfillmentRecord>>('/contract-fulfillment-records', {
      params: { current: 1, size: 20, contractId: row.id }
    }).catch(() => ({ records: [] })),
    request.get<unknown, string>(`/contracts/${id}/text`).catch(() => '')
  ])

  const fulfillmentRecords: ContractFulfillmentNode[] = (fulfillments.records ?? []).map((item) => ({
    id: String(item.id),
    fulfillmentStatus: item.fulfillmentStatus ?? 'UNKNOWN',
    plannedDate: item.plannedDate ?? '',
    actualDate: item.actualDate ?? '',
    fulfillmentRemark: item.fulfillmentRemark ?? ''
  }))

  const review = (reviews.records ?? [])[0]
  const contractRecord = toContractRecord(row, supplier ?? undefined, review, fulfillmentRecords)
  contractRecord.fullTextPreview = contractText || buildFallbackPreview(row.fileUrl)
  return contractRecord
}

export async function fetchContractSuppliers(): Promise<Array<{ label: string; value: string }>> {
  const page = await request.get<unknown, BackendPage<BackendSupplier>>('/suppliers', {
    params: { current: 1, size: 200 }
  })
  return (page.records ?? []).map((item) => ({ label: item.supplierName, value: String(item.id) }))
}

export function uploadContractFile(file: File): Promise<ContractFileUploadResult> {
  const form = new FormData()
  form.append('file', file)
  return request.post<unknown, ContractFileUploadResult>('/contracts/upload', form)
}

export async function createContract(payload: ContractCreatePayload): Promise<ContractRecord> {
  const row = await request.post<unknown, BackendContract>('/contracts', {
    contractNo: payload.contractNo,
    contractName: payload.contractName,
    contractType: payload.contractType,
    supplierId: payload.supplierId,
    contractAmount: payload.contractAmount,
    signingDate: payload.signingDate || undefined,
    effectiveDate: payload.effectiveDate || undefined,
    expiryDate: payload.expiryDate || undefined,
    fileUrl: payload.fileUrl || undefined
  })

  let supplier: BackendSupplier | undefined
  try {
    supplier = await request.get<unknown, BackendSupplier>(`/suppliers/${row.supplierId}`)
  } catch {
    supplier = undefined
  }
  return toContractRecord(row, supplier)
}

function toReviewRecord(row: BackendReviewRecord): ContractReviewRecord {
  return {
    id: String(row.id),
    contractId: String(row.contractId),
    reviewType: row.reviewType,
    reviewStatus: row.reviewStatus as ContractReviewRecord['reviewStatus'],
    riskLevel: (row.riskLevel ?? 'LOW') as ContractReviewRecord['riskLevel'],
    reviewSummary: row.reviewSummary ?? '',
    riskPoints: row.riskPoints ?? '[]',
    reviewerId: row.reviewerId ? String(row.reviewerId) : undefined,
    reviewedTime: row.reviewedTime ?? ''
  }
}

/**
 * 触发 AI 审查（后端异步）：立即返回占位（reviewStatus=REVIEWING），
 * 真正的审查结果由 getContractReviewResult 轮询获取。
 */
export async function parseContract(contractId: string, text: string): Promise<ContractReviewRecord> {
  const row = await request.post<unknown, BackendReviewRecord>(`/contracts/${contractId}/parse`, {
    contractId,
    text: text || undefined
  })
  return toReviewRecord(row)
}

/** 轮询单个合同的审查结果（REVIEWING=审查中、REVIEW_FAILED=失败、其余为完成的最新记录） */
export async function getContractReviewResult(contractId: string): Promise<ContractReviewRecord> {
  const row = await request.get<unknown, BackendReviewRecord>(`/contracts/${contractId}/review-result`)
  return toReviewRecord(row)
}

export async function confirmReview(
  recordId: string,
  payload: Partial<ContractReviewRecord> & { contractId: string }
): Promise<ContractReviewRecord> {
  const row = await request.put<unknown, BackendReviewRecord>(`/contract-review-records/${recordId}`, {
    contractId: payload.contractId,
    reviewType: payload.reviewType ?? 'MANUAL',
    reviewStatus: payload.reviewStatus ?? 'APPROVED',
    riskLevel: payload.riskLevel || undefined,
    reviewSummary: payload.reviewSummary,
    riskPoints: payload.riskPoints,
    reviewerId: payload.reviewerId ? Number(payload.reviewerId) : undefined,
    reviewedTime: payload.reviewedTime || new Date().toISOString().slice(0, 19)
  })
  return {
    id: String(row.id),
    contractId: String(row.contractId),
    reviewType: row.reviewType,
    reviewStatus: row.reviewStatus as ContractReviewRecord['reviewStatus'],
    riskLevel: (row.riskLevel ?? 'LOW') as ContractReviewRecord['riskLevel'],
    reviewSummary: row.reviewSummary ?? '',
    riskPoints: row.riskPoints ?? '[]',
    reviewerId: row.reviewerId ? String(row.reviewerId) : undefined,
    reviewedTime: row.reviewedTime ?? ''
  }
}

function toFulfillmentNode(row: BackendFulfillmentMutation): ContractFulfillmentNode {
  return {
    id: String(row.id),
    fulfillmentStatus: row.fulfillmentStatus ?? 'UNKNOWN',
    plannedDate: row.plannedDate ?? '',
    actualDate: row.actualDate ?? '',
    fulfillmentRemark: row.fulfillmentRemark ?? ''
  }
}

export async function createContractFulfillment(payload: ContractFulfillmentPayload): Promise<ContractFulfillmentNode> {
  const row = await request.post<unknown, BackendFulfillmentMutation>('/contract-fulfillment-records', {
    contractId: payload.contractId,
    fulfillmentStatus: payload.fulfillmentStatus,
    plannedDate: payload.plannedDate || undefined,
    actualDate: payload.actualDate || undefined,
    fulfillmentRemark: payload.fulfillmentRemark || undefined
  })
  return toFulfillmentNode(row)
}

export async function updateContractFulfillment(id: string, payload: ContractFulfillmentPayload): Promise<ContractFulfillmentNode> {
  const row = await request.put<unknown, BackendFulfillmentMutation>(`/contract-fulfillment-records/${id}`, {
    contractId: payload.contractId,
    fulfillmentStatus: payload.fulfillmentStatus,
    plannedDate: payload.plannedDate || undefined,
    actualDate: payload.actualDate || undefined,
    fulfillmentRemark: payload.fulfillmentRemark || undefined
  })
  return toFulfillmentNode(row)
}

export async function deleteContractFulfillment(id: string): Promise<void> {
  await request.delete(`/contract-fulfillment-records/${id}`)
}

export async function fetchSystemConfigState(): Promise<BackendSystemConfigState> {
  return request.get<unknown, BackendSystemConfigState>('/system/config')
}
