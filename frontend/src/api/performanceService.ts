import request from './request'
import { USE_REAL_API } from './config'
import { fetchSupplierById as fetchMockSupplierById } from '@/mock/suppliers'
import type { Performance } from '@/mock/suppliers'

interface PageResp<T> {
  records: T[]
  total: number
}

interface BackendSupplierPerformance {
  id: string
  supplierId: string
  score?: number
  performanceLevel?: string
  evaluationDimension?: string
  evaluationRemark?: string
  deductionReason?: string
  improvementDirection?: string
  evaluator?: string
  evaluationTime?: string
}

export interface SupplierPerformanceRecord {
  id: string
  supplierId: string
  score: number
  performanceLevel: string
  evaluationDimension: string
  evaluationRemark: string
  deductionReason: string
  improvementDirection: string
  evaluator: string
  evaluationTime: string
}

function fallbackDeductionReason(record: Pick<SupplierPerformanceRecord, 'score' | 'evaluationRemark'>) {
  if (record.evaluationRemark) return record.evaluationRemark
  if (record.score < 80) return '该评分项低于80分，需供应商补充说明并制定整改计划'
  return '暂无扣分项'
}

function fallbackImprovementDirection(dimension: string) {
  if (dimension.includes('交付') || dimension.includes('履约')) {
    return '优化排产与物流计划，提前同步延期风险，确保关键节点按期完成'
  }
  if (dimension.includes('质量')) {
    return '加强出厂检验和批次追溯，对异常批次提交整改报告'
  }
  if (dimension.includes('响应') || dimension.includes('服务')) {
    return '明确专属对接人，缩短问题响应时间并建立闭环反馈机制'
  }
  if (dimension.includes('资质')) {
    return '及时更新即将到期资质，补齐缺失证照并提交复核'
  }
  return '针对该评分项提交整改计划，并在下一评价周期跟踪改进效果'
}

function normalizePerformance(record: BackendSupplierPerformance): SupplierPerformanceRecord {
  const score = Number(record.score ?? 0)
  const evaluationDimension = record.evaluationDimension ?? '综合绩效'
  const normalized: SupplierPerformanceRecord = {
    id: String(record.id),
    supplierId: String(record.supplierId ?? ''),
    score,
    performanceLevel: record.performanceLevel ?? '',
    evaluationDimension,
    evaluationRemark: record.evaluationRemark ?? '',
    deductionReason: record.deductionReason ?? '',
    improvementDirection: record.improvementDirection ?? '',
    evaluator: record.evaluator ?? '',
    evaluationTime: record.evaluationTime ?? ''
  }
  if (!normalized.deductionReason) {
    normalized.deductionReason = fallbackDeductionReason(normalized)
  }
  if (!normalized.improvementDirection) {
    normalized.improvementDirection = fallbackImprovementDirection(evaluationDimension)
  }
  return normalized
}

function fromMockPerformance(supplierId: string, record: Performance): SupplierPerformanceRecord {
  return normalizePerformance({
    id: String(record.id),
    supplierId,
    score: record.score,
    performanceLevel: record.performanceLevel,
    evaluationDimension: record.evaluationDimension,
    evaluationRemark: record.evaluationRemark,
    evaluator: record.evaluator,
    evaluationTime: record.evaluationTime
  })
}

/** 新增供应商绩效评分（仅管理员） */
export async function createPerformance(data: {
  supplierId: string
  score: number
  performanceLevel: string
  evaluationDimension: string
  evaluationRemark?: string
  deductionReason?: string
  improvementDirection?: string
  evaluator?: string
  evaluationTime?: string
}) {
  await request.post('/supplier-performances', data)
}

export async function fetchSupplierPerformances(
  supplierId: string,
  page = 1,
  pageSize = 50
): Promise<SupplierPerformanceRecord[]> {
  if (!USE_REAL_API) {
    const supplier = await fetchMockSupplierById(supplierId)
    return (supplier?.performances ?? []).map((item) => fromMockPerformance(supplierId, item))
  }

  const data = await request.get<unknown, PageResp<BackendSupplierPerformance>>('/supplier-performances', {
    params: { current: page, size: pageSize, supplierId }
  })
  return (data.records ?? []).map(normalizePerformance)
}
