<template>
  <div v-loading="loading" class="contract-detail">
    <template v-if="contract">
      <div class="page-head">
        <div>
          <div class="crumb">合同中心 / 合同详情</div>
          <h1 class="title">{{ contract.contractName }}</h1>
          <div class="meta-line">
            <span>{{ contract.contractNo }}</span>
            <span>签订日期 {{ contract.signingDate || '-' }}</span>
            <el-tag :type="reviewTagType(contract)" round effect="light">{{ reviewLabel(contract) }}</el-tag>
          </div>
        </div>
        <div class="head-actions">
          <el-button plain @click="goBack">返回列表</el-button>
          <el-button v-if="canReviewContract" type="primary" plain :loading="reviewSubmitting" @click="handleTriggerReview">
            {{ contract.reviewStatus === 'PENDING' ? '触发 AI 审查' : '重新审查' }}
          </el-button>
          <el-button
            v-if="canReviewContract"
            type="primary"
            :disabled="contract.reviewStatus === 'APPROVED' || !contract.reviewSummary.id"
            :loading="reviewSubmitting"
            @click="handleConfirmReview"
          >
            人工复核确认
          </el-button>
        </div>
      </div>

      <el-row :gutter="24">
        <el-col :xs="24" :lg="13">
          <el-card shadow="never" class="block">
            <template #header><span class="block-title">合同基础信息</span></template>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="合同名称">{{ contract.contractName }}</el-descriptions-item>
              <el-descriptions-item label="合同编号">{{ contract.contractNo }}</el-descriptions-item>
              <el-descriptions-item label="合同类型">{{ contract.contractType }}</el-descriptions-item>
              <el-descriptions-item label="合同金额">{{ formatAmount(contract.contractAmount) }}</el-descriptions-item>
              <el-descriptions-item label="生效日期">{{ contract.effectiveDate || '-' }}</el-descriptions-item>
              <el-descriptions-item label="到期日期">{{ contract.expiryDate || '-' }}</el-descriptions-item>
              <el-descriptions-item label="合同状态">
                <el-tag :type="contractStatusType(contract.contractStatus)" round effect="light">
                  {{ contractStatusText(contract.contractStatus) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="审查状态">
                <el-tag round effect="light">{{ reviewStatusText(contract.reviewStatus) }}</el-tag>
              </el-descriptions-item>
            </el-descriptions>
          </el-card>

          <el-card shadow="never" class="block">
            <template #header><span class="block-title">合同正文预览</span></template>
            <div class="preview-box">
              <p class="preview-text">{{ contract.fullTextPreview || '暂无合同正文预览，请先上传并解析文件。' }}</p>
              <el-link v-if="contract.fileUrl" :href="contract.fileUrl" target="_blank" type="primary">查看合同文件</el-link>
            </div>
          </el-card>

          <el-alert
            v-for="alert in contractAlerts"
            :key="alert.id"
            :title="alert.title"
            :description="alert.message"
            :type="alert.level"
            show-icon
            :closable="false"
            class="contract-alert"
          />

          <el-card shadow="never" class="block">
            <template #header>
              <div class="fulfillment-header">
                <span class="block-title">合同履约跟踪</span>
                <el-button v-if="canEditContract" type="primary" plain size="small" @click="openCreateDialog">新增履约节点</el-button>
              </div>
            </template>

            <div class="fulfillment-metrics">
              <div class="metric-card">
                <div class="metric-label">节点总数</div>
                <div class="metric-value">{{ contract.fulfillmentRecords.length }}</div>
              </div>
              <div class="metric-card">
                <div class="metric-label">已完成</div>
                <div class="metric-value metric-success">{{ completedCount }}</div>
              </div>
              <div class="metric-card">
                <div class="metric-label">已延期</div>
                <div class="metric-value metric-danger">{{ delayedCount }}</div>
              </div>
              <div class="metric-card">
                <div class="metric-label">当前进度</div>
                <div class="metric-value">{{ fulfillmentProgress }}</div>
              </div>
            </div>

            <el-timeline v-if="contract.fulfillmentRecords.length">
              <el-timeline-item
                v-for="item in contract.fulfillmentRecords"
                :key="item.id"
                :type="timelineType(item.fulfillmentStatus)"
                :timestamp="timelineTimestamp(item)"
              >
                <div class="timeline-head">
                  <div class="timeline-title-row">
                    <div class="timeline-title">{{ fulfillmentStatusText(item.fulfillmentStatus) }}</div>
                    <el-tag :type="fulfillmentTagType(item.fulfillmentStatus)" round effect="light">
                      {{ fulfillmentStatusText(item.fulfillmentStatus) }}
                    </el-tag>
                  </div>
                  <div v-if="canEditContract" class="timeline-actions">
                    <el-button link type="primary" @click="openEditDialog(item)">编辑</el-button>
                    <el-popconfirm title="确认删除该履约节点吗？" @confirm="handleDelete(item.id)">
                      <template #reference>
                        <el-button link type="danger">删除</el-button>
                      </template>
                    </el-popconfirm>
                  </div>
                </div>
                <div class="timeline-text">{{ item.fulfillmentRemark || '暂无履约备注' }}</div>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else description="暂无履约记录" />
          </el-card>
        </el-col>

        <el-col :xs="24" :lg="11">
          <el-card shadow="never" class="block ai-block">
            <template #header><span class="block-title">AI 审查报告</span></template>
            <div class="summary-line">
              <el-tag :type="summaryTagType(contract)" round effect="light">
                {{ summaryTagText(contract) }}
              </el-tag>
              <span>{{ contract.reviewSummary.reviewedAt || '待生成' }}</span>
              <span>{{ contract.reviewSummary.reviewer || '待审查' }}</span>
            </div>
            <p class="summary-text">{{ contract.reviewSummary.conclusion }}</p>

            <div class="risk-list">
              <el-card
                v-for="item in sortedRiskItems"
                :key="item.id"
                shadow="never"
                class="risk-card"
                :class="`risk-${item.level.toLowerCase()}`"
              >
                <div class="risk-head">
                  <el-tag :type="riskTagType(item.level)" round effect="light">{{ riskText(item.level) }}</el-tag>
                  <span class="risk-type">{{ item.type }}</span>
                </div>
                <div class="risk-title">{{ item.title }}</div>
                <p class="risk-desc">{{ item.description }}</p>
                <div class="risk-suggestion">建议：{{ item.suggestion }}</div>
              </el-card>
            </div>
          </el-card>

          <el-card shadow="never" class="block">
            <template #header><span class="block-title">关联供应商信息</span></template>
            <div class="supplier-panel">
              <div class="supplier-name">{{ contract.supplier.supplierName }}</div>
              <div class="supplier-line">供应商编号：{{ contract.supplier.supplierCode }}</div>
              <div class="supplier-line">联系人：{{ contract.supplier.contactPerson }}</div>
              <div class="supplier-line">联系电话：{{ contract.supplier.contactPhone }}</div>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </template>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑履约节点' : '新增履约节点'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="履约状态" prop="fulfillmentStatus">
          <el-select v-model="form.fulfillmentStatus" placeholder="请选择履约状态" style="width: 100%">
            <el-option label="未开始" value="NOT_STARTED" />
            <el-option label="进行中" value="IN_PROGRESS" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="已延期" value="DELAYED" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划日期" prop="plannedDate">
          <el-date-picker v-model="form.plannedDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="实际日期">
          <el-date-picker v-model="form.actualDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" clearable />
        </el-form-item>
        <el-form-item label="履约备注">
          <el-input v-model="form.fulfillmentRemark" type="textarea" :rows="4" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { usePermissionSync } from '@/composables/usePermissionSync'
import {
  confirmReview,
  createContractFulfillment,
  deleteContractFulfillment,
  fetchContractById,
  parseContract,
  getContractReviewResult,
  updateContractFulfillment,
  type ContractFulfillmentNode,
  type ContractFulfillmentPayload,
  type ContractRecord,
  type ContractRiskLevel,
  type ContractStatus,
  type ReviewStatus
} from '@/api/contractService'

type ContractAlert = {
  id: string
  level: 'error' | 'warning' | 'info'
  title: string
  message: string
}

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const reviewSubmitting = ref(false)
const dialogVisible = ref(false)
const editingId = ref('')
const formRef = ref<FormInstance>()
const contract = ref<ContractRecord>()

const form = reactive<ContractFulfillmentPayload>({
  contractId: '',
  fulfillmentStatus: 'NOT_STARTED',
  plannedDate: '',
  actualDate: '',
  fulfillmentRemark: ''
})

const rules: FormRules<ContractFulfillmentPayload> = {
  fulfillmentStatus: [{ required: true, message: '请选择履约状态', trigger: 'change' }],
  plannedDate: [{ required: true, message: '请选择计划日期', trigger: 'change' }]
}

const completedCount = computed(() => contract.value?.fulfillmentRecords.filter((item) => item.fulfillmentStatus === 'COMPLETED').length ?? 0)
const delayedCount = computed(() => contract.value?.fulfillmentRecords.filter((item) => item.fulfillmentStatus === 'DELAYED').length ?? 0)
const fulfillmentProgress = computed(() => {
  const total = contract.value?.fulfillmentRecords.length ?? 0
  if (!total) return '0%'
  return `${Math.round((completedCount.value / total) * 100)}%`
})
const contractAlerts = computed<ContractAlert[]>(() => {
  if (!contract.value) return []

  const alerts: ContractAlert[] = [...(contract.value.alerts ?? [])]
  const today = new Date()
  today.setHours(0, 0, 0, 0)

  if (contract.value.expiryDate) {
    const expiry = new Date(contract.value.expiryDate)
    expiry.setHours(0, 0, 0, 0)
    const diffDays = Math.round((expiry.getTime() - today.getTime()) / (1000 * 60 * 60 * 24))

    if (diffDays < 0) {
      alerts.push({
        id: `${contract.value.id}-expired`,
        level: 'error',
        title: '合同已到期',
        message: `该合同已于 ${contract.value.expiryDate} 到期，请尽快确认续签、终止或收尾处理。`
      })
    } else if (diffDays <= 30) {
      alerts.push({
        id: `${contract.value.id}-expiring`,
        level: 'warning',
        title: '合同即将到期',
        message: `该合同将在 ${diffDays} 天后到期，建议提前跟进履约完成情况和续签安排。`
      })
    }
  }

  const hasDelayed = contract.value.fulfillmentRecords.some((item) => item.fulfillmentStatus === 'DELAYED')
  const hasOverdue = contract.value.fulfillmentRecords.some((item) => {
    if (!item.plannedDate || item.fulfillmentStatus === 'COMPLETED') return false
    const planned = new Date(item.plannedDate)
    planned.setHours(0, 0, 0, 0)
    return planned.getTime() < today.getTime()
  })

  if (hasDelayed || hasOverdue) {
    alerts.push({
      id: `${contract.value.id}-fulfillment-risk`,
      level: 'error',
      title: '存在履约异常',
      message: hasDelayed
        ? '当前存在已标记为延期的履约节点，建议尽快跟进原因和整改安排。'
        : '当前存在超过计划日期但尚未完成的履约节点，建议尽快处理。'
    })
  }

  return alerts.filter((item, index, arr) => arr.findIndex((x) => x.id === item.id) === index)
})

const sortedRiskItems = computed(() => {
  const order: Record<ContractRiskLevel, number> = { HIGH: 0, MEDIUM: 1, LOW: 2, INFO: 3 }
  return [...(contract.value?.reviewSummary.items ?? [])].sort((a, b) => order[a.level] - order[b.level])
})
const isSupplier = computed(() => userStore.isSupplier)
const canReviewContract = computed(() => userStore.hasPermission('contract:review'))
const canEditContract = computed(() => userStore.hasPermission('contract:edit'))

usePermissionSync(['contract:view'], '/contract')

async function load() {
  loading.value = true
  try {
    contract.value = await fetchContractById(String(route.params.id))
  } finally {
    loading.value = false
  }
}

function goBack() {
  if (isSupplier.value) {
    router.push('/portal')
    return
  }
  router.push('/contract')
}

async function handleTriggerReview() {
  if (!contract.value) return

  reviewSubmitting.value = true
  try {
    const contractId = contract.value.id
    const submitted = await parseContract(contractId, contract.value.fullTextPreview || contract.value.contractName)
    // 后端异步审查：返回「审查中」，轮询最终结果；mock 模式直接是完整结果
    if (submitted.reviewStatus === 'REVIEWING') {
      const final = await pollReviewResult(contractId)
      if (final.reviewStatus === 'REVIEW_FAILED') {
        ElMessage.error('AI 审查失败，请重新触发')
      } else {
        ElMessage.success('AI 审查已完成，报告已刷新')
      }
    } else {
      ElMessage.success('AI 审查已完成，报告已刷新')
    }
    await load()
  } catch (error) {
    ElMessage.error((error as Error).message || 'AI 审查失败')
  } finally {
    reviewSubmitting.value = false
  }
}

/** 轮询审查结果，最多约 30 秒（15 次 × 2s），直到状态不再是「审查中」 */
async function pollReviewResult(contractId: string) {
  const maxAttempts = 15
  const intervalMs = 2000
  let last = await getContractReviewResult(contractId)
  for (let i = 0; i < maxAttempts; i++) {
    if (last.reviewStatus !== 'REVIEWING') return last
    await new Promise((r) => setTimeout(r, intervalMs))
    last = await getContractReviewResult(contractId)
  }
  return last
}

async function handleConfirmReview() {
  if (!contract.value || !contract.value.reviewSummary.id) return

  try {
    await ElMessageBox.confirm('确认将当前 AI 审查结果标记为人工复核已确认吗？', '人工复核确认', {
      type: 'warning',
      confirmButtonText: '确认',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }

  reviewSubmitting.value = true
  try {
    await confirmReview(contract.value.reviewSummary.id, {
      contractId: contract.value.id,
      reviewType: 'MANUAL',
      reviewStatus: 'APPROVED',
      riskLevel: contract.value.reviewStatus === 'MANUAL_REVIEW' ? undefined : contract.value.reviewSummary.overallLevel,
      reviewSummary: `${contract.value.reviewSummary.conclusion}（人工复核已确认）`,
      riskPoints: JSON.stringify(contract.value.reviewSummary.items),
      reviewedTime: new Date().toISOString().slice(0, 19)
    })
    ElMessage.success('人工复核已确认')
    await load()
  } catch (error) {
    ElMessage.error((error as Error).message || '人工复核确认失败')
  } finally {
    reviewSubmitting.value = false
  }
}

function resetForm() {
  form.contractId = contract.value?.id ?? ''
  form.fulfillmentStatus = 'NOT_STARTED'
  form.plannedDate = ''
  form.actualDate = ''
  form.fulfillmentRemark = ''
  editingId.value = ''
}

function openCreateDialog() {
  resetForm()
  dialogVisible.value = true
}

function openEditDialog(item: ContractFulfillmentNode) {
  resetForm()
  editingId.value = item.id
  form.fulfillmentStatus = item.fulfillmentStatus
  form.plannedDate = item.plannedDate
  form.actualDate = item.actualDate
  form.fulfillmentRemark = item.fulfillmentRemark
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!contract.value || !formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  form.contractId = contract.value.id
  submitting.value = true
  try {
    if (editingId.value) {
      await updateContractFulfillment(editingId.value, form)
      ElMessage.success('履约节点已更新')
    } else {
      await createContractFulfillment(form)
      ElMessage.success('履约节点已新增')
    }
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error((error as Error).message || '履约记录保存失败')
  } finally {
    submitting.value = false
  }
}

async function handleDelete(id: string) {
  if (!contract.value) return
  try {
    await deleteContractFulfillment(id, contract.value.id)
    ElMessage.success('履约节点已删除')
    await load()
  } catch (error) {
    ElMessage.error((error as Error).message || '履约节点删除失败')
  }
}

function formatAmount(value: number) {
  return `¥ ${value.toLocaleString()}`
}

function riskText(level: ContractRiskLevel) {
  return ({
    HIGH: '高风险',
    MEDIUM: '中风险',
    LOW: '低风险',
    INFO: '信息提示'
  } as const)[level]
}

function riskTagType(level: ContractRiskLevel): 'danger' | 'warning' | 'success' | 'info' {
  return ({
    HIGH: 'danger',
    MEDIUM: 'warning',
    LOW: 'success',
    INFO: 'info'
  } as const)[level]
}

function contractStatusText(status: ContractStatus) {
  return ({
    DRAFT: '草稿',
    ACTIVE: '生效中',
    EXPIRED: '已到期',
    TERMINATED: '已终止'
  } as const)[status]
}

function contractStatusType(status: ContractStatus): 'info' | 'success' | 'warning' | 'danger' {
  return ({
    DRAFT: 'info',
    ACTIVE: 'success',
    EXPIRED: 'warning',
    TERMINATED: 'danger'
  } as const)[status]
}

function reviewStatusText(status: ReviewStatus) {
  return ({
    PENDING: '待审查',
    REVIEWING: 'AI 审查中',
    AI_REVIEWED: 'AI 已审查',
    MANUAL_REVIEW: '人工复核中',
    APPROVED: '已确认',
    REVIEW_FAILED: 'AI 审查失败'
  } as const)[status]
}

function reviewLabel(row: ContractRecord) {
  if (row.reviewStatus === 'PENDING') return '待审查'
  if (row.reviewStatus === 'MANUAL_REVIEW') return '人工初筛'
  return riskText(row.reviewSummary.overallLevel)
}

function reviewTagType(row: ContractRecord) {
  if (row.reviewStatus === 'PENDING') return 'info'
  if (row.reviewStatus === 'MANUAL_REVIEW') return 'warning'
  return riskTagType(row.reviewSummary.overallLevel)
}

function summaryTagText(row: ContractRecord) {
  if (row.reviewStatus === 'MANUAL_REVIEW') return '人工初筛'
  return riskText(row.reviewSummary.overallLevel)
}

function summaryTagType(row: ContractRecord): 'danger' | 'warning' | 'success' | 'info' {
  if (row.reviewStatus === 'MANUAL_REVIEW') return 'warning'
  return riskTagType(row.reviewSummary.overallLevel)
}

function fulfillmentStatusText(status: string) {
  return {
    NOT_STARTED: '未开始',
    IN_PROGRESS: '进行中',
    COMPLETED: '已完成',
    DELAYED: '已延期'
  }[status] ?? status
}

function fulfillmentTagType(status: string): 'info' | 'primary' | 'success' | 'danger' {
  const map = {
    NOT_STARTED: 'info',
    IN_PROGRESS: 'primary',
    COMPLETED: 'success',
    DELAYED: 'danger'
  } as const
  return map[status as 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED' | 'DELAYED'] ?? 'info'
}

function timelineType(status: string): 'warning' | 'primary' | 'success' | 'danger' {
  const map = {
    NOT_STARTED: 'warning',
    IN_PROGRESS: 'primary',
    COMPLETED: 'success',
    DELAYED: 'danger'
  } as const
  return map[status as 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED' | 'DELAYED'] ?? 'warning'
}

function timelineTimestamp(item: ContractFulfillmentNode) {
  return `计划：${item.plannedDate || '未设置'} / 实际：${item.actualDate || '待更新'}`
}

onMounted(load)
</script>

<style scoped>
.contract-detail {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.crumb {
  font-size: 13px;
  color: var(--scm-text-secondary);
  margin-bottom: 8px;
}

.title {
  margin: 0 0 10px;
  font-size: 28px;
  line-height: 1.2;
  color: var(--scm-text);
}

.meta-line {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  color: var(--scm-text-secondary);
  font-size: 13px;
}

.head-actions {
  display: flex;
  gap: 12px;
  flex-shrink: 0;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.block {
  margin-bottom: 16px;
}

.contract-alert {
  margin-bottom: 16px;
}

.block-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--scm-text);
}

.fulfillment-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.fulfillment-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 18px;
}

.metric-card {
  padding: 14px 16px;
  border-radius: 8px;
  background: linear-gradient(135deg, #f8fafc, #eef2ff);
  border: 1px solid #e5e7eb;
}

.metric-label {
  font-size: 12px;
  color: var(--scm-text-secondary);
}

.metric-value {
  margin-top: 8px;
  font-size: 24px;
  font-weight: 700;
  color: var(--scm-text);
}

.metric-success {
  color: #059669;
}

.metric-danger {
  color: #dc2626;
}

.preview-box {
  padding: 4px 2px;
}

.preview-text {
  margin: 0 0 14px;
  line-height: 1.9;
  color: var(--scm-text-secondary);
  white-space: pre-wrap;
}

.timeline-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.timeline-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.timeline-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--scm-text);
}

.timeline-actions {
  display: flex;
  gap: 4px;
  flex-shrink: 0;
}

.timeline-text {
  margin-top: 8px;
  line-height: 1.7;
  color: var(--scm-text-secondary);
}

.ai-block {
  border-left: 2px solid var(--scm-ai-purple);
}

.summary-line {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: var(--scm-text-secondary);
  margin-bottom: 12px;
}

.summary-text {
  margin: 0 0 14px;
  line-height: 1.8;
  color: var(--scm-text);
}

.risk-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.risk-card {
  border-left: 3px solid transparent;
}

.risk-high {
  border-left-color: var(--scm-risk-high);
}

.risk-medium {
  border-left-color: var(--scm-risk-medium);
}

.risk-low,
.risk-info {
  border-left-color: var(--scm-risk-low);
}

.risk-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.risk-type {
  font-size: 12px;
  color: var(--scm-text-secondary);
}

.risk-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--scm-text);
  margin-bottom: 8px;
}

.risk-desc {
  margin: 0 0 8px;
  line-height: 1.7;
  color: var(--scm-text-secondary);
  white-space: pre-wrap;
}

.risk-suggestion {
  font-size: 13px;
  color: var(--scm-ai-purple);
  background: rgba(124, 58, 237, 0.08);
  border-radius: 8px;
  padding: 10px 12px;
}

.supplier-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.supplier-name {
  font-size: 18px;
  font-weight: 600;
  color: var(--scm-text);
}

.supplier-line {
  color: var(--scm-text-secondary);
  font-size: 14px;
}

@media (max-width: 992px) {
  .page-head {
    flex-direction: column;
  }

  .head-actions {
    width: 100%;
    justify-content: flex-start;
  }

  .fulfillment-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .timeline-head {
    flex-direction: column;
  }
}
</style>
