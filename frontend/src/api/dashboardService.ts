import request from './request'
import { fetchContracts, type ContractRecord, type ReviewStatus } from './contractService'
import {
  fetchSuppliers,
  type QualificationStatus,
  type RiskLevel,
  type Supplier
} from './supplierService'

export interface DashboardContractWarning {
  id: string
  contractId: string
  contractName: string
  warningType: string
  content: string
  triggerTime: string
  level: 'danger' | 'warning' | 'info' | 'success'
}

export interface DashboardRiskWarning {
  id: string
  supplierId: string
  bizType: string
  bizId: string
  warningType: string
  warningStatus: string
  content: string
  triggerTime: string
  level: 'danger' | 'warning' | 'info' | 'success'
}

export interface DashboardDistributionItem {
  key: string
  name: string
  value: number
}

export interface DashboardSupplierBrief {
  id: string
  supplierName: string
  riskLevel: RiskLevel
  riskScore: number
}

export interface DashboardContractBrief {
  id: string
  contractName: string
  supplierName: string
  expiryDate: string
  contractStatus: string
}

export interface SupplyRiskOverview {
  supplierTotal: number
  contractTotal: number
  highRiskSupplierCount: number
  pendingQualificationWarningCount: number
  expiringContractCount: number
  pendingReviewContractCount: number
  supplierRiskDist: DashboardDistributionItem[]
  reviewStatusDist: DashboardDistributionItem[]
  highRiskSuppliers: DashboardSupplierBrief[]
  expiringContracts: DashboardContractBrief[]
  qualificationWarnings: DashboardRiskWarning[]
  recentWarnings: DashboardRiskWarning[]
  generatedAt: string
  fromCache: boolean
}

interface BackendRiskWarning {
  id: string
  supplierId?: string | number | null
  bizType?: string | null
  bizId?: string | number | null
  warningType?: string | null
  warningLevel?: string | null
  warningContent?: string | null
  warningStatus?: string | null
  triggerTime?: string | null
}

interface BackendPageResp<T> {
  records?: T[]
  total?: number
}

const OVERVIEW_CACHE_KEY = 'scm.dashboard.supplyRiskOverview'
const OVERVIEW_PAGE_SIZE = 1000
const CONTRACT_EXPIRING_DAYS = 30

function mapLevel(level?: string | null): DashboardContractWarning['level'] {
  switch ((level || '').toUpperCase()) {
    case 'HIGH':
      return 'danger'
    case 'MEDIUM':
      return 'warning'
    case 'LOW':
      return 'success'
    default:
      return 'info'
  }
}

function toDashboardRiskWarning(item: BackendRiskWarning): DashboardRiskWarning {
  return {
    id: String(item.id),
    supplierId: String(item.supplierId ?? ''),
    bizType: item.bizType || '',
    bizId: String(item.bizId ?? ''),
    warningType: item.warningType || '风险预警',
    warningStatus: item.warningStatus || 'PENDING',
    content: item.warningContent || '暂无预警内容',
    triggerTime: item.triggerTime || '',
    level: mapLevel(item.warningLevel)
  }
}

function toDashboardWarning(item: BackendRiskWarning): DashboardContractWarning {
  const contractId = String(item.bizId ?? '')
  return {
    id: String(item.id),
    contractId,
    contractName: contractId ? `合同 #${contractId}` : '未关联合同',
    warningType: item.warningType || '合同预警',
    content: item.warningContent || '暂无预警内容',
    triggerTime: item.triggerTime || '',
    level: mapLevel(item.warningLevel)
  }
}

export async function fetchDashboardRiskWarnings(size = 200): Promise<DashboardRiskWarning[]> {
  const data = await request.get<unknown, BackendPageResp<BackendRiskWarning>>('/supplier-risk-warnings', {
    params: {
      current: 1,
      size
    }
  })

  return (data.records ?? []).map(toDashboardRiskWarning)
}

export async function fetchDashboardContractWarnings(): Promise<DashboardContractWarning[]> {
  const data = await request.get<unknown, BackendPageResp<BackendRiskWarning>>('/supplier-risk-warnings', {
    params: {
      current: 1,
      size: 20
    }
  })

  return (data.records ?? [])
    .filter((item) => item.bizId !== null && item.bizId !== undefined)
    .map(toDashboardWarning)
}

function countBy<T extends string>(items: string[], names: Record<T, string>): DashboardDistributionItem[] {
  return (Object.keys(names) as T[]).map((key) => ({
    key,
    name: names[key],
    value: items.filter((item) => item === key).length
  }))
}

function startOfToday() {
  const now = new Date()
  return new Date(now.getFullYear(), now.getMonth(), now.getDate())
}

function isWithinNextDays(dateText: string, days: number) {
  if (!dateText) return false
  const date = new Date(`${dateText}T00:00:00`)
  if (Number.isNaN(date.getTime())) return false
  const start = startOfToday()
  const end = new Date(start)
  end.setDate(start.getDate() + days)
  return date >= start && date <= end
}

function isPendingQualificationWarning(item: DashboardRiskWarning) {
  const bizType = item.bizType.toUpperCase()
  const warningType = item.warningType.toUpperCase()
  const status = item.warningStatus.toUpperCase()
  return status !== 'PROCESSED' && bizType === 'QUALIFICATION' && ['EXPIRING', 'EXPIRED'].includes(warningType)
}

function qualificationWarningFromSupplier(supplier: Supplier): DashboardRiskWarning | null {
  const status = supplier.qualificationStatus as QualificationStatus
  if (status !== 'EXPIRING' && status !== 'EXPIRED') return null
  return {
    id: `supplier-${supplier.id}-${status}`,
    supplierId: supplier.id,
    bizType: 'QUALIFICATION',
    bizId: supplier.id,
    warningType: status,
    warningStatus: 'PENDING',
    content:
      status === 'EXPIRED'
        ? `${supplier.supplierName} 存在已过期资质，请尽快复核。`
        : `${supplier.supplierName} 存在即将过期资质，请跟进更新。`,
    triggerTime: '',
    level: status === 'EXPIRED' ? 'danger' : 'warning'
  }
}

function buildOverview(
  suppliers: Supplier[],
  contracts: ContractRecord[],
  riskWarnings: DashboardRiskWarning[]
): SupplyRiskOverview {
  const pendingQualificationWarnings = riskWarnings.filter(isPendingQualificationWarning)
  const fallbackQualificationWarnings = suppliers
    .map(qualificationWarningFromSupplier)
    .filter((item): item is DashboardRiskWarning => Boolean(item))
  const qualificationWarnings = pendingQualificationWarnings.length
    ? pendingQualificationWarnings
    : fallbackQualificationWarnings

  return {
    supplierTotal: suppliers.length,
    contractTotal: contracts.length,
    highRiskSupplierCount: suppliers.filter((item) => item.riskLevel === 'HIGH').length,
    pendingQualificationWarningCount: qualificationWarnings.length,
    expiringContractCount: contracts.filter((item) => isWithinNextDays(item.expiryDate, CONTRACT_EXPIRING_DAYS)).length,
    pendingReviewContractCount: contracts.filter((item) => item.reviewStatus === 'PENDING').length,
    supplierRiskDist: countBy<RiskLevel>(
      suppliers.map((item) => item.riskLevel),
      { HIGH: '高风险', MEDIUM: '中风险', LOW: '低风险' }
    ),
    reviewStatusDist: countBy<ReviewStatus>(
      contracts.map((item) => item.reviewStatus),
      { PENDING: '待审查', REVIEWING: 'AI审查中', AI_REVIEWED: 'AI已审', MANUAL_REVIEW: '人工复核', APPROVED: '已通过', REVIEW_FAILED: 'AI审查失败' }
    ),
    highRiskSuppliers: suppliers
      .filter((item) => item.riskLevel === 'HIGH')
      .sort((a, b) => a.riskScore - b.riskScore)
      .slice(0, 5)
      .map((item) => ({
        id: item.id,
        supplierName: item.supplierName,
        riskLevel: item.riskLevel,
        riskScore: item.riskScore
      })),
    expiringContracts: contracts
      .filter((item) => isWithinNextDays(item.expiryDate, CONTRACT_EXPIRING_DAYS))
      .sort((a, b) => new Date(a.expiryDate).getTime() - new Date(b.expiryDate).getTime())
      .slice(0, 5)
      .map((item) => ({
        id: item.id,
        contractName: item.contractName,
        supplierName: item.supplierName,
        expiryDate: item.expiryDate,
        contractStatus: item.contractStatus
      })),
    qualificationWarnings,
    recentWarnings: riskWarnings.slice(0, 5),
    generatedAt: new Date().toLocaleString(),
    fromCache: false
  }
}

function readCachedOverview(): SupplyRiskOverview | null {
  try {
    const raw = window.localStorage.getItem(OVERVIEW_CACHE_KEY)
    if (!raw) return null
    const cached = JSON.parse(raw) as SupplyRiskOverview
    return { ...cached, fromCache: true }
  } catch {
    return null
  }
}

function writeCachedOverview(data: SupplyRiskOverview) {
  try {
    window.localStorage.setItem(OVERVIEW_CACHE_KEY, JSON.stringify({ ...data, fromCache: false }))
  } catch {
    // localStorage 不可用时不影响看板实时展示。
  }
}

export async function fetchSupplyRiskOverview(): Promise<SupplyRiskOverview> {
  try {
    const [supplierPage, contractPage, riskWarnings] = await Promise.all([
      fetchSuppliers({ page: 1, pageSize: OVERVIEW_PAGE_SIZE }),
      fetchContracts({ page: 1, pageSize: OVERVIEW_PAGE_SIZE }),
      fetchDashboardRiskWarnings(OVERVIEW_PAGE_SIZE).catch(() => [])
    ])
    const overview = buildOverview(supplierPage.list, contractPage.list, riskWarnings)
    writeCachedOverview(overview)
    return overview
  } catch (error) {
    const cached = readCachedOverview()
    if (cached) return cached
    throw error
  }
}
