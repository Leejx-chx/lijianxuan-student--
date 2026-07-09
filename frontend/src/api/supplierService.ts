/**
 * 供应商数据源「开关」。
 *
 * 页面统一从这里导入数据函数；通过 `USE_REAL_API` 一处切换：
 *   - false → 走 `@/mock/suppliers`（前端假数据,演示/离线开发用,永远可跑）
 *   - true  → 走 `@/api/supplierReal`（真实后端 `/api/suppliers`,需后端已启动）
 *
 * 两个数据源暴露完全相同的函数签名与返回类型,切换时页面代码无需改动。
 */
import * as mock from '@/mock/suppliers'
import * as real from './supplierReal'
import { USE_REAL_API } from './config'

// 数据源开关统一在 `@/api/config`，登录与供应商共用，避免两处不一致
export { USE_REAL_API }

export const fetchSuppliers = USE_REAL_API ? real.fetchSuppliers : mock.fetchSuppliers
export const fetchSupplierById = USE_REAL_API ? real.fetchSupplierById : mock.fetchSupplierById
export const createSupplier = USE_REAL_API ? real.createSupplier : mock.createSupplier
export const toggleSupplierStatus = USE_REAL_API ? real.toggleSupplierStatus : mock.toggleSupplierStatus

export type { RiskProfile } from './supplierReal'

/**
 * 查询供应商综合风险画像（US-1.3）。
 *   real → 调后端 GET /suppliers/{id}/risk（后端会按真实资质/预警/绩效重算并入库）
 *   mock → 无独立风险接口，返回 null，详情页沿用假数据自带的画像字段
 */
export async function fetchRiskProfile(id: string): Promise<real.RiskProfile | null> {
  if (USE_REAL_API) {
    return real.fetchRiskProfile(id)
  }
  return null
}

// 类型以 mock 模块为单一来源,真实数据层也复用这套类型
export type {
  Supplier,
  SupplierQuery,
  SupplierCreatePayload,
  RiskLevel,
  QualificationStatus,
  SupplierStatus,
  Qualification,
  Performance,
  ContractRef
} from '@/mock/suppliers'
