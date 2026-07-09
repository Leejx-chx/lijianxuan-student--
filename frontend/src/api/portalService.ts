import request from './request'
import { fetchSupplierById, type Supplier } from './supplierService'
import { fetchContracts, type ContractRecord } from './contractService'

export interface PortalPerformanceItem {
  id: string
  evaluationDimension: string
  score: number
  performanceLevel: string
  deductionReason: string
  improvementDirection: string
  evaluator: string
  evaluationTime: string
  declined: boolean
}

export interface PortalPerformanceSummary {
  supplierId: string
  supplierName: string
  riskLevel: string
  riskScore: number
  riskStatusText: string
  performanceScore: number
  summary: string
  problemDescription: string
  improvementAdvice: string
  items: PortalPerformanceItem[]
  declinedItems: PortalPerformanceItem[]
}

interface BackendPerformanceSummary {
  supplierId: string
  supplierName: string
  riskLevel: string
  riskScore: number
  riskStatusText: string
  performanceScore: number
  summary: string
  problemDescription: string
  improvementAdvice: string
  items: Array<{
    id: string
    evaluationDimension: string
    score: number
    performanceLevel: string
    deductionReason: string
    improvementDirection: string
    evaluator: string
    evaluationTime: string
    declined: boolean
  }>
  declinedItems: Array<{
    id: string
    evaluationDimension: string
    score: number
    performanceLevel: string
    deductionReason: string
    improvementDirection: string
    evaluator: string
    evaluationTime: string
    declined: boolean
  }>
}

export interface PortalData {
  supplier: Supplier | null
  contracts: ContractRecord[]
  performance: PortalPerformanceSummary | null
}

function normalizePerformance(data: BackendPerformanceSummary): PortalPerformanceSummary {
  return {
    supplierId: String(data.supplierId),
    supplierName: data.supplierName,
    riskLevel: data.riskLevel,
    riskScore: Number(data.riskScore ?? 0),
    riskStatusText: data.riskStatusText,
    performanceScore: Number(data.performanceScore ?? 0),
    summary: data.summary,
    problemDescription: data.problemDescription,
    improvementAdvice: data.improvementAdvice,
    items: (data.items ?? []).map((item) => ({
      ...item,
      id: String(item.id),
      score: Number(item.score ?? 0)
    })),
    declinedItems: (data.declinedItems ?? []).map((item) => ({
      ...item,
      id: String(item.id),
      score: Number(item.score ?? 0)
    }))
  }
}

export async function fetchPortalData(supplierId: string): Promise<PortalData> {
  const [supplier, contracts, performance] = await Promise.all([
    fetchSupplierById(supplierId).catch(() => undefined),
    fetchContracts({ supplierId, page: 1, pageSize: 6 }).catch(() => ({ list: [], total: 0 })),
    request.get<unknown, BackendPerformanceSummary>('/portal/performance').then(normalizePerformance).catch(() => null)
  ])

  return {
    supplier: supplier ?? null,
    contracts: contracts.list,
    performance
  }
}
