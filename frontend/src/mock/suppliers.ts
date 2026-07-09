/**
 * 供应商模块本地假数据 + 伪异步 API（迭代1前端演示用）。
 *
 * ⚠️ 仅用于前端演示/联调，不进数据库。接真实后端时：
 *    把本文件里的 fetchXxx / createSupplier 内部实现换成调用 `@/api/request`，
 *    页面调用方式不变（已留同样的函数签名与字段名）。
 *
 * 字段命名对齐后端实体（com.scm.supplier.entity）：
 *    Supplier / SupplierQualification / SupplierPerformance / SupplierRiskAssessment。
 * 综合评分约定：riskScore 为「综合评分」0~100，**越高越安全**；
 *    riskLevel 由评分派生：≥80 低风险 / 60~79 中风险 / <60 高风险。
 *    资质·绩效·履约三因子同理（越高越好），对应风险评估的三个快照维度。
 */

/** 风险等级（与后端 risk_level 取值对齐） */
export type RiskLevel = 'HIGH' | 'MEDIUM' | 'LOW'
/** 供应商账号/合作状态 */
export type SupplierStatus = 'ACTIVE' | 'FROZEN'
/** 资质状态：有效 / 即将过期 / 已过期 / 待审核 */
export type QualificationStatus = 'VALID' | 'EXPIRING' | 'EXPIRED' | 'PENDING'

/** 一条资质记录（对齐 supplier_qualification） */
export interface Qualification {
  id: number
  qualificationType: string
  qualificationName: string
  certificateNo: string
  validFrom: string
  validTo: string
  qualificationStatus: QualificationStatus
}

/** 一条绩效记录（对齐 supplier_performance） */
export interface Performance {
  id: number
  score: number
  performanceLevel: string
  evaluationDimension: string
  evaluationRemark: string
  evaluator: string
  evaluationTime: string
}

/** 关联合同（详情页“关联合同”标签页用，字段从简） */
export interface ContractRef {
  id: number
  contractNo: string
  contractName: string
  amount: number
  status: string
  signDate: string
}

/** 供应商完整结构（列表只用前半段字段，详情/风险画像用全部） */
export interface Supplier {
  id: string
  supplierCode: string
  supplierName: string
  creditCode: string
  contactPerson: string
  contactPhone: string
  contactEmail: string
  mainProducts: string
  legalRepresentative: string
  registeredCapital: number
  address: string
  supplierStatus: SupplierStatus
  riskLevel: RiskLevel
  riskScore: number
  // —— 详情 / 风险画像 ——
  qualificationStatus: QualificationStatus
  /** 资质因子分（越高越好） */
  factorQualification: number
  /** 绩效因子分（越高越好） */
  factorPerformance: number
  /** 履约因子分（越高越好） */
  factorContract: number
  /** AI 风险原因说明（对齐 risk_basis） */
  riskBasis: string
  qualifications: Qualification[]
  performances: Performance[]
  contracts: ContractRef[]
}

/** 新增供应商表单（创建时只填基础字段，评分由后端/演示默认生成） */
export interface SupplierCreatePayload {
  supplierName: string
  creditCode: string
  contactPerson: string
  contactPhone: string
  contactEmail: string
  mainProducts: string
  legalRepresentative: string
  registeredCapital: number
  address: string
}

/** 由综合评分派生风险等级（与注释里的阈值一致） */
export function levelFromScore(score: number): RiskLevel {
  if (score >= 80) return 'LOW'
  if (score >= 60) return 'MEDIUM'
  return 'HIGH'
}

/** 演示数据：6 家供应商，覆盖高/中/低风险与不同资质状态 */
const SUPPLIERS: Supplier[] = [
  {
    id: '1',
    supplierCode: 'SUP-0001',
    supplierName: '华东精密机械有限公司',
    creditCode: '91310000MA1FL2K30A',
    contactPerson: '王伟',
    contactPhone: '13800001111',
    contactEmail: 'wangwei@hd-precision.com',
    mainProducts: '精密轴承、传动部件',
    legalRepresentative: '王建国',
    registeredCapital: 5000,
    address: '上海市嘉定区工业园区 88 号',
    supplierStatus: 'ACTIVE',
    riskLevel: 'LOW',
    riskScore: 88,
    qualificationStatus: 'VALID',
    factorQualification: 92,
    factorPerformance: 86,
    factorContract: 87,
    riskBasis: '资质齐全且在有效期内，近一年绩效稳定、合同履约率 100%，综合风险低。建议维持现有合作并定期复评。',
    qualifications: [
      { id: 11, qualificationType: '营业执照', qualificationName: '营业执照', certificateNo: '91310000MA1FL2K30A', validFrom: '2020-03-01', validTo: '2030-03-01', qualificationStatus: 'VALID' },
      { id: 12, qualificationType: '体系认证', qualificationName: 'ISO9001 质量管理体系认证', certificateNo: 'ISO9001-2023-0451', validFrom: '2023-06-01', validTo: '2026-06-01', qualificationStatus: 'VALID' }
    ],
    performances: [
      { id: 101, score: 88, performanceLevel: '优秀', evaluationDimension: '交付及时性', evaluationRemark: '订单按时交付，无延期。', evaluator: '采购员小张', evaluationTime: '2026-03-15 10:20' },
      { id: 102, score: 85, performanceLevel: '良好', evaluationDimension: '产品质量', evaluationRemark: '抽检合格率 99.2%。', evaluator: '质检部', evaluationTime: '2026-04-10 14:00' }
    ],
    contracts: [
      { id: 1001, contractNo: 'HT-2026-018', contractName: '精密轴承年度采购合同', amount: 1200000, status: '履约中', signDate: '2026-01-10' }
    ]
  },
  {
    id: '2',
    supplierCode: 'SUP-0002',
    supplierName: '南方电子元件股份公司',
    creditCode: '91440300MA5DA2B11C',
    contactPerson: '陈芳',
    contactPhone: '13900002222',
    contactEmail: 'chenfang@nf-elec.com',
    mainProducts: '电容、电阻、连接器',
    legalRepresentative: '陈志强',
    registeredCapital: 8000,
    address: '广东省深圳市南山区科技园南区 12 栋',
    supplierStatus: 'ACTIVE',
    riskLevel: 'MEDIUM',
    riskScore: 72,
    qualificationStatus: 'EXPIRING',
    factorQualification: 65,
    factorPerformance: 78,
    factorContract: 74,
    riskBasis: '一项体系认证将在 30 天内到期，存在资质中断风险；绩效与履约整体良好。建议提醒供应商及时换证，列入重点关注。',
    qualifications: [
      { id: 21, qualificationType: '营业执照', qualificationName: '营业执照', certificateNo: '91440300MA5DA2B11C', validFrom: '2019-09-01', validTo: '2029-09-01', qualificationStatus: 'VALID' },
      { id: 22, qualificationType: '体系认证', qualificationName: 'ISO14001 环境管理体系认证', certificateNo: 'ISO14001-2023-0832', validFrom: '2023-07-01', validTo: '2026-07-05', qualificationStatus: 'EXPIRING' }
    ],
    performances: [
      { id: 201, score: 76, performanceLevel: '良好', evaluationDimension: '服务响应', evaluationRemark: '响应较及时，偶有备货不足。', evaluator: '采购员小张', evaluationTime: '2026-03-20 09:30' }
    ],
    contracts: [
      { id: 2001, contractNo: 'HT-2026-022', contractName: '电子元件季度供货合同', amount: 680000, status: '履约中', signDate: '2026-02-01' }
    ]
  },
  {
    id: '3',
    supplierCode: 'SUP-0003',
    supplierName: '西部物流运输有限公司',
    creditCode: '91610000MA6Y7E9X22',
    contactPerson: '李强',
    contactPhone: '13700003333',
    contactEmail: 'liqiang@west-logi.com',
    mainProducts: '仓储、干线运输',
    legalRepresentative: '李大海',
    registeredCapital: 3000,
    address: '陕西省西安市经开区物流大道 5 号',
    supplierStatus: 'ACTIVE',
    riskLevel: 'HIGH',
    riskScore: 52,
    qualificationStatus: 'EXPIRED',
    factorQualification: 40,
    factorPerformance: 55,
    factorContract: 58,
    riskBasis: '道路运输经营许可证已过期且尚未更新，资质合规性不达标；近期出现两次交付延期。综合风险高，建议暂缓新增订单并要求限期整改。',
    qualifications: [
      { id: 31, qualificationType: '营业执照', qualificationName: '营业执照', certificateNo: '91610000MA6Y7E9X22', validFrom: '2018-05-01', validTo: '2028-05-01', qualificationStatus: 'VALID' },
      { id: 32, qualificationType: '经营许可', qualificationName: '道路运输经营许可证', certificateNo: 'DLYS-2021-1187', validFrom: '2021-04-01', validTo: '2026-04-01', qualificationStatus: 'EXPIRED' }
    ],
    performances: [
      { id: 301, score: 54, performanceLevel: '待改进', evaluationDimension: '交付及时性', evaluationRemark: '两次干线运输延期，影响生产计划。', evaluator: '仓储部', evaluationTime: '2026-05-02 16:40' }
    ],
    contracts: [
      { id: 3001, contractNo: 'HT-2025-201', contractName: '区域配送服务合同', amount: 450000, status: '已逾期', signDate: '2025-11-15' }
    ]
  },
  {
    id: '4',
    supplierCode: 'SUP-0004',
    supplierName: '中原包装材料有限公司',
    creditCode: '91410100MA9KQ3L44D',
    contactPerson: '赵敏',
    contactPhone: '13600004444',
    contactEmail: 'zhaomin@zy-pack.com',
    mainProducts: '纸箱、缓冲包装',
    legalRepresentative: '赵立',
    registeredCapital: 1500,
    address: '河南省郑州市金水区包装产业园 3 号',
    supplierStatus: 'ACTIVE',
    riskLevel: 'LOW',
    riskScore: 83,
    qualificationStatus: 'VALID',
    factorQualification: 85,
    factorPerformance: 82,
    factorContract: 82,
    riskBasis: '资质有效、绩效稳定，价格与交付均符合预期，综合风险低。',
    qualifications: [
      { id: 41, qualificationType: '营业执照', qualificationName: '营业执照', certificateNo: '91410100MA9KQ3L44D', validFrom: '2021-01-01', validTo: '2031-01-01', qualificationStatus: 'VALID' }
    ],
    performances: [
      { id: 401, score: 82, performanceLevel: '良好', evaluationDimension: '综合', evaluationRemark: '合作平稳，无质量投诉。', evaluator: '采购员小张', evaluationTime: '2026-04-18 11:10' }
    ],
    contracts: [
      { id: 4001, contractNo: 'HT-2026-031', contractName: '包装材料年度框架合同', amount: 320000, status: '履约中', signDate: '2026-01-20' }
    ]
  },
  {
    id: '5',
    supplierCode: 'SUP-0005',
    supplierName: '北方化工原料集团',
    creditCode: '91120000MA3TY8Z55E',
    contactPerson: '孙浩',
    contactPhone: '13500005555',
    contactEmail: 'sunhao@bf-chem.com',
    mainProducts: '工业溶剂、添加剂',
    legalRepresentative: '孙建华',
    registeredCapital: 12000,
    address: '天津市滨海新区化工园区 9 号',
    supplierStatus: 'FROZEN',
    riskLevel: 'MEDIUM',
    riskScore: 64,
    qualificationStatus: 'PENDING',
    factorQualification: 60,
    factorPerformance: 66,
    factorContract: 67,
    riskBasis: '危化品经营许可证处于审核中，资质状态待确认；账号当前为冻结状态。建议待资质核验通过后再恢复合作。',
    qualifications: [
      { id: 51, qualificationType: '营业执照', qualificationName: '营业执照', certificateNo: '91120000MA3TY8Z55E', validFrom: '2017-08-01', validTo: '2027-08-01', qualificationStatus: 'VALID' },
      { id: 52, qualificationType: '经营许可', qualificationName: '危险化学品经营许可证', certificateNo: 'WHX-2026-0099', validFrom: '2026-06-01', validTo: '2029-06-01', qualificationStatus: 'PENDING' }
    ],
    performances: [
      { id: 501, score: 66, performanceLevel: '合格', evaluationDimension: '质量', evaluationRemark: '指标合格，单据偶有滞后。', evaluator: '质检部', evaluationTime: '2026-03-28 15:25' }
    ],
    contracts: [
      { id: 5001, contractNo: 'HT-2025-188', contractName: '工业溶剂采购合同', amount: 880000, status: '已完成', signDate: '2025-09-10' }
    ]
  },
  {
    id: '6',
    supplierCode: 'SUP-0006',
    supplierName: '东海智能装备有限公司',
    creditCode: '91330200MA2GP6N66F',
    contactPerson: '周琳',
    contactPhone: '13400006666',
    contactEmail: 'zhoulin@dh-equip.com',
    mainProducts: '自动化产线、工业机器人',
    legalRepresentative: '周文斌',
    registeredCapital: 20000,
    address: '浙江省宁波市北仑区智造大道 1 号',
    supplierStatus: 'ACTIVE',
    riskLevel: 'LOW',
    riskScore: 91,
    qualificationStatus: 'VALID',
    factorQualification: 95,
    factorPerformance: 90,
    factorContract: 89,
    riskBasis: '资质完整、技术实力强、历史履约优秀，综合风险很低，属核心战略供应商。',
    qualifications: [
      { id: 61, qualificationType: '营业执照', qualificationName: '营业执照', certificateNo: '91330200MA2GP6N66F', validFrom: '2016-02-01', validTo: '2036-02-01', qualificationStatus: 'VALID' },
      { id: 62, qualificationType: '体系认证', qualificationName: 'ISO9001 质量管理体系认证', certificateNo: 'ISO9001-2024-0712', validFrom: '2024-01-01', validTo: '2027-01-01', qualificationStatus: 'VALID' }
    ],
    performances: [
      { id: 601, score: 92, performanceLevel: '优秀', evaluationDimension: '综合', evaluationRemark: '交付、质量、服务均优秀。', evaluator: '采购总监', evaluationTime: '2026-05-12 10:00' }
    ],
    contracts: [
      { id: 6001, contractNo: 'HT-2026-005', contractName: '自动化产线集成合同', amount: 5600000, status: '履约中', signDate: '2026-01-05' }
    ]
  }
]

/** 自增 id（演示用，新增供应商时使用） */
let nextId = SUPPLIERS.length + 1

/** 模拟网络延迟，让前端能体现 loading 态 */
function delay<T>(data: T, ms = 300): Promise<T> {
  return new Promise((resolve) => setTimeout(() => resolve(data), ms))
}

/** 列表查询参数（与列表页筛选条一一对应） */
export interface SupplierQuery {
  keyword?: string
  riskLevel?: RiskLevel | ''
  qualificationStatus?: QualificationStatus | ''
  supplierStatus?: SupplierStatus | ''
  page?: number
  pageSize?: number
}

/** 分页查询供应商列表（伪 API） */
export function fetchSuppliers(query: SupplierQuery = {}): Promise<{ list: Supplier[]; total: number }> {
  const { keyword = '', riskLevel = '', qualificationStatus = '', supplierStatus = '', page = 1, pageSize = 10 } = query
  let rows = SUPPLIERS.slice()
  if (keyword.trim()) {
    const k = keyword.trim()
    rows = rows.filter((s) => s.supplierName.includes(k) || s.creditCode.includes(k))
  }
  if (riskLevel) rows = rows.filter((s) => s.riskLevel === riskLevel)
  if (qualificationStatus) rows = rows.filter((s) => s.qualificationStatus === qualificationStatus)
  if (supplierStatus) rows = rows.filter((s) => s.supplierStatus === supplierStatus)

  const total = rows.length
  const start = (page - 1) * pageSize
  const list = rows.slice(start, start + pageSize)
  return delay({ list, total })
}

/** 按 id 查询单个供应商（详情/资质页用） */
export function fetchSupplierById(id: string): Promise<Supplier | undefined> {
  return delay(SUPPLIERS.find((s) => s.id === id))
}

/** 新增供应商：做名称/信用代码唯一性校验，成功返回新建对象（伪 API） */
export function createSupplier(payload: SupplierCreatePayload): Promise<Supplier> {
  const dupName = SUPPLIERS.some((s) => s.supplierName === payload.supplierName)
  if (dupName) return Promise.reject(new Error('供应商名称已存在'))
  const dupCode = SUPPLIERS.some((s) => s.creditCode === payload.creditCode)
  if (dupCode) return Promise.reject(new Error('统一社会信用代码已存在'))

  const id = String(nextId++)
  const supplier: Supplier = {
    id,
    supplierCode: 'SUP-' + id.padStart(4, '0'),
    ...payload,
    supplierStatus: 'ACTIVE',
    // 新供应商默认中风险、待完善评分（真实评分由后端算法生成）
    riskLevel: 'MEDIUM',
    riskScore: 70,
    qualificationStatus: 'PENDING',
    factorQualification: 70,
    factorPerformance: 70,
    factorContract: 70,
    riskBasis: '新建供应商，尚未完成首次风险评估，默认列为中风险待评估。',
    qualifications: [],
    performances: [],
    contracts: []
  }
  SUPPLIERS.unshift(supplier)
  return delay(supplier)
}

/** 切换供应商账号状态（冻结/解冻，演示用，直接改内存数据） */
export function toggleSupplierStatus(id: string, status: SupplierStatus): Promise<void> {
  const s = SUPPLIERS.find((x) => x.id === id)
  if (s) s.supplierStatus = status
  return delay(undefined)
}
