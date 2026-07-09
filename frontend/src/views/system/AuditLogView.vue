<template>
  <div v-loading="loading" class="audit-log-view">
    <!-- ====== 页头 ====== -->
    <div class="page-head">
      <div>
        <div class="crumb">系统 / 审计日志</div>
        <h1 class="title">关键操作审计与追溯</h1>
        <p class="desc">
          查看系统关键操作的审计记录，支持按操作人、操作类型、时间范围筛选。
        </p>
      </div>
      <el-tag type="info" round effect="light">
        共 {{ total }} 条记录
      </el-tag>
    </div>

    <!-- ====== 筛选表单 ====== -->
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="filter" size="default">
        <el-form-item label="操作类型">
          <el-select
            v-model="filter.operationType"
            placeholder="全部"
            clearable
            style="width: 180px"
          >
            <el-option label="登录" value="LOGIN" />
            <el-option label="资质审核" value="QUALIFICATION_AUDIT" />
            <el-option label="合同审查" value="CONTRACT_REVIEW" />
          </el-select>
        </el-form-item>

        <el-form-item label="业务类型">
          <el-select
            v-model="filter.bizType"
            placeholder="全部"
            clearable
            style="width: 160px"
          >
            <el-option label="认证" value="AUTH" />
            <el-option label="资质" value="QUALIFICATION" />
            <el-option label="合同" value="CONTRACT" />
          </el-select>
        </el-form-item>

        <el-form-item label="操作人ID">
          <el-input
            v-model="filter.operatorId"
            placeholder="输入操作人ID"
            clearable
            style="width: 160px"
          />
        </el-form-item>

        <el-form-item label="操作结果">
          <el-select
            v-model="filter.operationResult"
            placeholder="全部"
            clearable
            style="width: 120px"
          >
            <el-option label="成功" value="SUCCESS" />
            <el-option label="失败" value="FAIL" />
          </el-select>
        </el-form-item>

        <el-form-item label="时间范围">
          <el-date-picker
            v-model="timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 380px"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="onQuery">
            查询
          </el-button>
          <el-button :icon="Refresh" @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- ====== 数据表格 ====== -->
    <el-card shadow="never" class="table-card">
      <el-table
        :data="records"
        stripe
        border
        style="width: 100%"
        :default-sort="{ prop: 'operationTime', order: 'descending' }"
      >
        <el-table-column
          prop="operationTime"
          label="操作时间"
          width="170"
          sortable
        >
          <template #default="{ row }">
            {{ formatTime(row.operationTime) }}
          </template>
        </el-table-column>

        <el-table-column label="操作人" width="150">
          <template #default="{ row }">
            <div>
              <span>{{ row.operatorId ?? '-' }}</span>
              <span
                v-if="row.operatorRole"
                style="color: var(--el-text-color-secondary); font-size: 12px; margin-left: 4px"
              >
                ({{ row.operatorRole }})
              </span>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="operationType" label="操作类型" width="150">
          <template #default="{ row }">
            <el-tag size="small" :type="operationTypeTag(row.operationType)">
              {{ operationTypeLabel(row.operationType) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="bizType" label="业务类型" width="110">
          <template #default="{ row }">
            {{ row.bizType ?? '-' }}
          </template>
        </el-table-column>

        <el-table-column prop="bizId" label="业务对象ID" width="130">
          <template #default="{ row }">
            {{ row.bizId ?? '-' }}
          </template>
        </el-table-column>

        <el-table-column label="变更前值" min-width="180">
          <template #default="{ row }">
            <el-tooltip
              v-if="row.beforeValue"
              :content="row.beforeValue"
              placement="top"
              :show-after="300"
            >
              <span class="truncated-value">{{
                truncate(row.beforeValue, 50)
              }}</span>
            </el-tooltip>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>

        <el-table-column label="变更后值" min-width="180">
          <template #default="{ row }">
            <el-tooltip
              v-if="row.afterValue"
              :content="row.afterValue"
              placement="top"
              :show-after="300"
            >
              <span class="truncated-value">{{
                truncate(row.afterValue, 50)
              }}</span>
            </el-tooltip>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>

        <el-table-column
          prop="operationResult"
          label="操作结果"
          width="100"
          align="center"
        >
          <template #default="{ row }">
            <el-tag
              size="small"
              :type="row.operationResult === 'SUCCESS' ? 'success' : 'danger'"
              effect="dark"
            >
              {{ row.operationResult === 'SUCCESS' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="失败原因" min-width="200">
          <template #default="{ row }">
            <span v-if="row.failReason" class="fail-reason">{{
              row.failReason
            }}</span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- ====== 分页 ====== -->
      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          :page-sizes="[20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="fetchData"
          @size-change="onSizeChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Refresh } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { getAuditLogs, type AuditLogRecord } from '@/api/auditService'

const router = useRouter()
const userStore = useUserStore()

// ====== 权限控制：仅 ADMIN ======
onMounted(() => {
  if (userStore.role !== 'ADMIN') {
    router.replace('/dashboard')
    return
  }
  fetchData()
})

// ====== 状态 ======
const loading = ref(false)
const records = ref<AuditLogRecord[]>([])
const total = ref(0)
const timeRange = ref<[string, string] | null>(null)

const filter = reactive({
  operationType: '',
  bizType: '',
  operatorId: '',
  operationResult: ''
})

const pagination = reactive({
  current: 1,
  size: 20
})

// ====== 数据获取 ======
async function fetchData() {
  loading.value = true
  try {
    const [startTime, endTime] = timeRange.value ?? [undefined, undefined]
    const result = await getAuditLogs({
      current: pagination.current,
      size: pagination.size,
      operatorId: filter.operatorId || undefined,
      operationType: filter.operationType || undefined,
      bizType: filter.bizType || undefined,
      startTime: startTime as string | undefined,
      endTime: endTime as string | undefined,
      operationResult: filter.operationResult || undefined
    })
    records.value = result.records ?? []
    total.value = Number(result.total ?? 0)
  } catch {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// ====== 操作 ======
function onQuery() {
  pagination.current = 1
  fetchData()
}

function onReset() {
  filter.operationType = ''
  filter.bizType = ''
  filter.operatorId = ''
  filter.operationResult = ''
  timeRange.value = null
  pagination.current = 1
  fetchData()
}

function onSizeChange() {
  pagination.current = 1
  fetchData()
}

// ====== 显示辅助 ======
function truncate(text: string | null, maxLen: number): string {
  if (!text) return '-'
  return text.length > maxLen ? text.substring(0, maxLen) + '...' : text
}

function formatTime(iso: string | null): string {
  if (!iso) return '-'
  return iso.replace('T', ' ')
}

function operationTypeLabel(type: string): string {
  const map: Record<string, string> = {
    LOGIN: '登录',
    QUALIFICATION_AUDIT: '资质审核',
    CONTRACT_REVIEW: '合同审查',
    SUPPLIER_ACCOUNT_STATUS_CHANGE: '供应商状态变更',
    SUPPLIER_PERFORMANCE_ACCESS_DENIED: '越权访问'
  }
  return map[type] ?? type
}

function operationTypeTag(type: string): string {
  const map: Record<string, string> = {
    LOGIN: '',
    QUALIFICATION_AUDIT: 'warning',
    CONTRACT_REVIEW: 'primary',
    SUPPLIER_ACCOUNT_STATUS_CHANGE: 'info',
    SUPPLIER_PERFORMANCE_ACCESS_DENIED: 'danger'
  }
  return map[type] ?? 'info'
}
</script>

<style scoped>
.audit-log-view {
  padding: 0;
}

.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
}

.crumb {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-bottom: 4px;
}

.title {
  font-size: 22px;
  font-weight: 600;
  margin: 0 0 4px 0;
}

.desc {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin: 0;
}

.filter-card {
  margin-bottom: 16px;
}

.table-card {
  margin-bottom: 16px;
}

.truncated-value {
  cursor: default;
  color: var(--el-text-color-regular);
}

.text-muted {
  color: var(--el-text-color-placeholder);
}

.fail-reason {
  color: var(--el-color-danger);
  font-size: 12px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
