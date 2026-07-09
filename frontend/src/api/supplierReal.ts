/**
 * 供应商模块「真实后端」数据层。
 *
 * 与 `@/mock/suppliers` 暴露完全相同的函数签名,二者由 `@/api/supplierService` 的
 * `USE_REAL_API` 开关切换,页面调用方式不变。
 *
 * 对接后端接口（经 `@/api/request` 统一解包 Result.data）：
 *   GET    /suppliers?current&size&keyword   分页查询
 *   GET    /suppliers/{id}                   查询详情
 *   POST   /suppliers                        新建（后端按 creditCode 唯一性校验）
 *   PUT    /suppliers/{id}                   更新（冻结/解冻走这里）
 *
 * 说明：后端供应商详情接口只返回供应商档案基础字段；资质、绩效、合同明细
 * 由各自独立接口补充加载，避免一个详情接口承载过多子表数据。
 */
import request from './request'
import type {
  Supplier,
  SupplierQuery,
  SupplierCreatePayload,
  SupplierStatus,
  RiskLevel
} from '@/mock/suppliers'

/** 后端供应商实体（JSON,id 已由后端序列化为字符串避免精度丢失） */
interface BackendSupplier {
  id: string
  supplierCode: string
  supplierName: string
  creditCode: string
  contactPerson?: string
  contactPhone?: string
  contactEmail?: string
  mainProducts?: string
  legalRepresentative?: string
  registeredCapital?: number
  address?: string
  supplierStatus?: string
  riskLevel?: string
  riskScore?: number
  qualificationStatus?: string
}

/** MyBatis-Plus 分页返回结构 */
interface PageResp {
  records: BackendSupplier[]
  total: number
}

function mapStatus(s?: string): SupplierStatus {
  return s === 'FROZEN' || s === 'DISABLED' ? 'FROZEN' : 'ACTIVE'
}

function mapRisk(l?: string): RiskLevel {
  return l === 'HIGH' || l === 'MEDIUM' || l === 'LOW' ? l : 'MEDIUM'
}

/** 后端实体 → 前端 Supplier（补齐前端展示需要、但后端暂未提供的字段） */
function toSupplier(b: BackendSupplier): Supplier {
  const score = Number(b.riskScore ?? 0)
  return {
    id: b.id,
    supplierCode: b.supplierCode,
    supplierName: b.supplierName,
    creditCode: b.creditCode,
    contactPerson: b.contactPerson ?? '',
    contactPhone: b.contactPhone ?? '',
    contactEmail: b.contactEmail ?? '',
    mainProducts: b.mainProducts ?? '',
    legalRepresentative: b.legalRepresentative ?? '',
    registeredCapital: Number(b.registeredCapital ?? 0),
    address: b.address ?? '',
    supplierStatus: mapStatus(b.supplierStatus),
    riskLevel: mapRisk(b.riskLevel),
    riskScore: score,
    // —— 以下为后端暂无接口的明细,前端占位 ——
    qualificationStatus: mapQualStatus(b.qualificationStatus),
    factorQualification: score,
    factorPerformance: score,
    factorContract: score,
    riskBasis: '（真实后端当前返回供应商档案基础信息；资质、绩效、合同明细由详情页按需调用独立接口补充。）',
    qualifications: [],
    performances: [],
    contracts: []
  }
}

/** 分页查询供应商列表 */
export async function fetchSuppliers(query: SupplierQuery = {}): Promise<{ list: Supplier[]; total: number }> {
  const { keyword = '', riskLevel = '', supplierStatus = '', page = 1, pageSize = 10 } = query
  const data = await request.get<unknown, PageResp>('/suppliers', {
    params: {
      current: page,
      size: pageSize,
      keyword: keyword || undefined,
      riskLevel: riskLevel || undefined,
      qualificationStatus: query.qualificationStatus || undefined,
      supplierStatus: supplierStatus || undefined
    }
  })
  let list = (data.records ?? []).map(toSupplier)
  return { list, total: data.total ?? 0 }
}

/** 查询单个供应商 */
export async function fetchSupplierById(id: string): Promise<Supplier | undefined> {
  const b = await request.get<unknown, BackendSupplier | null>(`/suppliers/${id}`)
  return b ? toSupplier(b) : undefined
}

/** 新建供应商（后端必填 supplierCode,这里自动生成；唯一性由后端按 creditCode 校验并抛错） */
export async function createSupplier(payload: SupplierCreatePayload): Promise<Supplier> {
  const body = { ...payload, supplierCode: 'SUP-' + Date.now() }
  const b = await request.post<unknown, BackendSupplier>('/suppliers', body)
  return toSupplier(b)
}

/** 后端风险画像 DTO（GET /suppliers/{id}/risk 返回，三因子 0~100 越高越安全） */
interface BackendRiskProfile {
  supplierId: string
  riskScore: number
  riskLevel: string
  factorQualification: number
  factorPerformance: number
  factorContract: number
  qualificationStatus: string
  warningCount: number
  riskBasis: string
}

/** 前端风险画像（字段名对齐 Supplier 中的画像相关字段，详情页直接覆盖使用） */
export interface RiskProfile {
  riskScore: number
  riskLevel: RiskLevel
  factorQualification: number
  factorPerformance: number
  factorContract: number
  qualificationStatus: Supplier['qualificationStatus']
  warningCount: number
  riskBasis: string
}

function mapQualStatus(s?: string): Supplier['qualificationStatus'] {
  return s === 'VALID' || s === 'EXPIRING' || s === 'EXPIRED' || s === 'PENDING' ? s : 'PENDING'
}

/** 查询（并触发后端重算入库）某供应商的综合风险画像 */
export async function fetchRiskProfile(id: string): Promise<RiskProfile> {
  const b = await request.get<unknown, BackendRiskProfile>(`/suppliers/${id}/risk`)
  return {
    riskScore: Number(b.riskScore ?? 0),
    riskLevel: mapRisk(b.riskLevel),
    factorQualification: Number(b.factorQualification ?? 0),
    factorPerformance: Number(b.factorPerformance ?? 0),
    factorContract: Number(b.factorContract ?? 0),
    qualificationStatus: mapQualStatus(b.qualificationStatus),
    warningCount: Number(b.warningCount ?? 0),
    riskBasis: b.riskBasis ?? ''
  }
}

/**
 * 冻结 / 解冻供应商账号。
 *
 * 走专用接口 PUT /suppliers/{id}/status：后端按权限矩阵校验「仅系统管理员可操作」，
 * 非管理员会收到 2003 无权限错误（前端已对非管理员隐藏开关，这里是后端兜底）。
 */
export async function toggleSupplierStatus(id: string, status: SupplierStatus): Promise<void> {
  await request.put(`/suppliers/${id}/status`, { supplierStatus: status })
}
