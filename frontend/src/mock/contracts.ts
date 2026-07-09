import { fetchSupplierById, fetchSuppliers } from './suppliers'

export type ContractRiskLevel = 'HIGH' | 'MEDIUM' | 'LOW' | 'INFO'
export type ContractStatus = 'DRAFT' | 'ACTIVE' | 'EXPIRED' | 'TERMINATED'
export type ReviewStatus = 'PENDING' | 'REVIEWING' | 'AI_REVIEWED' | 'MANUAL_REVIEW' | 'APPROVED' | 'REVIEW_FAILED'

export interface ContractRiskItem {
  id: string
  level: ContractRiskLevel
  type: string
  title: string
  description: string
  suggestion: string
}

export interface ContractReviewSummary {
  id: string
  overallLevel: Exclude<ContractRiskLevel, 'INFO'>
  reviewedAt: string
  reviewer: string
  conclusion: string
  items: ContractRiskItem[]
}

export interface ContractReviewRecord {
  id: string
  contractId: string
  reviewType: string
  reviewStatus: ReviewStatus
  riskLevel: Exclude<ContractRiskLevel, 'INFO'>
  reviewSummary: string
  riskPoints: string
  reviewerId?: string
  reviewedTime: string
}

export interface ContractFulfillmentNode {
  id: string
  fulfillmentStatus: string
  plannedDate: string
  actualDate: string
  fulfillmentRemark: string
}

export interface ContractFulfillmentPayload {
  contractId: string
  fulfillmentStatus: string
  plannedDate: string
  actualDate: string
  fulfillmentRemark: string
}

export interface ContractSupplierRef {
  id: string
  supplierName: string
  supplierCode: string
  contactPerson: string
  contactPhone: string
}

export interface ContractRecord {
  id: string
  contractNo: string
  contractName: string
  contractType: string
  supplierId: string
  supplierName: string
  contractAmount: number
  signingDate: string
  effectiveDate: string
  expiryDate: string
  contractStatus: ContractStatus
  reviewStatus: ReviewStatus
  riskLevel: Exclude<ContractRiskLevel, 'INFO'>
  fileUrl: string
  fullTextPreview: string
  alerts?: Array<{
    id: string
    level: 'error' | 'warning' | 'info'
    title: string
    message: string
  }>
  supplier: ContractSupplierRef
  reviewSummary: ContractReviewSummary
  fulfillmentRecords: ContractFulfillmentNode[]
}

export interface ContractQuery {
  keyword?: string
  supplierId?: string
  supplierName?: string
  minAmount?: number | null
  maxAmount?: number | null
  contractStatus?: ContractStatus | ''
  reviewStatus?: ReviewStatus | ''
  riskLevel?: Exclude<ContractRiskLevel, 'INFO'> | ''
  page?: number
  pageSize?: number
}

export interface ContractCreatePayload {
  contractNo: string
  contractName: string
  contractType: string
  supplierId: string
  contractAmount: number | null
  signingDate: string
  effectiveDate: string
  expiryDate: string
  fileUrl: string
}

export interface ContractFileUploadResult {
  fileUrl: string
  fileName: string
  fileSize: number
  manualModeEnabled?: boolean
  message?: string
}

function buildPendingReviewSummary(contractId: string): ContractReviewSummary {
  return {
    id: `rv-${contractId}`,
    overallLevel: 'LOW',
    reviewedAt: '',
    reviewer: '待审查',
    conclusion: '合同已录入，但尚未完成 AI 审查，请先触发审查后再查看正式风险结果。',
    items: [
      {
        id: `pending-${contractId}`,
        level: 'INFO',
        type: '审查状态',
        title: '待审查',
        description: '当前合同未完成 AI 审查，不能直接按低风险理解。',
        suggestion: '请先触发 AI 审查或安排人工复核。'
      }
    ]
  }
}

const CONTRACTS: ContractRecord[] = [
  {
    id: '9001',
    contractNo: 'CON-2026-001',
    contractName: 'A公司年度原材料采购框架合同',
    contractType: '采购合同',
    supplierId: '1001',
    supplierName: 'A公司',
    contractAmount: 1280000,
    signingDate: '2026-01-12',
    effectiveDate: '2026-01-15',
    expiryDate: '2026-06-30',
    contractStatus: 'ACTIVE',
    reviewStatus: 'AI_REVIEWED',
    riskLevel: 'MEDIUM',
    fileUrl: 'https://example.com/contracts/con-2026-001.pdf',
    fullTextPreview: '本合同约定甲方向乙方采购年度原材料，包含交付批次、验收标准、结算周期与违约责任等核心条款。',
    supplier: {
      id: '1001',
      supplierName: 'A公司',
      supplierCode: 'SUP-A-001',
      contactPerson: '王经理',
      contactPhone: '13800010001'
    },
    reviewSummary: {
      id: 'rv-9001',
      overallLevel: 'MEDIUM',
      reviewedAt: '2026-06-13 14:32',
      reviewer: 'AI 审查引擎',
      conclusion: '存在付款节点描述不够明确与违约责任触发条件模糊的问题，建议人工复核后签署。',
      items: [
        {
          id: 'r1',
          level: 'HIGH',
          type: '付款条款',
          title: '付款条件描述模糊',
          description: '合同中“验收后尽快付款”未约定具体天数，可能导致回款争议。',
          suggestion: '建议明确为“验收通过后 30 个自然日内付款”。'
        },
        {
          id: 'r2',
          level: 'MEDIUM',
          type: '违约责任',
          title: '违约责任边界不清晰',
          description: '对逾期交付的违约金计算方式描述不完整。',
          suggestion: '补充违约金比例及上限。'
        }
      ]
    },
    fulfillmentRecords: [
      {
        id: 'f-9001-1',
        fulfillmentStatus: 'IN_PROGRESS',
        plannedDate: '2026-06-20',
        actualDate: '2026-06-20',
        fulfillmentRemark: '第一批原材料已按计划交付。'
      }
    ]
  },
  {
    id: '9002',
    contractNo: 'CON-2026-014',
    contractName: 'B公司智能设备采购合同',
    contractType: '设备采购',
    supplierId: '1002',
    supplierName: 'B公司',
    contractAmount: 5600000,
    signingDate: '2026-02-08',
    effectiveDate: '2026-02-10',
    expiryDate: '2027-02-09',
    contractStatus: 'ACTIVE',
    reviewStatus: 'APPROVED',
    riskLevel: 'LOW',
    fileUrl: 'https://example.com/contracts/con-2026-014.pdf',
    fullTextPreview: '本合同覆盖智能设备供货、安装调试、验收培训与售后服务条款，关键节点定义完整。',
    supplier: {
      id: '1002',
      supplierName: 'B公司',
      supplierCode: 'SUP-B-014',
      contactPerson: '李总',
      contactPhone: '13800010002'
    },
    reviewSummary: {
      id: 'rv-9002',
      overallLevel: 'LOW',
      reviewedAt: '2026-06-12 09:10',
      reviewer: '法务复核',
      conclusion: '合同结构完整，核心权责、履约节点与付款条件明确，可进入签署阶段。',
      items: [
        {
          id: 'r3',
          level: 'INFO',
          type: '完整性',
          title: '关键条款齐全',
          description: '交付、付款、验收、保修等关键条款已完整覆盖。',
          suggestion: '保持当前合同模板版本。'
        }
      ]
    },
    fulfillmentRecords: [
      {
        id: 'f-9002-1',
        fulfillmentStatus: 'COMPLETED',
        plannedDate: '2026-05-10',
        actualDate: '2026-05-09',
        fulfillmentRemark: '设备已完成安装调试并通过验收。'
      }
    ]
  },
  {
    id: '9003',
    contractNo: 'CON-2026-026',
    contractName: 'A公司季度辅料采购合同',
    contractType: '采购合同',
    supplierId: '1001',
    supplierName: 'A公司',
    contractAmount: 86000,
    signingDate: '2026-03-05',
    effectiveDate: '2026-03-06',
    expiryDate: '2026-09-30',
    contractStatus: 'ACTIVE',
    reviewStatus: 'PENDING',
    riskLevel: 'LOW',
    fileUrl: 'https://example.com/contracts/con-2026-026.pdf',
    fullTextPreview: '季度辅料补充协议，主要约定辅料品类、交付频次和对账周期。',
    supplier: {
      id: '1001',
      supplierName: 'A公司',
      supplierCode: 'SUP-A-001',
      contactPerson: '王经理',
      contactPhone: '13800010001'
    },
    reviewSummary: buildPendingReviewSummary('9003'),
    fulfillmentRecords: []
  },
  {
    id: '9004',
    contractNo: 'CON-2025-118',
    contractName: 'C公司物流服务续签合同',
    contractType: '物流服务',
    supplierId: '1003',
    supplierName: 'C公司',
    contractAmount: 320000,
    signingDate: '2025-11-20',
    effectiveDate: '2025-12-01',
    expiryDate: '2026-05-31',
    contractStatus: 'EXPIRED',
    reviewStatus: 'MANUAL_REVIEW',
    riskLevel: 'HIGH',
    fileUrl: 'https://example.com/contracts/con-2025-118.pdf',
    fullTextPreview: '合同约定区域配送、仓储中转与时效服务，但责任分界和赔付标准存在争议点。',
    supplier: {
      id: '1003',
      supplierName: 'C公司',
      supplierCode: 'SUP-C-118',
      contactPerson: '周主管',
      contactPhone: '13800010003'
    },
    reviewSummary: {
      id: 'rv-9004',
      overallLevel: 'HIGH',
      reviewedAt: '2026-06-10 16:18',
      reviewer: '法务 + AI 联审',
      conclusion: '服务范围与赔付责任界定不清，存在较高履约争议风险，需人工复核后决定是否续签。',
      items: [
        {
          id: 'r5',
          level: 'HIGH',
          type: '责任划分',
          title: '赔付责任未明确归因',
          description: '运输途中损耗与仓储保管责任存在交叉区间。',
          suggestion: '拆分运输与仓储责任边界，并单列赔付标准。'
        },
        {
          id: 'r6',
          level: 'MEDIUM',
          type: '期限',
          title: '续签时间临近',
          description: '合同已临近失效，审查与续签流程存在时间压力。',
          suggestion: '优先安排人工复核与商务确认。'
        }
      ]
    },
    fulfillmentRecords: [
      {
        id: 'f-9004-1',
        fulfillmentStatus: 'DELAYED',
        plannedDate: '2026-05-01',
        actualDate: '2026-05-06',
        fulfillmentRemark: '物流时效比计划晚 5 天，触发复盘。'
      }
    ]
  }
]

let nextId = 9100

function delay<T>(data: T, ms = 240): Promise<T> {
  return new Promise((resolve) => setTimeout(() => resolve(data), ms))
}

function clone<T>(data: T): T {
  if (data === undefined || data === null) {
    return data
  }
  return JSON.parse(JSON.stringify(data)) as T
}

export async function fetchContracts(query: ContractQuery = {}): Promise<{ list: ContractRecord[]; total: number }> {
  const {
    keyword = '',
    supplierId = '',
    supplierName = '',
    minAmount = null,
    maxAmount = null,
    contractStatus = '',
    reviewStatus = '',
    riskLevel = '',
    page = 1,
    pageSize = 10
  } = query

  let rows = CONTRACTS.slice()

  if (keyword.trim()) {
    const text = keyword.trim()
    rows = rows.filter((row) => row.contractName.includes(text) || row.contractNo.includes(text))
  }
  if (supplierId) {
    rows = rows.filter((row) => row.supplierId === supplierId)
  }
  if (supplierName.trim()) {
    rows = rows.filter((row) => row.supplierName.includes(supplierName.trim()))
  }
  if (minAmount !== null && minAmount !== undefined) {
    rows = rows.filter((row) => row.contractAmount >= minAmount)
  }
  if (maxAmount !== null && maxAmount !== undefined) {
    rows = rows.filter((row) => row.contractAmount <= maxAmount)
  }
  if (contractStatus) {
    rows = rows.filter((row) => row.contractStatus === contractStatus)
  }
  if (reviewStatus) {
    rows = rows.filter((row) => row.reviewStatus === reviewStatus)
  }
  if (riskLevel) {
    rows = rows.filter((row) => row.riskLevel === riskLevel)
  }

  const total = rows.length
  const start = (page - 1) * pageSize
  const list = rows.slice(start, start + pageSize).map((item) => clone(item))
  return delay({ list, total })
}

export async function fetchContractById(id: string): Promise<ContractRecord | undefined> {
  return delay(clone(CONTRACTS.find((row) => row.id === id)))
}

export async function fetchContractSuppliers(): Promise<Array<{ label: string; value: string }>> {
  const { list } = await fetchSuppliers({ page: 1, pageSize: 200 })
  return delay(list.map((supplier) => ({ label: supplier.supplierName, value: supplier.id })))
}

export async function uploadContractFile(file: File): Promise<ContractFileUploadResult> {
  return delay({
    fileUrl: `/mock/contracts/${encodeURIComponent(file.name)}`,
    fileName: file.name,
    fileSize: file.size,
    manualModeEnabled: false,
    message: '合同上传成功'
  })
}

export async function createContract(payload: ContractCreatePayload): Promise<ContractRecord> {
  const contractNo = payload.contractNo.trim()
  if (CONTRACTS.some((item) => item.contractNo === contractNo)) {
    return Promise.reject(new Error('该合同编号已存在'))
  }

  const supplierName = CONTRACTS.find((item) => item.supplierId === payload.supplierId)?.supplierName ?? `供应商${payload.supplierId}`
  const supplier = CONTRACTS.find((item) => item.supplierId === payload.supplierId)?.supplier ?? {
    id: payload.supplierId,
    supplierName,
    supplierCode: `SUP-${payload.supplierId}`,
    contactPerson: '待补充',
    contactPhone: '待补充'
  }

  const supplierMaster = await fetchSupplierById(payload.supplierId)
  const resolvedSupplierName = supplierMaster?.supplierName ?? supplierName
  const resolvedSupplier = supplierMaster
    ? {
        id: supplierMaster.id,
        supplierName: supplierMaster.supplierName,
        supplierCode: supplierMaster.supplierCode,
        contactPerson: supplierMaster.contactPerson,
        contactPhone: supplierMaster.contactPhone
      }
    : supplier

  const created: ContractRecord = {
    id: String(nextId++),
    contractNo,
    contractName: payload.contractName,
    contractType: payload.contractType,
    supplierId: payload.supplierId,
    supplierName: resolvedSupplierName,
    contractAmount: Number(payload.contractAmount ?? 0),
    signingDate: payload.signingDate,
    effectiveDate: payload.effectiveDate,
    expiryDate: payload.expiryDate,
    contractStatus: 'DRAFT',
    reviewStatus: 'PENDING',
    riskLevel: 'LOW',
    fileUrl: payload.fileUrl,
    fullTextPreview: '新上传合同，待后续接入正文解析与 AI 审查结果。',
    supplier: resolvedSupplier,
    reviewSummary: buildPendingReviewSummary(String(nextId)),
    fulfillmentRecords: []
  }

  CONTRACTS.unshift(created)
  return delay(clone(created))
}

export async function parseContract(contractId: string, text: string): Promise<ContractReviewRecord> {
  const contract = CONTRACTS.find((row) => row.id === contractId)
  if (!contract) {
    throw new Error('合同不存在')
  }
  if (!text.trim()) {
    throw new Error('合同文本不能为空')
  }

  const hasMismatch = text.includes('乙方') && !text.includes(contract.supplierName)
  const hasVaguePayment = text.includes('尽快付款') || text.includes('另行协商付款')
  const hasLiability = text.includes('违约责任')
  const level: Exclude<ContractRiskLevel, 'INFO'> = hasMismatch || hasVaguePayment ? 'HIGH' : hasLiability ? 'LOW' : 'MEDIUM'
  const items: ContractRiskItem[] = []

  if (hasMismatch) {
    items.push({
      id: `risk-${Date.now()}-supplier`,
      level: 'HIGH',
      type: '供应商一致性',
      title: '合同乙方与关联供应商不匹配',
      description: `合同文本未识别到关联供应商“${contract.supplierName}”。`,
      suggestion: '建议人工核对合同乙方主体。'
    })
  }
  if (hasVaguePayment) {
    items.push({
      id: `risk-${Date.now()}-payment`,
      level: 'HIGH',
      type: '付款条款',
      title: '付款条件表述模糊',
      description: '合同中存在“尽快付款”或“另行协商付款”等不明确表述。',
      suggestion: '建议补充明确付款时间与触发条件。'
    })
  }
  if (!hasLiability) {
    items.push({
      id: `risk-${Date.now()}-liability`,
      level: 'MEDIUM',
      type: '完整性',
      title: '缺少违约责任条款',
      description: '合同正文中未识别到明确的违约责任内容。',
      suggestion: '建议补充违约责任与争议处理条款。'
    })
  }
  if (!items.length) {
    items.push({
      id: `risk-${Date.now()}-ok`,
      level: 'INFO',
      type: '完整性',
      title: '关键条款已初步识别',
      description: '当前文本已识别基础合同要素，未发现明显高风险表达。',
      suggestion: '仍建议人工复核关键商务条款。'
    })
  }

  contract.reviewStatus = 'AI_REVIEWED'
  contract.riskLevel = level
  contract.reviewSummary = {
    id: `rv-${Date.now()}`,
    overallLevel: level,
    reviewedAt: new Date().toLocaleString(),
    reviewer: 'AI 审查引擎',
    conclusion: level === 'HIGH' ? '检测到高风险问题，建议立即人工复核。' : 'AI 已完成合同关键条款初步解析。',
    items
  }

  return delay({
    id: contract.reviewSummary.id,
    contractId,
    reviewType: 'AI',
    reviewStatus: 'AI_REVIEWED',
    riskLevel: level,
    reviewSummary: contract.reviewSummary.conclusion,
    riskPoints: JSON.stringify(items),
    reviewedTime: contract.reviewSummary.reviewedAt
  })
}

export async function confirmReview(recordId: string, payload: Partial<ContractReviewRecord>): Promise<ContractReviewRecord> {
  const contract = CONTRACTS.find((row) => row.reviewSummary.id === recordId)
  if (!contract) {
    throw new Error('审查记录不存在')
  }
  contract.reviewStatus = 'APPROVED'
  contract.reviewSummary.reviewer = '人工复核'
  contract.reviewSummary.reviewedAt = new Date().toLocaleString()
  contract.reviewSummary.conclusion = payload.reviewSummary || `${contract.reviewSummary.conclusion} 人工复核已确认。`
  return delay({
    id: recordId,
    contractId: contract.id,
    reviewType: 'MANUAL',
    reviewStatus: 'APPROVED',
    riskLevel: contract.riskLevel,
    reviewSummary: contract.reviewSummary.conclusion,
    riskPoints: JSON.stringify(contract.reviewSummary.items),
    reviewedTime: contract.reviewSummary.reviewedAt
  })
}

export async function createContractFulfillment(payload: ContractFulfillmentPayload): Promise<ContractFulfillmentNode> {
  const contract = CONTRACTS.find((item) => item.id === payload.contractId)
  if (!contract) {
    return Promise.reject(new Error('合同不存在'))
  }

  const node: ContractFulfillmentNode = {
    id: `f-${payload.contractId}-${Date.now()}`,
    fulfillmentStatus: payload.fulfillmentStatus,
    plannedDate: payload.plannedDate,
    actualDate: payload.actualDate,
    fulfillmentRemark: payload.fulfillmentRemark
  }

  contract.fulfillmentRecords.unshift(node)
  return delay(clone(node))
}

export async function updateContractFulfillment(id: string, payload: ContractFulfillmentPayload): Promise<ContractFulfillmentNode> {
  const contract = CONTRACTS.find((item) => item.id === payload.contractId)
  const node = contract?.fulfillmentRecords.find((item) => item.id === id)
  if (!contract || !node) {
    return Promise.reject(new Error('履约节点不存在'))
  }

  node.fulfillmentStatus = payload.fulfillmentStatus
  node.plannedDate = payload.plannedDate
  node.actualDate = payload.actualDate
  node.fulfillmentRemark = payload.fulfillmentRemark
  return delay(clone(node))
}

export async function deleteContractFulfillment(id: string, contractId: string): Promise<void> {
  const contract = CONTRACTS.find((item) => item.id === contractId)
  if (!contract) {
    return Promise.reject(new Error('合同不存在'))
  }

  const index = contract.fulfillmentRecords.findIndex((item) => item.id === id)
  if (index < 0) {
    return Promise.reject(new Error('履约节点不存在'))
  }

  contract.fulfillmentRecords.splice(index, 1)
  return delay(undefined)
}

export async function fetchSystemConfigState(): Promise<{ aiManualModeEnabled: boolean }> {
  return delay({ aiManualModeEnabled: false })
}
