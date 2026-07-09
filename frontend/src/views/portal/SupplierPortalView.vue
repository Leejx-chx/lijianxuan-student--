<template>
  <el-container class="portal-shell">
    <el-header class="portal-header">
      <div class="brand">
        <div class="brand-mark">SC</div>
        <div class="brand-copy">
          <div class="brand-title">SmartChain AI</div>
          <div class="brand-subtitle">供应商协同门户</div>
        </div>
      </div>

      <div class="header-actions">
        <div class="user-pill">
          <span class="user-name">{{ userStore.displayName || userStore.username || '供应商用户' }}</span>
          <el-tag size="small" type="success" round effect="light">供应商</el-tag>
        </div>
        <el-button link type="primary" @click="onLogout">退出登录</el-button>
      </div>
    </el-header>

    <el-main class="portal-main" v-loading="loading">
      <section class="hero-card">
        <div class="hero-content">
          <div class="hero-eyebrow">Supplier Workspace</div>
          <h1 class="hero-title">欢迎回来，{{ supplierName }}</h1>
          <p class="hero-desc">
            这里集中展示供应商档案、履约表现、关联合同和近期待办，方便供应商账号在同一页面快速了解合作状态。
          </p>

          <div class="hero-actions">
            <el-button type="primary" @click="goContractCenter">查看我的合同</el-button>
            <el-button plain @click="goQualification">维护资质档案</el-button>
          </div>
        </div>

        <div class="hero-score-card">
          <div class="score-caption">综合风险评分</div>
          <div class="score-value">{{ riskScore }}</div>
          <el-tag :type="riskTagType(riskLevel)" round effect="dark">
            {{ riskLabel(riskLevel) }}
          </el-tag>
          <div class="score-footnote">{{ riskInsight }}</div>
        </div>
      </section>

      <el-row :gutter="24" class="summary-row">
        <el-col :xs="24" :md="8">
          <el-card class="summary-card" shadow="never">
            <template #header>
              <span class="card-title">我的档案</span>
            </template>

            <div class="summary-main">{{ supplierName }}</div>
            <div class="summary-sub">{{ supplierCode || '待补充供应商编码' }}</div>
            <div class="summary-meta">
              <span>联系人：{{ contactPerson || '待补充' }}</span>
              <span>主营产品：{{ mainProducts || '待补充' }}</span>
            </div>

            <el-button link type="primary" @click="goQualification">进入资质与档案</el-button>
          </el-card>
        </el-col>

        <el-col :xs="24" :md="8">
          <el-card class="summary-card summary-card-ai" shadow="never">
            <template #header>
              <span class="card-title">绩效看板</span>
            </template>

            <div class="summary-main">{{ performanceScoreText }}</div>
            <div class="summary-sub">{{ performanceSummary }}</div>
            <div class="summary-meta">
              <span>主要问题：{{ performanceProblem }}</span>
              <span>改进建议：{{ performanceAdvice }}</span>
            </div>

            <el-button link type="primary" @click="scrollToPerformance">查看绩效详情</el-button>
          </el-card>
        </el-col>

        <el-col :xs="24" :md="8">
          <el-card class="summary-card" shadow="never">
            <template #header>
              <span class="card-title">关联合同</span>
            </template>

            <div class="summary-main">{{ contracts.length }} 份</div>
            <div class="summary-sub">仅展示与当前供应商档案关联的合同</div>
            <div class="summary-meta">
              <span>生效中：{{ activeContracts }}</span>
              <span>高风险：{{ highRiskContracts }}</span>
            </div>

            <el-button link type="primary" @click="goContractCenter">查看合同中心</el-button>
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="24">
        <el-col :xs="24" :lg="15">
          <el-card class="portal-card" shadow="never">
            <template #header>
              <div class="card-head">
                <span class="card-title">我的关联合同</span>
                <el-tag size="small" type="info" round effect="light">最近 6 条</el-tag>
              </div>
            </template>

            <el-table v-if="contracts.length" :data="contracts" stripe>
              <el-table-column prop="contractNo" label="合同编号" width="150" />
              <el-table-column prop="contractName" label="合同名称" min-width="220" show-overflow-tooltip />
              <el-table-column label="合同金额" width="140" align="right">
                <template #default="{ row }">
                  {{ formatAmount(row.contractAmount) }}
                </template>
              </el-table-column>
              <el-table-column label="状态" width="110" align="center">
                <template #default="{ row }">
                  <el-tag :type="contractStatusType(row.contractStatus)" round effect="light">
                    {{ contractStatusLabel(row.contractStatus) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="风险结果" width="110" align="center">
                <template #default="{ row }">
                  <el-tag :type="riskTagType(row.riskLevel)" round effect="light">
                    {{ riskLabel(row.riskLevel) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="120">
                <template #default="{ row }">
                  <el-button link type="primary" @click="goContractDetail(row.id)">查看详情</el-button>
                </template>
              </el-table-column>
            </el-table>

            <el-empty
              v-else
              description="当前还没有可查看的关联合同，请联系采购员确认合同是否已绑定到你的供应商档案。"
            />
          </el-card>

          <el-card id="performance-section" class="portal-card" shadow="never">
            <template #header>
              <div class="card-head">
                <span class="card-title">绩效反馈与改进方向</span>
                <el-tag size="small" type="warning" round effect="light">
                  {{ performance?.declinedItems?.length ?? 0 }} 项待关注
                </el-tag>
              </div>
            </template>

            <template v-if="performance">
              <div class="insight-box">
                <div class="insight-title">AI 智能分析</div>
                <p class="insight-text">{{ performance.summary }}</p>
                <p class="insight-text">问题描述：{{ performance.problemDescription || '暂无明显问题' }}</p>
                <p class="insight-text">改进建议：{{ performance.improvementAdvice || '保持当前合作质量' }}</p>
              </div>

              <el-table :data="performance.items" stripe>
                <el-table-column prop="evaluationDimension" label="评估维度" width="160" />
                <el-table-column prop="score" label="得分" width="90" align="center" />
                <el-table-column prop="performanceLevel" label="等级" width="110" align="center" />
                <el-table-column prop="deductionReason" label="扣分原因" min-width="220" show-overflow-tooltip />
                <el-table-column prop="improvementDirection" label="改进方向" min-width="220" show-overflow-tooltip />
              </el-table>
            </template>

            <el-empty v-else description="暂未生成绩效反馈数据。" />
          </el-card>
        </el-col>

        <el-col :xs="24" :lg="9">
          <el-card class="portal-card" shadow="never">
            <template #header>
              <span class="card-title">档案摘要</span>
            </template>

            <el-descriptions :column="1" border>
              <el-descriptions-item label="统一社会信用代码">
                {{ creditCode || '待补充' }}
              </el-descriptions-item>
              <el-descriptions-item label="联系邮箱">
                {{ contactEmail || '待补充' }}
              </el-descriptions-item>
              <el-descriptions-item label="联系电话">
                {{ contactPhone || '待补充' }}
              </el-descriptions-item>
              <el-descriptions-item label="地址">
                {{ address || '待补充' }}
              </el-descriptions-item>
            </el-descriptions>
          </el-card>

          <el-card class="portal-card todo-card" shadow="never">
            <template #header>
              <span class="card-title">待办事项</span>
            </template>

            <div v-for="todo in todos" :key="todo.title" class="todo-item">
              <el-tag :type="todo.type" round effect="light">{{ todo.tag }}</el-tag>
              <div class="todo-body">
                <div class="todo-title">{{ todo.title }}</div>
                <div class="todo-desc">{{ todo.desc }}</div>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </el-main>
  </el-container>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { fetchPortalData, type PortalPerformanceSummary } from '@/api/portalService'
import type { Supplier, RiskLevel } from '@/api/supplierService'
import type { ContractRecord, ContractStatus, ContractRiskLevel } from '@/api/contractService'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const supplier = ref<Supplier | null>(null)
const performance = ref<PortalPerformanceSummary | null>(null)
const contracts = ref<ContractRecord[]>([])

const supplierName = computed(() => supplier.value?.supplierName || userStore.displayName || userStore.username || '供应商')
const supplierCode = computed(() => supplier.value?.supplierCode || '')
const contactPerson = computed(() => supplier.value?.contactPerson || '')
const mainProducts = computed(() => supplier.value?.mainProducts || '')
const creditCode = computed(() => supplier.value?.creditCode || '')
const contactEmail = computed(() => supplier.value?.contactEmail || '')
const contactPhone = computed(() => supplier.value?.contactPhone || '')
const address = computed(() => supplier.value?.address || '')
const riskLevel = computed<RiskLevel>(() => supplier.value?.riskLevel || 'MEDIUM')
const riskScore = computed(() => supplier.value?.riskScore ?? 0)
const riskInsight = computed(() => {
  if (riskLevel.value === 'HIGH') return '建议优先核查风险报告与履约情况'
  if (riskLevel.value === 'LOW') return '当前合作风险整体可控'
  return '建议持续关注资质与履约表现'
})

const performanceScoreText = computed(() => `${performance.value?.performanceScore ?? 0} 分`)
const performanceSummary = computed(() => performance.value?.summary || '暂未生成绩效总结')
const performanceProblem = computed(() => performance.value?.problemDescription || '暂无问题描述')
const performanceAdvice = computed(() => performance.value?.improvementAdvice || '暂无改进建议')
const activeContracts = computed(() => contracts.value.filter((item) => item.contractStatus === 'ACTIVE').length)
const highRiskContracts = computed(() => contracts.value.filter((item) => item.riskLevel === 'HIGH').length)

const todos = computed(() => {
  const list: Array<{ title: string; desc: string; tag: string; type: 'warning' | 'danger' | 'success' | 'info' }> = []

  if (!contracts.value.length) {
    list.push({
      title: '暂无关联合同',
      desc: '如需在门户中查看合同，请让采购员将合同记录绑定到你的供应商档案。',
      tag: '提示',
      type: 'info'
    })
  }

  if (highRiskContracts.value > 0) {
    list.push({
      title: '存在高风险合同',
      desc: `当前有 ${highRiskContracts.value} 份合同被标记为高风险，建议优先查看 AI 审查结果。`,
      tag: '高风险',
      type: 'danger'
    })
  }

  if ((performance.value?.declinedItems?.length ?? 0) > 0) {
    list.push({
      title: '绩效指标存在下滑',
      desc: `当前有 ${performance.value?.declinedItems.length ?? 0} 项绩效指标需要继续改进。`,
      tag: '绩效',
      type: 'warning'
    })
  }

  if (!creditCode.value || !contactPhone.value || !contactEmail.value) {
    list.push({
      title: '档案信息待补充',
      desc: '建议完善统一社会信用代码、联系方式等基础信息，方便后续协同与通知。',
      tag: '档案',
      type: 'info'
    })
  }

  if (!list.length) {
    list.push({
      title: '当前状态良好',
      desc: '暂无紧急待办，可以继续维护资质信息并跟进合同履约。',
      tag: '正常',
      type: 'success'
    })
  }

  return list
})

function riskLabel(level: RiskLevel | ContractRiskLevel) {
  return {
    HIGH: '高风险',
    MEDIUM: '中风险',
    LOW: '低风险',
    INFO: '信息完整'
  }[level]
}

function riskTagType(level: RiskLevel | ContractRiskLevel): 'danger' | 'warning' | 'success' | 'info' {
  return ({
    HIGH: 'danger',
    MEDIUM: 'warning',
    LOW: 'success',
    INFO: 'info'
  } as const)[level]
}

function contractStatusLabel(status: ContractStatus) {
  return {
    DRAFT: '草稿',
    ACTIVE: '生效中',
    EXPIRED: '已到期',
    TERMINATED: '已终止'
  }[status]
}

function contractStatusType(status: ContractStatus): 'info' | 'success' | 'warning' | 'danger' {
  return ({
    DRAFT: 'info',
    ACTIVE: 'success',
    EXPIRED: 'warning',
    TERMINATED: 'danger'
  } as const)[status]
}

function formatAmount(value: number) {
  return `¥ ${Number(value ?? 0).toLocaleString()}`
}

function goContractDetail(id: string) {
  router.push(`/contract/${id}`)
}

function goContractCenter() {
  router.push('/contract')
}

function goQualification() {
  if (supplier.value?.id) {
    router.push(`/supplier/${supplier.value.id}/qualification`)
  }
}

function scrollToPerformance() {
  document.getElementById('performance-section')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function onLogout() {
  userStore.logout()
  router.push('/login')
}

onMounted(async () => {
  if (!userStore.supplierId) return

  loading.value = true
  try {
    const data = await fetchPortalData(userStore.supplierId)
    supplier.value = data.supplier
    performance.value = data.performance
    contracts.value = data.contracts
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.portal-shell {
  min-height: 100vh;
  background:
    radial-gradient(circle at top left, rgba(37, 99, 235, 0.08), transparent 34%),
    radial-gradient(circle at top right, rgba(124, 58, 237, 0.08), transparent 30%),
    var(--scm-bg);
}

.portal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--scm-border);
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-mark {
  width: 40px;
  height: 40px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--scm-gradient);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.brand-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.brand-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--scm-text);
}

.brand-subtitle {
  font-size: 12px;
  color: var(--scm-text-secondary);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-pill {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  border-radius: 999px;
  background: rgba(37, 99, 235, 0.08);
}

.user-name {
  font-size: 14px;
  color: var(--scm-text);
}

.portal-main {
  padding: 24px;
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 24px;
  padding: 28px;
  border-radius: 24px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.96), rgba(244, 247, 255, 0.98));
  border: 1px solid rgba(124, 58, 237, 0.12);
  box-shadow: 0 18px 40px rgba(15, 23, 42, 0.06);
}

.hero-content {
  flex: 1;
}

.hero-eyebrow {
  margin-bottom: 8px;
  color: var(--scm-ai-purple);
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.04em;
  text-transform: uppercase;
}

.hero-title {
  margin: 0 0 12px;
  font-size: 30px;
  line-height: 1.2;
  color: var(--scm-text);
}

.hero-desc {
  max-width: 720px;
  margin: 0;
  color: var(--scm-text-secondary);
  line-height: 1.8;
}

.hero-actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
}

.hero-score-card {
  width: 220px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 20px 18px;
  border-radius: 20px;
  background: linear-gradient(180deg, #ffffff, #f8faff);
  border: 1px solid var(--scm-border);
}

.score-caption {
  font-size: 12px;
  color: var(--scm-text-secondary);
}

.score-value {
  font-size: 40px;
  font-weight: 700;
  color: var(--scm-text);
}

.score-footnote {
  text-align: center;
  font-size: 12px;
  line-height: 1.6;
  color: var(--scm-text-secondary);
}

.summary-row {
  margin-bottom: 8px;
}

.summary-card,
.portal-card {
  margin-bottom: 24px;
  border-radius: 18px;
}

.summary-card-ai {
  border-left: 2px solid var(--scm-ai-purple);
}

.card-title {
  font-weight: 600;
  color: var(--scm-text);
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.summary-main {
  margin-bottom: 6px;
  font-size: 28px;
  font-weight: 700;
  color: var(--scm-text);
}

.summary-sub {
  margin-bottom: 14px;
  color: var(--scm-text-secondary);
  font-size: 13px;
}

.summary-meta {
  min-height: 64px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 10px;
  color: var(--scm-text-secondary);
  font-size: 13px;
}

.insight-box {
  margin-bottom: 16px;
  padding: 14px 16px;
  border-radius: 14px;
  background: #f5f3ff;
  border: 1px solid #e8e2ff;
}

.insight-title {
  margin-bottom: 8px;
  color: var(--scm-ai-purple);
  font-size: 13px;
  font-weight: 600;
}

.insight-text {
  margin: 0 0 8px;
  color: var(--scm-text-secondary);
  line-height: 1.7;
}

.todo-card {
  border-left: 2px solid var(--scm-primary);
}

.todo-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.todo-item + .todo-item {
  margin-top: 14px;
}

.todo-body {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.todo-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--scm-text);
}

.todo-desc {
  font-size: 13px;
  line-height: 1.7;
  color: var(--scm-text-secondary);
}

@media (max-width: 992px) {
  .portal-header {
    height: auto;
    padding: 16px 20px;
    flex-direction: column;
    align-items: flex-start;
    gap: 14px;
  }

  .hero-card {
    flex-direction: column;
  }

  .hero-score-card {
    width: 100%;
  }

  .hero-actions {
    flex-wrap: wrap;
  }
}
</style>
