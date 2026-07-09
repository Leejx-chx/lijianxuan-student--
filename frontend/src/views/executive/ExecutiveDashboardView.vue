<template>
  <div class="exec-dashboard">
    <div class="page-head">
      <div>
        <h2 class="title">决策看板</h2>
        <p class="subtitle">企业管理者视角 · 供应链与合同风险全局概览（只读）</p>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
    </div>

    <!-- 供应商概览 -->
    <div class="section-label">供应商</div>
    <el-row :gutter="16">
      <el-col :span="8">
        <el-card shadow="never" class="kpi clickable" @click="goSupplierList()">
          <div class="kpi-num">{{ supplierTotal }}</div>
          <div class="kpi-label">供应商总数</div>
          <div class="kpi-sub">点击查看供应商明细</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never" class="kpi danger clickable" @click="goSupplierList({ riskLevel: 'HIGH' })">
          <div class="kpi-num">{{ supplierHigh }}</div>
          <div class="kpi-label">高风险供应商</div>
          <div class="kpi-sub">自动筛选高风险供应商</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never" class="kpi muted clickable" @click="goSupplierList({ supplierStatus: 'FROZEN' })">
          <div class="kpi-num">{{ supplierFrozen }}</div>
          <div class="kpi-label">已冻结账号</div>
          <div class="kpi-sub">自动筛选冻结中的供应商</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 合同概览 -->
    <div class="section-label">合同</div>
    <el-row :gutter="16">
      <el-col :span="6">
        <el-card shadow="never" class="kpi clickable" @click="goContractList()">
          <div class="kpi-num">{{ contractTotal }}</div>
          <div class="kpi-label">合同总数</div>
          <div class="kpi-sub">点击查看合同明细</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="kpi warning clickable" @click="goContractList({ reviewStatus: 'PENDING' })">
          <div class="kpi-num">{{ contractPending }}</div>
          <div class="kpi-label">待审查合同</div>
          <div class="kpi-sub">自动筛选待审查合同</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="kpi danger clickable" @click="goContractList({ riskLevel: 'HIGH' })">
          <div class="kpi-num">{{ contractHigh }}</div>
          <div class="kpi-label">高风险合同</div>
          <div class="kpi-sub">自动筛选高风险合同</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="kpi primary clickable" @click="goContractList({ expiring: '30' })">
          <div class="kpi-num">{{ contractExpiring }}</div>
          <div class="kpi-label">近期到期合同</div>
          <div class="kpi-sub">未来 30 天内到期</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 分布 -->
    <el-row :gutter="16" class="dist-row">
      <el-col :span="12">
        <el-card shadow="never" v-loading="loading">
          <template #header><span class="card-title">供应商风险等级分布</span></template>
          <button
            v-for="item in supplierRiskDist"
            :key="item.key"
            class="bar-row"
            type="button"
            @click="goSupplierList({ riskLevel: item.key })"
          >
            <span class="bar-name">{{ item.name }}</span>
            <div class="bar-track"><div class="bar-fill" :class="item.key" :style="{ width: pct(item.value, supplierTotal) }"></div></div>
            <span class="bar-val">{{ item.value }}</span>
          </button>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never" v-loading="loading">
          <template #header><span class="card-title">合同审查状态分布</span></template>
          <button
            v-for="item in reviewDist"
            :key="item.key"
            class="bar-row"
            type="button"
            @click="goContractList({ reviewStatus: item.key })"
          >
            <span class="bar-name">{{ item.name }}</span>
            <div class="bar-track"><div class="bar-fill" :class="item.key" :style="{ width: pct(item.value, contractTotal) }"></div></div>
            <span class="bar-val">{{ item.value }}</span>
          </button>
        </el-card>
      </el-col>
    </el-row>

    <el-alert
      class="foot-note"
      type="info"
      :closable="false"
      show-icon
      title="企业管理者以查看与决策支持为主，不参与建档、上传、审查等业务操作；自然语言智能搜索将在后续迭代接入。"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { fetchSuppliers, type Supplier } from '@/api/supplierService'
import { fetchContracts, type ContractRecord } from '@/api/contractService'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const suppliers = ref<Supplier[]>([])
const contracts = ref<ContractRecord[]>([])
const CONTRACT_EXPIRING_DAYS = 30

// 演示数据量小，一次取足在前端聚合（不新增后端统计接口，keep-it-simple）
async function load() {
  loading.value = true
  try {
    const [s, c] = await Promise.all([
      fetchSuppliers({ page: 1, pageSize: 1000 }),
      fetchContracts({ page: 1, pageSize: 1000 })
    ])
    suppliers.value = s.list
    contracts.value = c.list
  } finally {
    loading.value = false
  }
}

const supplierTotal = computed(() => suppliers.value.length)
const supplierHigh = computed(() => suppliers.value.filter((s) => s.riskLevel === 'HIGH').length)
const supplierFrozen = computed(() => suppliers.value.filter((s) => s.supplierStatus === 'FROZEN').length)

const contractTotal = computed(() => contracts.value.length)
const contractPending = computed(() => contracts.value.filter((c) => c.reviewStatus === 'PENDING').length)
const contractHigh = computed(() => contracts.value.filter((c) => c.riskLevel === 'HIGH').length)
const contractExpiring = computed(() =>
  contracts.value.filter((c) => isWithinNextDays(c.expiryDate, CONTRACT_EXPIRING_DAYS)).length
)

const supplierRiskDist = computed(() => [
  { key: 'HIGH', name: '高风险', value: suppliers.value.filter((s) => s.riskLevel === 'HIGH').length },
  { key: 'MEDIUM', name: '中风险', value: suppliers.value.filter((s) => s.riskLevel === 'MEDIUM').length },
  { key: 'LOW', name: '低风险', value: suppliers.value.filter((s) => s.riskLevel === 'LOW').length }
])

const reviewDist = computed(() => [
  { key: 'PENDING', name: '待审查', value: contracts.value.filter((c) => c.reviewStatus === 'PENDING').length },
  { key: 'AI_REVIEWED', name: 'AI已审', value: contracts.value.filter((c) => c.reviewStatus === 'AI_REVIEWED').length },
  { key: 'MANUAL_REVIEW', name: '人工复核', value: contracts.value.filter((c) => c.reviewStatus === 'MANUAL_REVIEW').length },
  { key: 'APPROVED', name: '已通过', value: contracts.value.filter((c) => c.reviewStatus === 'APPROVED').length }
])

function pct(value: number, total: number): string {
  if (!total) return '0%'
  return Math.round((value / total) * 100) + '%'
}

function isWithinNextDays(dateText: string, days: number) {
  if (!dateText) return false
  const date = new Date(`${dateText}T00:00:00`)
  if (Number.isNaN(date.getTime())) return false
  const today = new Date()
  const start = new Date(today.getFullYear(), today.getMonth(), today.getDate())
  const end = new Date(start)
  end.setDate(start.getDate() + days)
  return date >= start && date <= end
}

function ensurePageAccess(path: '/supplier' | '/contract') {
  if (userStore.role === 'SUPPLIER') {
    ElMessage.warning('当前用户无权访问该明细页面')
    return false
  }
  if (path === '/supplier' && userStore.role === '') {
    ElMessage.warning('当前用户无权访问该明细页面')
    return false
  }
  return true
}

function goSupplierList(query: Record<string, string> = {}) {
  if (!ensurePageAccess('/supplier')) return
  router.push({ path: '/supplier', query })
}

function goContractList(query: Record<string, string> = {}) {
  if (!ensurePageAccess('/contract')) return
  router.push({ path: '/contract', query })
}

onMounted(load)
</script>

<style scoped>
.exec-dashboard {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.title {
  margin: 0;
  font-size: 20px;
}
.subtitle {
  margin: 4px 0 0;
  color: var(--scm-text-secondary, #909399);
  font-size: 13px;
}
.section-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--scm-text-secondary, #606266);
  margin-top: 4px;
}
.kpi {
  text-align: center;
  padding: 6px 0;
}
.kpi.clickable,
.bar-row {
  cursor: pointer;
}
.kpi.clickable:hover {
  border-color: var(--scm-primary, #409eff);
  box-shadow: 0 8px 24px rgba(64, 158, 255, 0.12);
}
.kpi-num {
  font-size: 30px;
  font-weight: 700;
  color: var(--scm-primary, #409eff);
  line-height: 1.2;
}
.kpi.danger .kpi-num {
  color: #f56c6c;
}
.kpi.warning .kpi-num {
  color: #e6a23c;
}
.kpi.muted .kpi-num {
  color: #909399;
}
.kpi.primary .kpi-num {
  color: #409eff;
}
.kpi-label {
  margin-top: 4px;
  font-size: 13px;
  color: var(--scm-text-secondary, #606266);
}
.kpi-sub {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}
.dist-row {
  margin-top: 6px;
}
.card-title {
  font-weight: 600;
}
.bar-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 10px 0;
  padding: 0;
  border: none;
  background: transparent;
  text-align: left;
  color: inherit;
}
.bar-name {
  width: 64px;
  font-size: 13px;
  color: #606266;
  flex-shrink: 0;
}
.bar-track {
  flex: 1;
  height: 14px;
  background: #f0f2f5;
  border-radius: 7px;
  overflow: hidden;
}
.bar-fill {
  height: 100%;
  border-radius: 7px;
  transition: width 0.3s;
  background: #409eff;
}
.bar-fill.HIGH {
  background: #f56c6c;
}
.bar-fill.MEDIUM {
  background: #e6a23c;
}
.bar-fill.LOW {
  background: #67c23a;
}
.bar-fill.PENDING {
  background: #909399;
}
.bar-fill.AI_REVIEWED {
  background: #409eff;
}
.bar-fill.MANUAL_REVIEW {
  background: #e6a23c;
}
.bar-fill.APPROVED {
  background: #67c23a;
}
.bar-val {
  width: 28px;
  text-align: right;
  font-size: 13px;
  color: #303133;
  flex-shrink: 0;
}
.foot-note {
  margin-top: 6px;
}
</style>
