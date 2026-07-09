<template>
  <div class="supplier-list">
    <!-- 顶部筛选条（UI 规范 6.3）：名称/信用代码搜索 + 风险/资质/账号状态 + 查询·重置；右侧新增主按钮 -->
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="供应商">
          <el-input v-model="query.keyword" placeholder="名称 / 信用代码" clearable style="width: 200px" @keyup.enter="onSearch" />
        </el-form-item>
        <el-form-item label="风险等级">
          <el-select v-model="query.riskLevel" placeholder="全部" clearable style="width: 130px">
            <el-option label="高风险" value="HIGH" />
            <el-option label="中风险" value="MEDIUM" />
            <el-option label="低风险" value="LOW" />
          </el-select>
        </el-form-item>
        <el-form-item label="资质状态">
          <el-select v-model="query.qualificationStatus" placeholder="全部" clearable style="width: 130px">
            <el-option label="有效" value="VALID" />
            <el-option label="即将过期" value="EXPIRING" />
            <el-option label="已过期" value="EXPIRED" />
            <el-option label="待审核" value="PENDING" />
          </el-select>
        </el-form-item>
        <el-form-item label="账号状态">
          <el-select v-model="query.supplierStatus" placeholder="全部" clearable style="width: 120px">
            <el-option label="启用" value="ACTIVE" />
            <el-option label="冻结" value="FROZEN" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="onSearch">查询</el-button>
          <el-button @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-button v-if="canCreateSupplier" type="primary" :icon="Plus" class="add-btn" @click="openCreate">新增供应商</el-button>
    </el-card>

    <!-- 供应商表格 -->
    <el-card shadow="never" class="table-card">
      <el-table v-loading="loading" :data="rows" stripe style="width: 100%">
        <el-table-column prop="supplierName" label="供应商名称" min-width="180" />
        <el-table-column prop="creditCode" label="统一社会信用代码" width="180" />
        <el-table-column prop="contactPerson" label="联系人" width="90" />
        <el-table-column prop="mainProducts" label="主营产品" min-width="160" show-overflow-tooltip />
        <el-table-column label="风险等级" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="riskTagType(row.riskLevel)" round effect="light">{{ riskLabel(row.riskLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="资质状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="qualTagType(row.qualificationStatus)" round effect="light">{{ qualLabel(row.qualificationStatus) }}</el-tag>
          </template>
        </el-table-column>
        <!-- 账号状态：冻结/解冻属系统管理员职责（权限矩阵），仅管理员可操作开关，其余角色只读展示 -->
        <el-table-column label="账号状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-if="canToggleStatus"
              :model-value="row.supplierStatus === 'ACTIVE'"
              @change="(v: boolean) => onToggleStatus(row, v)"
            />
            <el-tag v-else :type="row.supplierStatus === 'ACTIVE' ? 'success' : 'info'" round effect="light">
              {{ row.supplierStatus === 'ACTIVE' ? '启用' : '冻结' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row.id)">查看</el-button>
            <el-button link type="primary" @click="goQualification(row.id)">资质</el-button>
            <el-button link type="primary" @click="onEdit">编辑</el-button>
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

    <!-- 新增供应商对话框：含必填校验 + 名称/信用代码唯一性（提交时由伪 API 校验） -->
    <el-dialog v-model="createVisible" title="新增供应商" width="560px">
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="120px">
        <el-form-item label="供应商名称" prop="supplierName">
          <el-input v-model="createForm.supplierName" placeholder="请输入企业全称" />
        </el-form-item>
        <el-form-item label="统一社会信用代码" prop="creditCode">
          <el-input v-model="createForm.creditCode" placeholder="18 位统一社会信用代码" />
        </el-form-item>
        <el-form-item label="联系人" prop="contactPerson">
          <el-input v-model="createForm.contactPerson" />
        </el-form-item>
        <el-form-item label="联系电话" prop="contactPhone">
          <el-input v-model="createForm.contactPhone" />
        </el-form-item>
        <el-form-item label="联系邮箱" prop="contactEmail">
          <el-input v-model="createForm.contactEmail" />
        </el-form-item>
        <el-form-item label="主营产品" prop="mainProducts">
          <el-input v-model="createForm.mainProducts" />
        </el-form-item>
        <el-form-item label="法定代表人">
          <el-input v-model="createForm.legalRepresentative" />
        </el-form-item>
        <el-form-item label="注册资本(万元)">
          <el-input-number v-model="createForm.registeredCapital" :min="0" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="注册地址">
          <el-input v-model="createForm.address" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="onCreateSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import {
  fetchSuppliers,
  createSupplier,
  toggleSupplierStatus,
  type Supplier,
  type SupplierQuery,
  type RiskLevel,
  type QualificationStatus,
  type SupplierStatus
} from '@/api/supplierService'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

// 仅系统管理员可冻结/解冻供应商账号（权限矩阵第8节），其余角色账号状态列只读
const isAdmin = computed(() => userStore.isAdmin)
const canCreateSupplier = computed(() => userStore.hasPermission('supplier:create') || isAdmin.value)
const canToggleStatus = computed(() => userStore.hasPermission('supplier:account:status'))

// —— 列表数据与查询条件 ——
const loading = ref(false)
const rows = ref<Supplier[]>([])
const total = ref(0)
const query = reactive<Required<SupplierQuery>>({
  keyword: '',
  riskLevel: '',
  qualificationStatus: '',
  supplierStatus: '',
  page: 1,
  pageSize: 10
})

async function load() {
  loading.value = true
  try {
    const { list, total: t } = await fetchSuppliers(query)
    rows.value = list
    total.value = t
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
  query.riskLevel = ''
  query.qualificationStatus = ''
  query.supplierStatus = ''
  query.page = 1
  load()
}
function onPageChange(p: number) {
  query.page = p
  load()
}

function applyRouteQuery() {
  const riskLevel = route.query.riskLevel
  const qualificationStatus = route.query.qualificationStatus
  const supplierStatus = route.query.supplierStatus
  query.riskLevel = typeof riskLevel === 'string' ? (riskLevel as RiskLevel) : ''
  query.qualificationStatus =
    typeof qualificationStatus === 'string' ? (qualificationStatus as QualificationStatus) : ''
  query.supplierStatus = typeof supplierStatus === 'string' ? (supplierStatus as SupplierStatus) : ''
  query.page = 1
}

// —— 标签文案与颜色（风险三色严格按 UI 规范 2.2）——
function riskLabel(level: RiskLevel) {
  return { HIGH: '高风险', MEDIUM: '中风险', LOW: '低风险' }[level]
}
function riskTagType(level: RiskLevel): 'danger' | 'warning' | 'success' {
  return ({ HIGH: 'danger', MEDIUM: 'warning', LOW: 'success' } as const)[level]
}
function qualLabel(s: QualificationStatus) {
  return { VALID: '有效', EXPIRING: '即将过期', EXPIRED: '已过期', PENDING: '待审核' }[s]
}
function qualTagType(s: QualificationStatus): 'success' | 'warning' | 'danger' | 'info' {
  return ({ VALID: 'success', EXPIRING: 'warning', EXPIRED: 'danger', PENDING: 'info' } as const)[s]
}

// —— 行操作 ——
function goDetail(id: string) {
  router.push(`/supplier/${id}`)
}
function goQualification(id: string) {
  router.push(`/supplier/${id}/qualification`)
}
function onEdit() {
  ElMessage.info('编辑功能为后续迭代扩展点，本迭代先支持查看与新增。')
}
async function onToggleStatus(row: Supplier, active: boolean) {
  const next: SupplierStatus = active ? 'ACTIVE' : 'FROZEN'
  await toggleSupplierStatus(row.id, next)
  row.supplierStatus = next
  ElMessage.success(active ? '已启用' : '已冻结')
}

// —— 新增供应商对话框 ——
const createVisible = ref(false)
const creating = ref(false)
const createFormRef = ref<FormInstance>()
const createForm = reactive({
  supplierName: '',
  creditCode: '',
  contactPerson: '',
  contactPhone: '',
  contactEmail: '',
  mainProducts: '',
  legalRepresentative: '',
  registeredCapital: 0,
  address: ''
})
const createRules: FormRules = {
  supplierName: [{ required: true, message: '请输入供应商名称', trigger: 'blur' }],
  creditCode: [
    { required: true, message: '请输入统一社会信用代码', trigger: 'blur' },
    { pattern: /^[0-9A-Z]{18}$/, message: '应为 18 位数字或大写字母', trigger: 'blur' }
  ],
  contactPerson: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  contactPhone: [{ pattern: /^\d{11}$/, message: '请输入 11 位手机号', trigger: 'blur' }],
  contactEmail: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  mainProducts: [{ required: true, message: '请输入主营产品', trigger: 'blur' }]
}

function openCreate() {
  createFormRef.value?.resetFields()
  createVisible.value = true
}
async function onCreateSubmit() {
  if (!createFormRef.value) return
  const valid = await createFormRef.value.validate().catch(() => false)
  if (!valid) return
  creating.value = true
  try {
    await createSupplier({ ...createForm })
    ElMessage.success('新增成功')
    createVisible.value = false
    onSearch()
  } catch (e) {
    // 唯一性校验失败（名称/信用代码重复）由伪 API 抛出
    ElMessage.error((e as Error).message || '新增失败')
  } finally {
    creating.value = false
  }
}

watch(
  () => route.query,
  () => {
    applyRouteQuery()
    load()
  }
)

onMounted(() => {
  applyRouteQuery()
  load()
})
</script>

<style scoped>
.supplier-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.filter-card :deep(.el-card__body) {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.filter-form {
  flex: 1;
}
.filter-form .el-form-item {
  margin-bottom: 8px;
}
.add-btn {
  flex-shrink: 0;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
