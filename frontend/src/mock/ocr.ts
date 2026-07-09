/**
 * 资质 OCR 假识别（迭代1前端演示用）。
 *
 * ⚠️ 仅前端模拟，不调用真实 OCR。接真实后端时：
 *    把 recognizeQualification 内部换成 `POST /api/ocr/recognize`（multipart 上传文件），
 *    返回结构保持一致即可（字段名对齐 ai-service `OcrResult`）。
 *
 * 字段对齐 ai-service/app/models/schemas.py 的 OcrResult（驼峰化）：
 *    company_name / unified_social_credit_code / expiry_date / confidence /
 *    match_supplier_name / match_credit_code / warning_status / warning_message /
 *    manual_review_required / ocr_mode。
 */

/** 识别结果状态：有效 / 即将到期 / 已过期 / 需人工复核 */
export type WarningStatus = 'ok' | 'expiring' | 'expired' | 'manual_review_required'

/** OCR 识别结果（对齐后端 OcrResult） */
export interface OcrResult {
  companyName: string | null
  unifiedSocialCreditCode: string | null
  expiryDate: string | null
  confidence: number | null
  fileName: string | null
  fileType: string | null
  /** 与所选供应商名称是否一致（null 表示未提供供应商信息，无法比对） */
  matchSupplierName: boolean | null
  /** 与所选供应商信用代码是否一致 */
  matchCreditCode: boolean | null
  warningStatus: WarningStatus
  warningMessage: string | null
  manualReviewRequired: boolean
  ocrMode: string
}

/** 识别时可传入的供应商信息，用于一致性校验 */
export interface RecognizeOptions {
  supplierName?: string
  supplierCreditCode?: string
  /** 到期预警阈值（天），默认 30 天内到期则预警 */
  warningDays?: number
}

/** 一致性是否明确不通过（null 表示未比对，不算不通过） */
function isMismatch(match: boolean | null): boolean {
  return match === false
}

/** 模拟网络/识别耗时 */
function delay<T>(data: T, ms = 900): Promise<T> {
  return new Promise((resolve) => setTimeout(() => resolve(data), ms))
}

/** 取 N 天后的日期字符串（yyyy-MM-dd） */
function dateAfterDays(days: number): string {
  const d = new Date()
  d.setDate(d.getDate() + days)
  return d.toISOString().slice(0, 10)
}

/**
 * 假识别一张资质图片/PDF。
 *
 * 演示逻辑（不依赖真实文件内容）：
 *  - 识别出的公司名/信用代码默认“等于所选供应商”，以演示一致性校验通过(✓)；
 *    若未选供应商，则用一个示例企业，match 字段返回 null（无法比对）。
 *  - 有效期故意设为 20 天后，触发“即将到期”橙色预警，演示到期提醒。
 *  - 文件类型不支持（非 jpg/png/pdf）时，标记需人工复核。
 */
export function recognizeQualification(file: File, opts: RecognizeOptions = {}): Promise<OcrResult> {
  const { supplierName, supplierCreditCode, warningDays = 30 } = opts

  const lower = file.name.toLowerCase()
  const supported = /\.(jpg|jpeg|png|pdf)$/.test(lower)
  const fileType = lower.split('.').pop() ?? ''

  // 不支持的文件类型：直接返回需人工复核
  if (!supported) {
    return delay({
      companyName: null,
      unifiedSocialCreditCode: null,
      expiryDate: null,
      confidence: null,
      fileName: file.name,
      fileType,
      matchSupplierName: null,
      matchCreditCode: null,
      warningStatus: 'manual_review_required',
      warningMessage: '文件格式不支持（仅支持 jpg/png/pdf），请人工复核。',
      manualReviewRequired: true,
      ocrMode: 'mock'
    })
  }

  // 识别出的企业信息：默认对齐所选供应商（演示一致性校验通过）
  const company = supplierName ?? '示例企业（未关联供应商）'
  const credit = supplierCreditCode ?? '91000000MA0DEMO00X'
  const expiry = dateAfterDays(20) // 20 天后到期 → 触发“即将到期”预警

  // 演示：识别值默认对齐所选供应商，故一致性通过；未关联供应商时为 null（无法比对）
  const matchSupplierName: boolean | null = supplierName ? true : null
  const matchCreditCode: boolean | null = supplierCreditCode ? true : null

  // 到期预警判定
  const daysLeft = 20
  let warningStatus: WarningStatus = 'ok'
  let warningMessage: string | null = '资质在有效期内，未发现近期到期风险。'
  if (daysLeft < 0) {
    warningStatus = 'expired'
    warningMessage = '资质已过期，请要求供应商立即更新。'
  } else if (daysLeft <= warningDays) {
    warningStatus = 'expiring'
    warningMessage = `资质将在 ${daysLeft} 天后到期，建议提前提醒供应商换证。`
  }

  return delay({
    companyName: company,
    unifiedSocialCreditCode: credit,
    expiryDate: expiry,
    confidence: 0.91,
    fileName: file.name,
    fileType,
    matchSupplierName,
    matchCreditCode,
    warningStatus,
    warningMessage,
    // 一致性不通过或即将/已过期时，建议人工复核
    manualReviewRequired: isMismatch(matchSupplierName) || isMismatch(matchCreditCode) || warningStatus !== 'ok',
    ocrMode: 'mock'
  })
}
