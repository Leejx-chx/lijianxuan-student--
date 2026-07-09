<template>
  <div class="warning-detail">
    <div class="page-head">
      <div>
        <h2>资质预警明细</h2>
        <p class="sub">待处理资质预警 {{ warnings.length }} 条</p>
      </div>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>

    <el-card shadow="never" class="list-card" v-loading="loading">
      <template v-if="warnings.length">
        <div v-for="item in warnings" :key="item.id" class="warning-row">
          <el-tag :type="item.level" round effect="light">{{ warningTypeText(item.warningType) }}</el-tag>
          <div class="warning-main">
            <div class="warning-content">{{ item.content }}</div>
            <div class="warning-meta">
              <span v-if="item.supplierId">供应商ID：{{ item.supplierId }}</span>
              <span v-if="item.triggerTime">触发时间：{{ item.triggerTime }}</span>
            </div>
          </div>
        </div>
      </template>
      <el-empty v-else description="暂无待处理资质预警" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchSupplyRiskOverview, type DashboardRiskWarning } from '@/api/dashboardService'

const loading = ref(false)
const warnings = ref<DashboardRiskWarning[]>([])

async function load() {
  loading.value = true
  try {
    const overview = await fetchSupplyRiskOverview()
    warnings.value = overview.qualificationWarnings
  } finally {
    loading.value = false
  }
}

function warningTypeText(type: string) {
  const normalized = type.toUpperCase()
  if (normalized === 'EXPIRED') return '已过期'
  if (normalized === 'EXPIRING') return '即将过期'
  return type || '资质预警'
}

onMounted(load)
</script>

<style scoped>
.warning-detail {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

h2 {
  margin: 0;
  font-size: 24px;
}

.sub {
  margin: 6px 0 0;
  color: var(--scm-text-secondary);
}

.warning-row {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  padding: 12px 0;
  border-bottom: 1px solid var(--scm-border);
}

.warning-row:last-child {
  border-bottom: none;
}

.warning-main {
  min-width: 0;
}

.warning-content {
  color: var(--scm-text);
  line-height: 1.6;
}

.warning-meta {
  margin-top: 4px;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  color: var(--scm-text-secondary);
  font-size: 12px;
}
</style>
