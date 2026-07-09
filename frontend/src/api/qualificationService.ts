/**
 * 资质数据源「开关」。与登录/供应商共用 `@/api/config` 的 USE_REAL_API：
 *   - true  → 走真实后端（上传转发 ai-service OCR、入库、审核）
 *   - false → 走前端假 OCR（`@/mock/ocr`，离线/演示用）
 *
 * 两种模式对页面暴露相同的函数签名与返回结构。
 */
import { USE_REAL_API } from './config'
import * as real from './qualificationReal'
import { recognizeQualification as mockRecognize } from '@/mock/ocr'
import type { QualRecognizeResult } from './qualificationReal'
import type { Qualification } from '@/mock/suppliers'

export type { QualRecognizeResult } from './qualificationReal'

/**
 * 查询某供应商的资质列表（详情页“资质文件”标签页用）。
 *   real → 调后端 GET /suppliers/{id}/qualifications
 *   mock → 资质明细已随假供应商一起返回，这里无需再查，返回空数组即可
 */
export async function listQualifications(supplierId: string): Promise<Qualification[]> {
  if (USE_REAL_API) {
    return real.listQualifications(supplierId)
  }
  return []
}

/** 上传识别（real：传给后端，异步返回「解析中」；mock：本地假识别，直接返回完整结果） */
export async function recognizeQualification(
  supplierId: string,
  file: File,
  opts: { supplierName?: string; supplierCreditCode?: string } = {}
): Promise<QualRecognizeResult> {
  if (USE_REAL_API) {
    return real.recognizeQualification(supplierId, file)
  }
  return { ...(await mockRecognize(file, opts)) }
}

/**
 * 轮询单条资质识别结果（仅 real 模式需要：上传是异步的）。
 * mock 模式上传时已直接返回完整结果，不会走到这里。
 */
export async function getQualificationResult(qualificationId: string): Promise<QualRecognizeResult> {
  return real.getQualificationResult(qualificationId)
}

/** 人工审核（real：调后端；mock：无后端，前端直接给提示，无需落库） */
export async function auditQualification(
  qualificationId: string | undefined,
  pass: boolean,
  remark?: string
): Promise<void> {
  if (USE_REAL_API && qualificationId) {
    await real.auditQualification(qualificationId, pass, remark)
  }
}
