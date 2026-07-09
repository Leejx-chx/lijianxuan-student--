/**
 * 资质模块「真实后端」数据层。对接：
 *   GET  /api/suppliers/{id}/qualifications              查询某供应商资质列表
 *   POST /api/suppliers/{id}/qualifications/recognize   上传文件 → AI OCR 识别 → 入库
 *   PUT  /api/suppliers/qualifications/{qid}/audit       人工审核（通过/驳回）
 */
import request from './request'
import type { Qualification, QualificationStatus } from '@/mock/suppliers'

/** 上传识别返回（与前端展示模型一致，另含入库的资质 ID/状态） */
export interface QualRecognizeResult {
  qualificationId?: string
  qualificationStatus?: string
  companyName: string | null
  unifiedSocialCreditCode: string | null
  expiryDate: string | null
  confidence: number | null
  fileName: string | null
  fileType: string | null
  matchSupplierName: boolean | null
  matchCreditCode: boolean | null
  warningStatus: string
  warningMessage: string | null
  manualReviewRequired: boolean
  ocrMode: string | null
}

/**
 * 上传资质文件（multipart）。后端改为异步识别：立即返回 { qualificationId, status: PARSING }，
 * 真正的 OCR 结果由 getQualificationResult 轮询获取。
 */
export function recognizeQualification(supplierId: string, file: File): Promise<QualRecognizeResult> {
  const form = new FormData()
  form.append('file', file)
  return request.post<unknown, QualRecognizeResult>(
    `/suppliers/${supplierId}/qualifications/recognize`,
    form
  )
}

/** 轮询单条资质的识别结果（解析中返回 status=PARSING；失败 PARSE_FAILED；完成则带完整 OCR 字段） */
export function getQualificationResult(qualificationId: string): Promise<QualRecognizeResult> {
  return request.get<unknown, QualRecognizeResult>(
    `/suppliers/qualifications/${qualificationId}/result`
  )
}

/** 人工审核：通过 / 驳回 */
export async function auditQualification(qualificationId: string, pass: boolean, remark?: string): Promise<void> {
  await request.put(`/suppliers/qualifications/${qualificationId}/audit`, { pass, remark })
}

/** 后端资质实体（id 已序列化为字符串；valid_from/valid_to 为 yyyy-MM-dd 字符串） */
interface BackendQualification {
  id: string
  qualificationType?: string
  qualificationName?: string
  certificateNo?: string
  validFrom?: string
  validTo?: string
  qualificationStatus?: string
}

/** 资质状态归一（后端取值与前端一致，未知值兜底为待审核） */
function mapQualStatus(s?: string): QualificationStatus {
  return s === 'VALID' || s === 'EXPIRING' || s === 'EXPIRED' || s === 'PENDING' ? s : 'PENDING'
}

/** 查询某供应商的资质列表，并映射为前端展示模型 */
export async function listQualifications(supplierId: string): Promise<Qualification[]> {
  const rows = await request.get<unknown, BackendQualification[]>(`/suppliers/${supplierId}/qualifications`)
  return (rows ?? []).map((r) => ({
    // id 仅占位、表格不展示，转 number 与 mock 约定一致（雪花 ID 精度对展示无影响）
    id: Number(r.id),
    qualificationType: r.qualificationType ?? '',
    qualificationName: r.qualificationName ?? '',
    certificateNo: r.certificateNo ?? '',
    validFrom: r.validFrom ?? '',
    validTo: r.validTo ?? '',
    qualificationStatus: mapQualStatus(r.qualificationStatus)
  }))
}
