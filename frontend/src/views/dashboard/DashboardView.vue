<template>
  <div class="risk-dashboard">
    <div class="page-head">
      <div>
        <h2>系统首页</h2>
        <p class="welcome">欢迎回来，{{ userStore.displayName || userStore.username }}</p>
      </div>
      <div class="head-actions">
        <el-tag v-if="overview?.fromCache" type="warning" round effect="light">最近一次汇总</el-tag>
        <span v-if="overview" class="generated-time">更新时间：{{ overview.generatedAt }}</span>
        <el-button :icon="Refresh" :loading="loading" @click="loadOverview">刷新</el-button>
      </div>
    </div>

    <el-row :gutter="16" class="metric-row">
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="metric-card danger clickable" @click="goHighRiskSuppliers">
          <div class="metric-top">
            <span>高风险供应商</span>
            <el-icon><ArrowRight /></el-icon>
          </div>
          <div class="metric-value">{{ overview?.highRiskSupplierCount ?? 0 }}</div>
          <div class="metric-sub">点击查看已筛选列表</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="metric-card warning clickable" @click="goQualificationWarnings">
          <div class="metric-top">
            <span>待处理资质预警</span>
            <el-icon><Bell /></el-icon>
          </div>
          <div class="metric-value">{{ overview?.pendingQualificationWarningCount ?? 0 }}</div>
          <div class="metric-sub">过期或即将到期资质，点击查看</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="metric-card primary clickable" @click="goExpiringContracts">
          <div class="metric-top">
            <span>近期到期合同</span>
            <el-icon><Calendar /></el-icon>
          </div>
          <div class="metric-value">{{ overview?.expiringContractCount ?? 0 }}</div>
          <div class="metric-sub">未来 30 天内到期</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="metric-card info clickable" @click="goPendingReviews">
          <div class="metric-top">
            <span>待审查合同</span>
            <el-icon><DocumentChecked /></el-icon>
          </div>
          <div class="metric-value">{{ overview?.pendingReviewContractCount ?? 0 }}</div>
          <div class="metric-sub">等待 AI 或人工审查</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="content-row">
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="panel-card" v-loading="loading">
          <template #header>
            <div class="card-head">
              <span>供应商风险等级分布</span>
              <span class="total-text">共 {{ overview?.supplierTotal ?? 0 }} 家</span>
            </div>
          </template>
          <div class="bar-list">
            <button
              v-for="item in overview?.supplierRiskDist ?? []"
              :key="item.key"
              class="bar-row"
              type="button"
              @click="goSuppliersByRisk(item.key)"
            >
              <span class="bar-name">{{ item.name }}</span>
              <span class="bar-track">
                <span class="bar-fill" :class="item.key" :style="{ width: pct(item.value, overview?.supplierTotal ?? 0) }"></span>
              </span>
              <span class="bar-value">{{ item.value }}</span>
            </button>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="panel-card" v-loading="loading">
          <template #header>
            <div class="card-head">
              <span>合同审查状态分布</span>
              <span class="total-text">共 {{ overview?.contractTotal ?? 0 }} 份</span>
            </div>
          </template>
          <div class="bar-list">
            <button
              v-for="item in overview?.reviewStatusDist ?? []"
              :key="item.key"
              class="bar-row"
              type="button"
              @click="goContractsByReview(item.key)"
            >
              <span class="bar-name">{{ item.name }}</span>
              <span class="bar-track">
                <span class="bar-fill" :class="item.key" :style="{ width: pct(item.value, overview?.contractTotal ?? 0) }"></span>
              </span>
              <span class="bar-value">{{ item.value }}</span>
            </button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="content-row">
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="panel-card" v-loading="loading">
          <template #header>
            <div class="card-head">
              <span>待处理资质预警</span>
              <el-button link type="primary" @click="loadOverview">刷新</el-button>
            </div>
          </template>
          <template v-if="qualificationWarnings.length">
            <div v-for="item in qualificationWarnings" :key="item.id" class="warning-item">
              <el-tag :type="item.level" round effect="light">{{ warningTypeText(item.warningType) }}</el-tag>
              <div class="warning-main">
                <div class="warning-content">{{ item.content }}</div>
                <div v-if="item.triggerTime" class="warning-time">{{ item.triggerTime }}</div>
              </div>
            </div>
          </template>
          <el-empty v-else description="暂无预警" />
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="panel-card" v-loading="loading">
          <template #header>
            <div class="card-head">
              <span>风险明细</span>
              <el-button link type="primary" @click="goHighRiskSuppliers">查看供应商</el-button>
            </div>
          </template>
          <div class="detail-grid">
            <div class="detail-block">
              <div class="detail-title">高风险供应商</div>
              <template v-if="highRiskSuppliers.length">
                <button
                  v-for="item in highRiskSuppliers"
                  :key="item.id"
                  class="detail-row"
                  type="button"
                  @click="router.push(`/supplier/${item.id}`)"
                >
                  <span>{{ item.supplierName }}</span>
                  <el-tag type="danger" round effect="light">{{ item.riskScore }} 分</el-tag>
                </button>
              </template>
              <el-empty v-else description="暂无高风险供应商" :image-size="56" />
            </div>
            <div class="detail-block">
              <div class="detail-title">近期到期合同</div>
              <template v-if="expiringContracts.length">
                <button
                  v-for="item in expiringContracts"
                  :key="item.id"
                  class="detail-row"
                  type="button"
                  @click="router.push(`/contract/${item.id}`)"
                >
                  <span>{{ item.contractName }}</span>
                  <span class="date-text">{{ item.expiryDate }}</span>
                </button>
              </template>
              <el-empty v-else description="暂无近期到期合同" :image-size="56" />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowRight, Bell, Calendar, DocumentChecked, Refresh } from '@element-plus/icons-vue'
import {
  fetchSupplyRiskOverview,
  type DashboardContractBrief,
  type DashboardRiskWarning,
  type DashboardSupplierBrief,
  type SupplyRiskOverview
} from '@/api/dashboardService'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const overview = ref<SupplyRiskOverview | null>(null)

const qualificationWarnings = computed<DashboardRiskWarning[]>(() => overview.value?.qualificationWarnings ?? [])
const highRiskSuppliers = computed<DashboardSupplierBrief[]>(() => overview.value?.highRiskSuppliers ?? [])
const expiringContracts = computed<DashboardContractBrief[]>(() => overview.value?.expiringContracts ?? [])

async function loadOverview() {
  loading.value = true
  try {
    overview.value = await fetchSupplyRiskOverview()
    if (overview.value.fromCache) {
      ElMessage.warning('实时数据加载失败，已展示最近一次汇总结果')
    }
  } catch (error) {
    ElMessage.error((error as Error).message || '核心风险概览加载失败')
  } finally {
    loading.value = false
  }
}

function pct(value: number, total: number) {
  if (!total || value <= 0) return '0%'
  return `${Math.max(4, Math.round((value / total) * 100))}%`
}

function goHighRiskSuppliers() {
  goSuppliersByRisk('HIGH')
}

function goSuppliersByRisk(riskLevel: string) {
  router.push({ path: '/supplier', query: { riskLevel } })
}

function goExpiringContracts() {
  router.push({ path: '/contract', query: { expiring: '30' } })
}

function goQualificationWarnings() {
  router.push({ path: '/dashboard/qualification-warnings' })
}

function goPendingReviews() {
  goContractsByReview('PENDING')
}

function goContractsByReview(reviewStatus: string) {
  router.push({ path: '/contract', query: { reviewStatus } })
}

function warningTypeText(type: string) {
  const normalized = type.toUpperCase()
  if (normalized === 'EXPIRED') return '已过期'
  if (normalized === 'EXPIRING') return '即将过期'
  return type || '资质预警'
}

onMounted(loadOverview)
</script>

<style scoped>
.risk-dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

h2 {
  margin: 0;
  font-size: 28px;
  color: var(--scm-text);
}

.welcome {
  color: var(--scm-text-secondary);
  margin: 8px 0 0;
}

.head-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  flex-wrap: wrap;
}

.generated-time,
.total-text,
.date-text {
  color: var(--scm-text-secondary);
  font-size: 12px;
}

.metric-row,
.content-row {
  margin: 0 !important;
}

.metric-card {
  min-height: 142px;
  border-top: 3px solid var(--scm-primary);
}

.metric-card.clickable,
.bar-row,
.detail-row {
  cursor: pointer;
}

.metric-card.danger {
  border-top-color: var(--scm-risk-high);
}

.metric-card.warning {
  border-top-color: var(--scm-risk-medium);
}

.metric-card.primary {
  border-top-color: var(--scm-primary);
}

.metric-card.info {
  border-top-color: var(--scm-ai-cyan);
}

.metric-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: var(--scm-text-secondary);
  font-size: 13px;
}

.metric-value {
  margin-top: 14px;
  font-size: 34px;
  line-height: 1;
  font-weight: 700;
  color: var(--scm-text);
}

.metric-card.danger .metric-value {
  color: var(--scm-risk-high);
}

.metric-card.warning .metric-value {
  color: var(--scm-risk-medium);
}

.metric-card.primary .metric-value {
  color: var(--scm-primary);
}

.metric-card.info .metric-value {
  color: var(--scm-ai-cyan);
}

.metric-sub {
  margin-top: 12px;
  color: var(--scm-placeholder);
  font-size: 12px;
}

.panel-card {
  min-height: 280px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-weight: 600;
}

.bar-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.bar-row {
  width: 100%;
  display: grid;
  grid-template-columns: 78px minmax(120px, 1fr) 40px;
  align-items: center;
  gap: 12px;
  padding: 0;
  border: none;
  background: transparent;
  color: inherit;
  text-align: left;
}

.bar-name {
  color: var(--scm-text-secondary);
  font-size: 13px;
}

.bar-track {
  height: 16px;
  border-radius: 8px;
  background: #eef2f7;
  overflow: hidden;
}

.bar-fill {
  display: block;
  height: 100%;
  border-radius: 8px;
  background: var(--scm-primary);
  transition: width 0.25s ease;
}

.bar-fill.HIGH,
.bar-fill.MANUAL_REVIEW {
  background: var(--scm-risk-high);
}

.bar-fill.MEDIUM,
.bar-fill.PENDING {
  background: var(--scm-risk-medium);
}

.bar-fill.LOW,
.bar-fill.APPROVED {
  background: var(--scm-risk-low);
}

.bar-fill.AI_REVIEWED {
  background: var(--scm-primary);
}

.bar-value {
  text-align: right;
  font-weight: 600;
  color: var(--scm-text);
}

.warning-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid var(--scm-border);
}

.warning-item:last-child {
  border-bottom: none;
}

.warning-main {
  min-width: 0;
}

.warning-content {
  color: var(--scm-text);
  line-height: 1.6;
}

.warning-time {
  margin-top: 4px;
  color: var(--scm-text-secondary);
  font-size: 12px;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.detail-title {
  margin-bottom: 10px;
  color: var(--scm-text-secondary);
  font-size: 13px;
  font-weight: 600;
}

.detail-row {
  width: 100%;
  min-height: 40px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 8px 0;
  border: none;
  border-bottom: 1px solid var(--scm-border);
  background: transparent;
  color: var(--scm-text);
  text-align: left;
}

.detail-row span:first-child {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 900px) {
  .page-head {
    flex-direction: column;
  }

  .head-actions {
    justify-content: flex-start;
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
