<template>
  <div v-loading="loading" class="supplier-detail">
    <template v-if="supplier">
      <!-- 顶部：返回 + 标题 -->
      <div class="page-head">
        <el-button link :icon="ArrowLeft" @click="goBack">返回列表</el-button>
        <h2 class="title">{{ supplier.supplierName }}</h2>
        <el-tag :type="riskTagType(supplier.riskLevel)" round effect="light">{{ riskLabel(supplier.riskLevel) }}</el-tag>
        <el-tag :type="supplier.supplierStatus === 'ACTIVE' ? 'success' : 'info'" round effect="plain" class="status-tag">
          {{ supplier.supplierStatus === 'ACTIVE' ? '启用' : '冻结' }}
        </el-tag>
      </div>

      <el-row :gutter="16">
        <!-- 左：基本工商信息 -->
        <el-col :span="14">
          <el-card shadow="never" class="block">
            <template #header><span class="block-title">基本信息</span></template>
            <el-descriptions :column="2" border label-width="110">
              <el-descriptions-item label="供应商编码">{{ supplier.supplierCode }}</el-descriptions-item>
              <el-descriptions-item label="统一社会信用代码">{{ supplier.creditCode }}</el-descriptions-item>
              <el-descriptions-item label="法定代表人">{{ supplier.legalRepresentative }}</el-descriptions-item>
              <el-descriptions-item label="注册资本">{{ supplier.registeredCapital }} 万元</el-descriptions-item>
              <el-descriptions-item label="联系人">{{ supplier.contactPerson }}</el-descriptions-item>
              <el-descriptions-item label="联系电话">{{ supplier.contactPhone }}</el-descriptions-item>
              <el-descriptions-item label="联系邮箱">{{ supplier.contactEmail }}</el-descriptions-item>
              <el-descriptions-item label="主营产品">{{ supplier.mainProducts }}</el-descriptions-item>
              <el-descriptions-item label="注册地址" :span="2">{{ supplier.address }}</el-descriptions-item>
            </el-descriptions>
          </el-card>
        </el-col>

        <!-- 右：综合风险画像（仪表盘 + 三因子条 + AI 说明）-->
        <el-col :span="10">
          <el-card shadow="never" class="block risk-block">
            <template #header><span class="block-title">综合风险画像</span></template>

            <div class="gauge-wrap">
              <el-progress
                type="dashboard"
                :percentage="supplier.riskScore"
                :color="riskColor(supplier.riskLevel)"
                :width="150"
              >
                <template #default>
                  <div class="gauge-score" :style="{ color: riskColor(supplier.riskLevel) }">{{ supplier.riskScore }}</div>
                  <div class="gauge-label">{{ riskLabel(supplier.riskLevel) }}</div>
                </template>
              </el-progress>
            </div>

            <!-- 三因子条：资质 / 绩效 / 履约（越高越好）-->
            <div class="factors">
              <div class="factor" v-for="f in factors" :key="f.label">
                <span class="factor-label">{{ f.label }}</span>
                <el-progress :percentage="f.value" :color="barColor(f.value)" :stroke-width="10" />
              </div>
            </div>

            <!-- AI 风险原因说明（浅紫底洞察块，UI 规范 5.x）-->
            <div class="ai-basis">
              <el-icon class="ai-icon"><MagicStick /></el-icon>
              <div>
                <div class="ai-title">AI 风险说明</div>
                <p class="ai-text">{{ supplier.riskBasis }}</p>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 下方：四标签页 档案 / 资质 / 绩效 / 合同 -->
      <el-card shadow="never" class="block">
        <el-tabs v-model="activeTab">
          <el-tab-pane label="档案信息" name="profile">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="供应商名称">{{ supplier.supplierName }}</el-descriptions-item>
              <el-descriptions-item label="主营产品">{{ supplier.mainProducts }}</el-descriptions-item>
              <el-descriptions-item label="资质状态">
                <el-tag :type="qualTagType(supplier.qualificationStatus)" round effect="light">{{ qualLabel(supplier.qualificationStatus) }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="账号状态">{{ supplier.supplierStatus === 'ACTIVE' ? '启用' : '冻结' }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>

          <el-tab-pane label="资质文件" name="qualification">
            <el-table :data="supplier.qualifications" stripe>
              <el-table-column prop="qualificationName" label="资质名称" min-width="200" />
              <el-table-column prop="certificateNo" label="证书编号" min-width="180" />
              <el-table-column prop="validFrom" label="生效日期" width="120" />
              <el-table-column prop="validTo" label="到期日期" width="120" />
              <el-table-column label="状态" width="110" align="center">
                <template #default="{ row }">
                  <el-tag :type="qualTagType(row.qualificationStatus)" round effect="light">{{ qualLabel(row.qualificationStatus) }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!supplier.qualifications.length" description="暂无资质记录" />
          </el-tab-pane>

          <el-tab-pane label="绩效记录" name="performance">
            <div style="margin-bottom:12px">
              <el-button v-if="isAdmin" type="primary" @click="openPerformanceDialog">新增评分</el-button>
            </div>
            <el-table :data="performanceRows" stripe>
              <el-table-column prop="evaluationDimension" label="评估维度" width="140" />
              <el-table-column prop="score" label="得分" width="90" align="center" />
              <el-table-column prop="performanceLevel" label="等级" width="100" align="center" />
              <el-table-column prop="evaluationRemark" label="评价说明" min-width="200" show-overflow-tooltip />
              <el-table-column prop="deductionReason" label="扣分原因" min-width="200" show-overflow-tooltip />
              <el-table-column prop="improvementDirection" label="改进方向" min-width="220" show-overflow-tooltip />
              <el-table-column prop="evaluator" label="评估人" width="120" />
              <el-table-column prop="evaluationTime" label="评估时间" width="170" />
            </el-table>
            <el-empty v-if="!performanceRows.length" description="暂无绩效记录" />
          </el-tab-pane>

          <el-tab-pane label="关联合同" name="contract">
            <el-table :data="supplierContracts" stripe>
              <el-table-column prop="contractNo" label="合同编号" width="150" />
              <el-table-column prop="contractName" label="合同名称" min-width="200" />
              <el-table-column label="金额(元)" width="140" align="right">
                <template #default="{ row }">{{ formatContractAmount(row.contractAmount) }}</template>
              </el-table-column>
              <el-table-column label="合同状态" width="110" align="center">
                <template #default="{ row }">{{ contractStatusText(row.contractStatus) }}</template>
              </el-table-column>
              <el-table-column prop="signingDate" label="签订日期" width="120" />
              <el-table-column label="操作" width="90" align="center">
                <template #default="{ row }">
                  <el-button link type="primary" @click="goContract(row.id)">查看</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!supplierContracts.length" description="暂无关联合同" />
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </template>

    <el-empty v-else-if="!loading" description="未找到该供应商" />
  </div>

    <!-- 新增评分弹窗（仅管理员） -->
    <el-dialog v-model="perfDialogVisible" title="新增绩效评分" width="520px" destroy-on-close>
      <el-form :model="perfForm" label-width="100px">
        <el-form-item label="评估维度" required>
          <el-input v-model="perfForm.evaluationDimension" placeholder="如：交付准时率" maxlength="64" />
        </el-form-item>
        <el-form-item label="评分" required>
          <el-input-number v-model="perfForm.score" :min="0" :max="100" :precision="1" />
        </el-form-item>
        <el-form-item label="绩效等级" required>
          <el-select v-model="perfForm.performanceLevel" placeholder="请选择" style="width:100%">
            <el-option label="A" value="A" />
            <el-option label="B" value="B" />
            <el-option label="C" value="C" />
            <el-option label="待改进" value="待改进" />
          </el-select>
        </el-form-item>
        <el-form-item label="扣分原因">
          <el-input v-model="perfForm.deductionReason" type="textarea" :rows="2" placeholder="选填" maxlength="512" />
        </el-form-item>
        <el-form-item label="改进方向">
          <el-input v-model="perfForm.improvementDirection" type="textarea" :rows="2" placeholder="选填，留空则自动生成" maxlength="512" />
        </el-form-item>
        <el-form-item label="评估人">
          <el-input v-model="perfForm.evaluator" placeholder="选填" maxlength="64" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="perfDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="perfSubmitting" @click="submitPerformance">确定</el-button>
      </template>
    </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, MagicStick } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { usePermissionSync } from '@/composables/usePermissionSync'
import {
  fetchSupplierById,
  fetchRiskProfile,
  type Supplier,
  type RiskLevel,
  type QualificationStatus
} from '@/api/supplierService'
import { listQualifications } from '@/api/qualificationService'
import { fetchSupplierPerformances, createPerformance, type SupplierPerformanceRecord } from '@/api/performanceService'
import { fetchContracts, type ContractRecord, type ContractStatus } from '@/api/contractService'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const supplier = ref<Supplier>()
const performanceRows = ref<SupplierPerformanceRecord[]>([])
const supplierContracts = ref<ContractRecord[]>([])
const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

// --- 新增评分弹窗 ---
const perfDialogVisible = ref(false)
const perfSubmitting = ref(false)
const perfForm = ref({
  evaluationDimension: '',
  score: 80,
  performanceLevel: 'B',
  deductionReason: '',
  improvementDirection: '',
  evaluator: ''
})
function openPerformanceDialog() {
  perfForm.value = {
    evaluationDimension: '',
    score: 80,
    performanceLevel: 'B',
    deductionReason: '',
    improvementDirection: '',
    evaluator: ''
  }
  perfDialogVisible.value = true
}
async function submitPerformance() {
  if (!perfForm.value.evaluationDimension.trim()) {
    ElMessage.warning('请填写评估维度')
    return
  }
  if (!perfForm.value.performanceLevel) {
    ElMessage.warning('请选择绩效等级')
    return
  }
  perfSubmitting.value = true
  try {
    await createPerformance({
      supplierId: String(route.params.id),
      score: perfForm.value.score,
      performanceLevel: perfForm.value.performanceLevel,
      evaluationDimension: perfForm.value.evaluationDimension.trim(),
      deductionReason: perfForm.value.deductionReason.trim() || undefined,
      improvementDirection: perfForm.value.improvementDirection.trim() || undefined,
      evaluator: perfForm.value.evaluator.trim() || undefined,
      evaluationTime: new Date().toISOString()
    })
    ElMessage.success('评分已新增')
    perfDialogVisible.value = false
    performanceRows.value = await fetchSupplierPerformances(String(route.params.id))
  } catch {
    ElMessage.error('新增失败')
  } finally {
    perfSubmitting.value = false
  }
}

const activeTab = ref('profile')

usePermissionSync(['supplier:view'], '/supplier')

// 三因子条数据（资质 / 绩效 / 履约，对齐风险评估三个快照维度）
const factors = computed(() => {
  const s = supplier.value
  if (!s) return []
  return [
    { label: '资质', value: s.factorQualification },
    { label: '绩效', value: s.factorPerformance },
    { label: '履约', value: s.factorContract }
  ]
})

// —— 颜色 / 文案（风险三色严格按 UI 规范 2.2）——
function riskLabel(level: RiskLevel) {
  return { HIGH: '高风险', MEDIUM: '中风险', LOW: '低风险' }[level]
}
function riskTagType(level: RiskLevel): 'danger' | 'warning' | 'success' {
  return ({ HIGH: 'danger', MEDIUM: 'warning', LOW: 'success' } as const)[level]
}
function riskColor(level: RiskLevel) {
  return { HIGH: '#EF4444', MEDIUM: '#F59E0B', LOW: '#10B981' }[level]
}
/** 因子条颜色按分值高低取三色（越高越绿） */
function barColor(value: number) {
  if (value >= 80) return '#10B981'
  if (value >= 60) return '#F59E0B'
  return '#EF4444'
}
function qualLabel(s: QualificationStatus) {
  return { VALID: '有效', EXPIRING: '即将过期', EXPIRED: '已过期', PENDING: '待审核' }[s]
}
function qualTagType(s: QualificationStatus): 'success' | 'warning' | 'danger' | 'info' {
  return ({ VALID: 'success', EXPIRING: 'warning', EXPIRED: 'danger', PENDING: 'info' } as const)[s]
}

function goBack() {
  router.push('/supplier')
}

function goContract(id: string) {
  router.push(`/contract/${id}`)
}

function formatContractAmount(value: number) {
  return value.toLocaleString()
}

function contractStatusText(status: ContractStatus) {
  return {
    DRAFT: '草稿',
    ACTIVE: '生效中',
    EXPIRED: '已到期',
    TERMINATED: '已终止'
  }[status]
}

/** 由资质列表派生概览资质状态（取最严重：已过期 > 即将过期 > 待审核 > 有效） */
function deriveQualStatus(list: { qualificationStatus: QualificationStatus }[]): QualificationStatus {
  if (list.some((q) => q.qualificationStatus === 'EXPIRED')) return 'EXPIRED'
  if (list.some((q) => q.qualificationStatus === 'EXPIRING')) return 'EXPIRING'
  if (list.some((q) => q.qualificationStatus === 'PENDING')) return 'PENDING'
  return 'VALID'
}

onMounted(async () => {
  loading.value = true
  try {
    const s = await fetchSupplierById(String(route.params.id))
    if (s) {
      // 资质明细单独走资质接口拉真实数据（详情接口暂不含资质子表）
      const quals = await listQualifications(s.id)
      if (quals.length) {
        s.qualifications = quals
        s.qualificationStatus = deriveQualStatus(quals)
      }
      performanceRows.value = await fetchSupplierPerformances(s.id)
      supplierContracts.value = (await fetchContracts({ supplierId: s.id, page: 1, pageSize: 50 })).list
      // 综合风险画像走风险接口（后端按真实资质/预警/绩效重算评分与三因子）
      const risk = await fetchRiskProfile(s.id)
      if (risk) {
        s.riskScore = risk.riskScore
        s.riskLevel = risk.riskLevel
        s.factorQualification = risk.factorQualification
        s.factorPerformance = risk.factorPerformance
        s.factorContract = risk.factorContract
        s.qualificationStatus = risk.qualificationStatus
        s.riskBasis = risk.riskBasis
      }
    }
    supplier.value = s
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.supplier-detail {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.page-head {
  display: flex;
  align-items: center;
  gap: 12px;
}
.title {
  margin: 0;
  font-size: 20px;
}
.status-tag {
  margin-left: -4px;
}
.block-title {
  font-weight: 600;
}
.risk-block :deep(.el-card__body) {
  display: flex;
  flex-direction: column;
  align-items: stretch;
}
.gauge-wrap {
  display: flex;
  justify-content: center;
  padding: 8px 0 16px;
}
.gauge-score {
  font-size: 30px;
  font-weight: 700;
  line-height: 1;
}
.gauge-label {
  margin-top: 6px;
  font-size: 13px;
  color: var(--scm-text-secondary);
}
.factors {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.factor {
  display: flex;
  align-items: center;
  gap: 12px;
}
.factor-label {
  width: 32px;
  flex-shrink: 0;
  font-size: 13px;
  color: var(--scm-text-secondary);
}
.factor :deep(.el-progress) {
  flex: 1;
}
.ai-basis {
  display: flex;
  gap: 10px;
  margin-top: 18px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #f5f3ff;
  border: 1px solid #e9e5ff;
}
.ai-icon {
  color: var(--scm-ai-purple, #7c3aed);
  font-size: 18px;
  margin-top: 2px;
}
.ai-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--scm-ai-purple, #7c3aed);
  margin-bottom: 4px;
}
.ai-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--scm-text, #1f2937);
}
</style>
