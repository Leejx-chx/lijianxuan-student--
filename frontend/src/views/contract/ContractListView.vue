<template>
  <div class="contract-list">
    <div v-if="isSupplier" class="page-actions">
      <el-button plain @click="goPortal">返回工作台</el-button>
    </div>

    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="合同名称">
          <el-input
            v-model="query.keyword"
            placeholder="合同名称 / 合同编号"
            clearable
            style="width: 220px"
            @keyup.enter="onSearch"
          />
        </el-form-item>
        <el-form-item label="供应商">
          <el-select v-model="query.supplierId" placeholder="全部" clearable style="width: 180px">
            <el-option v-for="item in supplierOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="金额区间">
          <div class="amount-range">
            <el-input-number v-model="query.minAmount" :min="0" :controls="false" placeholder="最低金额" />
            <span class="range-sep">-</span>
            <el-input-number v-model="query.maxAmount" :min="0" :controls="false" placeholder="最高金额" />
          </div>
        </el-form-item>
        <el-form-item label="合同状态">
          <el-select v-model="query.contractStatus" placeholder="全部" clearable style="width: 140px">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="生效中" value="ACTIVE" />
            <el-option label="已到期" value="EXPIRED" />
            <el-option label="已终止" value="TERMINATED" />
          </el-select>
        </el-form-item>
        <el-form-item label="风险结果">
          <el-select v-model="query.riskLevel" placeholder="全部" clearable style="width: 140px">
            <el-option label="高风险" value="HIGH" />
            <el-option label="中风险" value="MEDIUM" />
            <el-option label="低风险" value="LOW" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="onSearch">查询</el-button>
          <el-button @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>

      <div class="filter-side">
        <el-button v-if="canEditContract" type="primary" class="upload-btn" @click="openCreate">上传合同</el-button>
        <el-alert
          v-if="aiManualModeEnabled"
          title="当前已开启人工审核模式，合同上传后将直接进入人工审核流程，业务可继续办理。"
          type="warning"
          :closable="false"
          show-icon
          class="mode-alert"
        />
        <div class="hint-card">
          <div class="hint-title">检索建议</div>
          <div class="hint-text">
            支持按供应商、金额区间、合同名称与风险结果筛选。供应商账号仅能看到与自身档案绑定的合同。
          </div>
        </div>
      </div>
    </el-card>

    <el-row :gutter="24" class="kpi-row">
      <el-col v-for="item in metrics" :key="item.label" :xs="24" :sm="12" :lg="6">
        <el-card class="kpi-card" shadow="never">
          <div class="kpi-bar" :style="{ background: item.color }"></div>
          <div class="kpi-body">
            <div class="kpi-label">{{ item.label }}</div>
            <div class="kpi-value">{{ item.value }}</div>
            <div class="kpi-sub">{{ item.sub }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="table-card" shadow="never">
      <el-table v-loading="loading" :data="rows" stripe>
        <el-table-column prop="contractNo" label="合同编号" width="150" />
        <el-table-column prop="contractName" label="合同名称" min-width="220" show-overflow-tooltip />
        <el-table-column prop="supplierName" label="关联供应商" width="170" />
        <el-table-column label="合同金额" width="140" align="right">
          <template #default="{ row }">{{ formatAmount(row.contractAmount) }}</template>
        </el-table-column>
        <el-table-column prop="signingDate" label="签订日期" width="120" />
        <el-table-column label="合同状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="contractStatusType(row.contractStatus)" round effect="light">
              {{ contractStatusText(row.contractStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审查结果" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="reviewTagType(row)" round effect="light">
              {{ reviewLabel(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row.id)">查看详情</el-button>
            <el-button link type="primary" @click="openDrawer(row)">快速预览</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pager"
        layout="total, prev, pager, next"
        :total="total"
        :current-page="query.page"
        :page-size="query.pageSize"
        @current-change="onPageChange"
      />
    </el-card>

    <el-drawer v-model="drawerVisible" title="合同快速预览" direction="rtl" size="42%">
      <template v-if="drawerData">
        <div class="drawer-section">
          <div class="drawer-title">{{ drawerData.contractName }}</div>
          <div class="drawer-sub">
            <span>{{ drawerData.contractNo }}</span>
            <el-tag :type="reviewTagType(drawerData)" round effect="light">{{ reviewLabel(drawerData) }}</el-tag>
          </div>
        </div>
        <el-card shadow="never" class="drawer-card">
          <template #header><span>合同全文摘要</span></template>
          <p class="drawer-text">{{ drawerData.fullTextPreview }}</p>
        </el-card>
        <el-card shadow="never" class="drawer-card ai-card">
          <template #header><span>AI 审查结论</span></template>
          <p class="drawer-text">{{ drawerData.reviewSummary.conclusion }}</p>
        </el-card>
        <el-card shadow="never" class="drawer-card">
          <template #header><span>关联供应商</span></template>
          <div class="supplier-meta">
            <span>{{ drawerData.supplier.supplierName }}</span>
            <span>{{ drawerData.supplier.contactPerson }} / {{ drawerData.supplier.contactPhone }}</span>
          </div>
        </el-card>
      </template>
    </el-drawer>

    <el-dialog v-model="createVisible" title="上传合同并关联供应商" width="640px">
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="120px">
        <el-form-item label="合同编号" prop="contractNo">
          <el-input v-model="createForm.contractNo" placeholder="例如 CON-2026-100" />
        </el-form-item>
        <el-form-item label="合同名称" prop="contractName">
          <el-input v-model="createForm.contractName" placeholder="请输入合同名称" />
        </el-form-item>
        <el-form-item label="合同类型">
          <el-input v-model="createForm.contractType" placeholder="采购合同 / 服务合同 / 框架合同" />
        </el-form-item>
        <el-form-item label="关联供应商" prop="supplierId">
          <el-select v-model="createForm.supplierId" placeholder="请选择供应商" filterable style="width: 100%">
            <el-option v-for="item in supplierOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="合同金额">
          <el-input-number v-model="createForm.contractAmount" :min="0" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="签订日期">
          <el-date-picker v-model="createForm.signingDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="生效日期">
          <el-date-picker v-model="createForm.effectiveDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="到期日期">
          <el-date-picker v-model="createForm.expiryDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="合同文件">
          <el-upload
            v-model:file-list="uploadFileList"
            class="contract-upload"
            drag
            :auto-upload="false"
            :limit="1"
            :accept="CONTRACT_FILE_ACCEPT"
            :disabled="creating"
            :on-change="onContractFileChange"
            :on-remove="onContractFileRemove"
            :on-exceed="onContractFileExceed"
          >
            <div class="upload-title">选择或拖入合同文件</div>
            <div class="upload-desc">支持 PDF、DOC、DOCX，单个文件不超过 10MB</div>
          </el-upload>
          <div v-if="selectedContractFile" class="selected-file">
            {{ selectedContractFile.name }} · {{ fileSizeText(selectedContractFile.size) }}
          </div>
        </el-form-item>
        <el-form-item label="文件地址">
          <el-input v-model="createForm.fileUrl" disabled placeholder="上传成功后自动生成" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="onCreateSubmit">上传合同</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules, type UploadProps, type UploadUserFile } from 'element-plus'
import { useUserStore } from '@/stores/user'
import {
  createContract,
  fetchContracts,
  fetchContractSuppliers,
  fetchSystemConfigState,
  uploadContractFile,
  type ContractCreatePayload,
  type ContractQuery,
  type ContractRecord,
  type ContractRiskLevel,
  type ContractStatus,
  type ReviewStatus
} from '@/api/contractService'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const loading = ref(false)
const rows = ref<ContractRecord[]>([])
const total = ref(0)
const supplierOptions = ref<Array<{ label: string; value: string }>>([])
const expiringDays = ref<number | null>(null)

const drawerVisible = ref(false)
const drawerData = ref<ContractRecord | null>(null)
const createVisible = ref(false)
const creating = ref(false)
const createFormRef = ref<FormInstance>()
const uploadFileList = ref<UploadUserFile[]>([])
const selectedContractFile = ref<File | null>(null)
const aiManualModeEnabled = ref(false)

const MAX_CONTRACT_FILE_SIZE = 10 * 1024 * 1024
const CONTRACT_FILE_ACCEPT =
  '.pdf,.doc,.docx,application/pdf,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document'
const CONTRACT_FILE_EXTENSIONS = ['pdf', 'doc', 'docx']
const isSupplier = computed(() => userStore.isSupplier)
const canEditContract = computed(() => userStore.hasPermission('contract:edit'))

const query = reactive<Required<ContractQuery>>({
  keyword: '',
  supplierId: '',
  supplierName: '',
  minAmount: null as unknown as number,
  maxAmount: null as unknown as number,
  contractStatus: '',
  reviewStatus: '',
  riskLevel: '',
  page: 1,
  pageSize: 10
})

const createForm = reactive<ContractCreatePayload>({
  contractNo: '',
  contractName: '',
  contractType: '',
  supplierId: '',
  contractAmount: null,
  signingDate: '',
  effectiveDate: '',
  expiryDate: '',
  fileUrl: ''
})

const createRules: FormRules = {
  contractNo: [{ required: true, message: '请输入合同编号', trigger: 'blur' }],
  contractName: [{ required: true, message: '请输入合同名称', trigger: 'blur' }],
  supplierId: [{ required: true, message: '请选择关联供应商', trigger: 'change' }]
}

async function loadSuppliers() {
  supplierOptions.value = await fetchContractSuppliers()
}

async function loadSystemConfigState() {
  try {
    const state = await fetchSystemConfigState()
    aiManualModeEnabled.value = !!state.aiManualModeEnabled
  } catch {
    aiManualModeEnabled.value = false
  }
}

async function load() {
  loading.value = true
  try {
    if (expiringDays.value) {
      const { list } = await fetchContracts({ ...query, page: 1, pageSize: 1000 })
      const filtered = list.filter((item) => isWithinNextDays(item.expiryDate, expiringDays.value as number))
      const start = (query.page - 1) * query.pageSize
      rows.value = filtered.slice(start, start + query.pageSize)
      total.value = filtered.length
      return
    }
    const { list, total: count } = await fetchContracts(query)
    rows.value = list
    total.value = count
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.page = 1
  load()
}

function onReset() {
  query.keyword = ''
  query.supplierId = ''
  query.supplierName = ''
  query.minAmount = null as unknown as number
  query.maxAmount = null as unknown as number
  query.contractStatus = ''
  query.reviewStatus = ''
  query.riskLevel = ''
  expiringDays.value = null
  query.page = 1
  load()
}

function onPageChange(page: number) {
  query.page = page
  load()
}

function goDetail(id: string) {
  router.push(`/contract/${id}`)
}

function goPortal() {
  router.push('/portal')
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

function applyRouteQuery() {
  const supplierId = route.query.supplierId
  const contractStatus = route.query.contractStatus
  const reviewStatus = route.query.reviewStatus
  const riskLevel = route.query.riskLevel
  const expiring = route.query.expiring
  query.supplierId = typeof supplierId === 'string' ? supplierId : ''
  query.contractStatus = typeof contractStatus === 'string' ? (contractStatus as ContractStatus) : ''
  query.reviewStatus = typeof reviewStatus === 'string' ? (reviewStatus as ReviewStatus) : ''
  query.riskLevel =
    typeof riskLevel === 'string' ? (riskLevel as Exclude<ContractRiskLevel, 'INFO'>) : ''
  expiringDays.value = typeof expiring === 'string' && Number(expiring) > 0 ? Number(expiring) : null
  query.page = 1
}

function openDrawer(row: ContractRecord) {
  drawerData.value = row
  drawerVisible.value = true
}

function openCreate() {
  createForm.contractNo = ''
  createForm.contractName = ''
  createForm.contractType = ''
  createForm.supplierId = ''
  createForm.contractAmount = null
  createForm.signingDate = ''
  createForm.effectiveDate = ''
  createForm.expiryDate = ''
  createForm.fileUrl = ''
  uploadFileList.value = []
  selectedContractFile.value = null
  createVisible.value = true
}

function validateContractFile(file: File) {
  const extension = file.name.split('.').pop()?.toLowerCase() ?? ''
  if (!CONTRACT_FILE_EXTENSIONS.includes(extension)) {
    return '合同文件格式不支持，请上传 PDF、DOC、DOCX 文件'
  }
  if (file.size > MAX_CONTRACT_FILE_SIZE) {
    return '合同文件大小不能超过 10MB'
  }
  return ''
}

const onContractFileChange: UploadProps['onChange'] = (uploadFile) => {
  const raw = uploadFile.raw
  if (!raw) return
  const error = validateContractFile(raw)
  if (error) {
    uploadFileList.value = []
    selectedContractFile.value = null
    createForm.fileUrl = ''
    ElMessage.error(error)
    return
  }
  selectedContractFile.value = raw
  createForm.fileUrl = raw.name
}

const onContractFileRemove: UploadProps['onRemove'] = () => {
  selectedContractFile.value = null
  createForm.fileUrl = ''
}

const onContractFileExceed: UploadProps['onExceed'] = () => {
  ElMessage.warning('一次只能上传 1 个合同文件，请先移除当前文件')
}

function fileSizeText(size: number) {
  if (size >= 1024 * 1024) return `${(size / 1024 / 1024).toFixed(1)} MB`
  return `${Math.max(1, Math.round(size / 1024))} KB`
}

async function contractNoExists(contractNo: string) {
  const normalized = contractNo.trim()
  if (!normalized) return false
  const { list } = await fetchContracts({ keyword: normalized, page: 1, pageSize: 20 })
  return list.some((item) => item.contractNo === normalized)
}

async function onCreateSubmit() {
  if (!createFormRef.value) return
  if (!createForm.supplierId) {
    ElMessage.warning('请选择此合同关联的供应商')
    return
  }
  const valid = await createFormRef.value.validate().catch(() => false)
  if (!valid) return
  if (!selectedContractFile.value) {
    ElMessage.warning('请上传合同文件')
    return
  }

  creating.value = true
  try {
    if (await contractNoExists(createForm.contractNo)) {
      ElMessage.error('该合同编号已存在')
      return
    }

    const uploaded = await uploadContractFile(selectedContractFile.value)
    createForm.fileUrl = uploaded.fileUrl
    const created = await createContract({
      ...createForm,
      contractNo: createForm.contractNo.trim(),
      fileUrl: uploaded.fileUrl
    })
    createVisible.value = false
    ElMessage.success(
      uploaded.message || (uploaded.manualModeEnabled ? '当前为人工审核流程，合同已上传，业务可继续办理' : '合同上传成功')
    )
    await load()
    goDetail(created.id)
  } catch (error) {
    ElMessage.error((error as Error).message || '合同创建失败')
  } finally {
    creating.value = false
  }
}

function formatAmount(value: number) {
  return `¥ ${value.toLocaleString()}`
}

function reviewLabel(row: ContractRecord) {
  if (row.reviewStatus === 'PENDING') return '待审查'
  return riskText(row.riskLevel)
}

function reviewTagType(row: ContractRecord): 'danger' | 'warning' | 'success' | 'info' {
  if (row.reviewStatus === 'PENDING') return 'info'
  return riskTagType(row.riskLevel)
}

function riskText(level: ContractRiskLevel): string {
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

function contractStatusText(status: ContractStatus): string {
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

const metrics = computed(() => {
  const totalCount = rows.value.length
  const highRisk = rows.value.filter((item) => item.riskLevel === 'HIGH').length
  const amount = rows.value.reduce((sum, item) => sum + item.contractAmount, 0)
  const active = rows.value.filter((item) => item.contractStatus === 'ACTIVE').length
  return [
    { label: '当前结果数', value: totalCount, sub: '匹配筛选条件的合同数量', color: 'var(--scm-primary)' },
    { label: '高风险合同', value: highRisk, sub: '需要优先复核的合同', color: 'var(--scm-risk-high)' },
    { label: '合同总金额', value: `¥ ${amount.toLocaleString()}`, sub: '当前结果集金额汇总', color: 'var(--scm-ai-purple)' },
    { label: '生效中合同', value: active, sub: '当前处于执行周期的合同', color: 'var(--scm-risk-low)' }
  ]
})

watch(
  () => route.query,
  () => {
    applyRouteQuery()
    load()
  }
)

onMounted(async () => {
  applyRouteQuery()
  await loadSystemConfigState()
  await loadSuppliers()
  await load()
})
</script>

<style scoped>
.contract-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-actions {
  display: flex;
  justify-content: flex-start;
}

.filter-card :deep(.el-card__body) {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

.filter-form {
  flex: 1;
}

.filter-form .el-form-item {
  margin-bottom: 8px;
}

.filter-side {
  width: 280px;
  flex-shrink: 0;
}

.hint-card {
  min-height: 112px;
  padding: 16px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(37, 99, 235, 0.08), rgba(124, 58, 237, 0.12));
  border: 1px solid rgba(124, 58, 237, 0.18);
}

.upload-btn {
  width: 100%;
  margin-bottom: 12px;
}

.mode-alert {
  margin-bottom: 12px;
}

.hint-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--scm-text);
  margin-bottom: 8px;
}

.hint-text {
  font-size: 13px;
  color: var(--scm-text-secondary);
  line-height: 1.7;
}

.amount-range {
  display: flex;
  align-items: center;
  gap: 8px;
}

.amount-range :deep(.el-input-number) {
  width: 138px;
}

.range-sep {
  color: var(--scm-text-secondary);
}

.kpi-row {
  margin: 0 !important;
}

.kpi-card :deep(.el-card__body) {
  display: flex;
  gap: 12px;
  align-items: stretch;
}

.kpi-bar {
  width: 4px;
  border-radius: 999px;
}

.kpi-body {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.kpi-label {
  font-size: 13px;
  color: var(--scm-text-secondary);
}

.kpi-value {
  font-size: 28px;
  font-weight: 700;
  color: var(--scm-text);
}

.kpi-sub {
  font-size: 12px;
  color: var(--scm-placeholder);
}

.pager {
  margin-top: 16px;
  justify-content: flex-end;
}

.drawer-section {
  margin-bottom: 16px;
}

.drawer-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--scm-text);
  margin-bottom: 10px;
}

.drawer-sub {
  display: flex;
  gap: 10px;
  align-items: center;
  font-size: 13px;
  color: var(--scm-text-secondary);
}

.drawer-card + .drawer-card {
  margin-top: 12px;
}

.ai-card {
  border-left: 2px solid var(--scm-ai-purple);
}

.drawer-text {
  margin: 0;
  line-height: 1.8;
  color: var(--scm-text-secondary);
  white-space: pre-wrap;
}

.supplier-meta {
  display: flex;
  flex-direction: column;
  gap: 8px;
  color: var(--scm-text-secondary);
}

@media (max-width: 1200px) {
  .filter-card :deep(.el-card__body) {
    flex-direction: column;
  }

  .filter-side {
    width: 100%;
  }
}
</style>
