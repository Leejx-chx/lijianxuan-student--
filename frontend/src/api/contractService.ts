import * as mock from '@/mock/contracts'
import * as real from './contractReal'
import { USE_REAL_API } from './config'

export { USE_REAL_API }

export const fetchContracts = USE_REAL_API ? real.fetchContracts : mock.fetchContracts
export const fetchContractById = USE_REAL_API ? real.fetchContractById : mock.fetchContractById
export const fetchContractSuppliers = USE_REAL_API ? real.fetchContractSuppliers : mock.fetchContractSuppliers
export const fetchSystemConfigState = USE_REAL_API ? real.fetchSystemConfigState : mock.fetchSystemConfigState
export const uploadContractFile = USE_REAL_API ? real.uploadContractFile : mock.uploadContractFile
export const createContract = USE_REAL_API ? real.createContract : mock.createContract
export const parseContract = USE_REAL_API ? real.parseContract : mock.parseContract
// 真实模式才需要轮询审查结果；mock 模式 parseContract 已直接返回完整结果，这里仅占位、不会被调用
export const getContractReviewResult = USE_REAL_API
  ? real.getContractReviewResult
  : (contractId: string) => mock.parseContract(contractId, '')
export const confirmReview = USE_REAL_API ? real.confirmReview : mock.confirmReview
export const createContractFulfillment = USE_REAL_API ? real.createContractFulfillment : mock.createContractFulfillment
export const updateContractFulfillment = USE_REAL_API ? real.updateContractFulfillment : mock.updateContractFulfillment
export const deleteContractFulfillment = USE_REAL_API
  ? (id: string, _contractId?: string) => real.deleteContractFulfillment(id)
  : mock.deleteContractFulfillment

export type {
  ContractRecord,
  ContractQuery,
  ContractCreatePayload,
  ContractFileUploadResult,
  ContractRiskLevel,
  ContractStatus,
  ReviewStatus,
  ContractRiskItem,
  ContractReviewSummary,
  ContractReviewRecord,
  ContractFulfillmentNode,
  ContractFulfillmentPayload
} from '@/mock/contracts'
