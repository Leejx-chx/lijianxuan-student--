<template>
  <div class="permission-page">
    <section class="hero-card">
      <div>
        <p class="eyebrow">RBAC Permission Center</p>
        <h1>权限配置</h1>
        <p class="hero-desc">
          统一维护角色、菜单动作与数据范围。保存后前后端会立即同步最新权限，无需重新登录即可生效。
        </p>
      </div>
      <div class="hero-actions">
        <el-button type="primary" @click="openCreateUser">新建账号</el-button>
        <el-button @click="openCreateRole">新建角色</el-button>
        <el-button :loading="loading" @click="loadAll">刷新配置</el-button>
        <el-button type="danger" plain :loading="deletingAuditLog" @click="removeLatestAuditLog">
          删除最近日志
        </el-button>
      </div>
    </section>

    <section class="insight-grid">
      <el-card class="panel" shadow="never">
        <template #header>
          <div class="panel-head">
            <div>
              <h2>当前登录权限画像</h2>
              <p>帮助管理员直接确认当前账号的角色、权限点和数据范围是否已经实时生效。</p>
            </div>
          </div>
        </template>

        <div class="profile-block">
          <div class="profile-meta">
            <span>用户：{{ currentProfile.username || '-' }}</span>
            <span>角色：{{ currentProfile.role || '-' }}</span>
            <span>供应商ID：{{ currentProfile.supplierId || '-' }}</span>
          </div>

          <div class="chip-section">
            <div class="chip-title">有效权限</div>
            <div class="chip-list">
              <el-tooltip
                v-for="item in currentProfile.permissions"
                :key="item"
                :content="item"
                placement="top"
              >
                <el-tag round effect="light">{{ permLabel(item) }}</el-tag>
              </el-tooltip>
              <span v-if="!currentProfile.permissions.length" class="empty-inline">暂无权限数据</span>
            </div>
          </div>

          <div class="chip-section">
            <div class="chip-title">数据范围</div>
            <div class="chip-list">
              <el-tooltip
                v-for="item in currentProfile.dataScopes"
                :key="item"
                :content="item"
                placement="top"
              >
                <el-tag type="success" round effect="light">{{ scopeLabel(item) }}</el-tag>
              </el-tooltip>
              <span v-if="!currentProfile.dataScopes.length" class="empty-inline">暂无范围说明</span>
            </div>
          </div>
        </div>
      </el-card>

      <el-card class="panel" shadow="never">
        <template #header>
          <div class="panel-head">
            <div>
              <h2>最近权限变更日志</h2>
              <p>展示角色权限调整和用户角色调整记录，便于核对谁改了什么。</p>
            </div>
          </div>
        </template>

        <div class="log-list">
          <div v-for="item in auditLogs" :key="item.id" class="log-item">
            <div class="log-top">
              <strong>{{ operationText(item.operationType) }}</strong>
              <el-tag :type="item.operationResult === 'SUCCESS' ? 'success' : 'danger'" round effect="light">
                {{ item.operationResult || 'UNKNOWN' }}
              </el-tag>
            </div>
            <div class="log-meta">
              <span>操作人：{{ item.operatorRole || '-' }} / {{ item.operatorId || '-' }}</span>
              <span>时间：{{ item.operationTime || '-' }}</span>
            </div>
            <div class="log-change">
              <span>变更前：{{ formatChange(item.beforeValue) }}</span>
              <span>变更后：{{ formatChange(item.afterValue) }}</span>
            </div>
          </div>
          <el-empty v-if="!auditLogs.length" description="暂无权限变更日志" />
        </div>
      </el-card>
    </section>

    <section class="grid">
      <el-card class="panel" shadow="never">
        <template #header>
          <div class="panel-head">
            <div>
              <h2>角色权限配置</h2>
              <p>按模块查看菜单、操作和数据范围相关权限，并为角色进行勾选配置。</p>
            </div>
          </div>
        </template>

        <div v-if="selectedRole" class="editor">
          <el-select v-model="selectedRoleId" class="selector" placeholder="选择角色">
            <el-option
              v-for="role in roleOptions"
              :key="role.id"
              :label="`${role.roleName} (${role.roleCode})`"
              :value="role.id"
            />
          </el-select>

          <div class="permission-groups">
            <section v-for="group in permissionGroups" :key="group.key" class="permission-group">
              <div class="group-head">
                <div>
                  <h3>{{ group.title }}</h3>
                  <p>{{ group.desc }}</p>
                </div>
                <span class="group-count">{{ group.items.length }} 项</span>
              </div>

              <el-checkbox-group v-model="selectedPermissionIds" class="permission-list">
                <el-checkbox
                  v-for="permission in group.items"
                  :key="permission.id"
                  :value="permission.id"
                  class="permission-item"
                >
                  <span class="permission-name">{{ permission.permissionName }}</span>
                  <span class="permission-code">{{ permission.permissionCode }}</span>
                  <span class="permission-meta">
                    {{ permission.permissionType || 'ACTION' }}
                    <template v-if="permission.resourceScope"> / {{ permission.resourceScope }}</template>
                    <template v-if="permission.actionScope"> / {{ permission.actionScope }}</template>
                  </span>
                </el-checkbox>
              </el-checkbox-group>
            </section>
          </div>

          <div class="actions">
            <el-button type="primary" :loading="savingRole" @click="saveRolePermissions">
              保存角色权限
            </el-button>
          </div>
        </div>
        <el-empty
          v-else
          description="暂无角色数据，请先执行 RBAC 初始化脚本后刷新配置。"
        />
      </el-card>

      <el-card class="panel" shadow="never">
        <template #header>
          <div class="panel-head">
            <div>
              <h2>用户角色分配</h2>
              <p>为用户维护角色绑定关系，保存后立刻影响页面可见菜单和后端接口访问。</p>
            </div>
          </div>
        </template>

        <div v-if="selectedUser" class="editor">
          <el-select v-model="selectedUserId" class="selector" placeholder="选择用户">
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="`${user.realName || user.username} (${user.username})`"
              :value="user.id"
            />
          </el-select>

          <el-checkbox-group v-model="selectedUserRoleIds" class="permission-list">
            <el-checkbox
              v-for="role in roleOptions"
              :key="role.id"
              :value="role.id"
              class="permission-item"
            >
              <span class="permission-name">{{ role.roleName }}</span>
              <span class="permission-code">{{ role.roleCode }}</span>
              <span class="permission-meta">{{ role.remark || '已启用角色' }}</span>
            </el-checkbox>
          </el-checkbox-group>

          <div class="actions">
            <el-button
              plain
              :disabled="!canResetSelectedUserPassword"
              :loading="resettingPassword"
              @click="handleResetSelectedUserPassword"
            >
              重置密码为 123456
            </el-button>
            <el-button type="primary" :loading="savingUser" @click="saveUserRoles">
              保存用户角色
            </el-button>
          </div>
        </div>
        <el-empty
          v-else
          description="暂无可分配数据，请先确认角色、权限和用户角色初始化完成。"
        />
      </el-card>
    </section>

    <section class="summary-grid">
      <el-card class="summary-card" shadow="never">
        <span class="summary-label">角色数量</span>
        <strong>{{ roleOptions.length }}</strong>
      </el-card>
      <el-card class="summary-card" shadow="never">
        <span class="summary-label">权限点数量</span>
        <strong>{{ permissionOptions.length }}</strong>
      </el-card>
      <el-card class="summary-card" shadow="never">
        <span class="summary-label">用户数量</span>
        <strong>{{ userOptions.length }}</strong>
      </el-card>
    </section>

    <el-dialog
      v-model="createDialogVisible"
      title="新建账号"
      width="520px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="createFormRef"
        :model="createForm"
        :rules="createRules"
        label-width="92px"
      >
        <el-form-item label="用户名" prop="username">
          <el-input v-model="createForm.username" placeholder="登录用户名，提交后唯一校验" />
        </el-form-item>
        <el-form-item label="初始密码" prop="password">
          <el-input
            v-model="createForm.password"
            placeholder="交付使用者，建议其首次登录后修改"
          />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="createForm.realName" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="账户类型" prop="userType">
          <el-select v-model="createForm.userType" placeholder="选择账户类型" style="width: 100%">
            <el-option label="管理员 (ADMIN)" value="ADMIN" />
            <el-option label="采购员 (PURCHASER)" value="PURCHASER" />
            <el-option label="供应链管理人员 (MANAGER)" value="MANAGER" />
            <el-option label="高管 (EXECUTIVE)" value="EXECUTIVE" />
            <el-option label="供应商 (SUPPLIER)" value="SUPPLIER" />
          </el-select>
        </el-form-item>
        <el-form-item
          v-if="createForm.userType === 'SUPPLIER'"
          label="关联供应商"
          prop="supplierId"
        >
          <el-select
            v-model="createForm.supplierId"
            placeholder="选择该账号归属的供应商档案"
            filterable
            :loading="suppliersLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in supplierOptions"
              :key="item.id"
              :label="`${item.supplierName} (${item.id})`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="createForm.phone" placeholder="选填" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="createForm.email" placeholder="选填，需符合邮箱格式" />
        </el-form-item>
        <el-form-item label="账号状态" prop="accountStatus">
          <el-select v-model="createForm.accountStatus" style="width: 100%">
            <el-option label="启用 (ACTIVE)" value="ACTIVE" />
            <el-option label="冻结 (FROZEN)" value="FROZEN" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="creatingUser" @click="submitCreateUser">
          创建账号
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="roleDialogVisible"
      title="新建角色"
      width="480px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="roleFormRef"
        :model="roleForm"
        :rules="roleRules"
        label-width="92px"
      >
        <el-form-item label="角色编码" prop="roleCode">
          <el-input
            v-model="roleForm.roleCode"
            placeholder="大写英文，如 MANAGER；建账号时按此自动绑定"
          />
        </el-form-item>
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="roleForm.roleName" placeholder="如 供应链管理人员" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="roleForm.remark"
            type="textarea"
            :rows="2"
            placeholder="选填，描述该角色的职责范围"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="creatingRole" @click="submitCreateRole">
          创建角色
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { emitPermissionRefresh, usePermissionSync } from '@/composables/usePermissionSync'
import {
  createRole,
  createUser,
  deleteLatestRbacAuditLog,
  fetchRbacAuditLogs,
  fetchRbacCurrentProfile,
  fetchRbacOverview,
  resetUserPassword,
  updateRolePermissions,
  updateUserRoles,
  type RbacAuditLogItem,
  type RbacCurrentUserProfileResponse,
  type RbacOverviewResponse,
  type SysRoleCreatePayload,
  type SysUserCreatePayload
} from '@/api/rbacService'
import { fetchSuppliers } from '@/api/supplierService'
import type { Supplier } from '@/mock/suppliers'

const loading = ref(false)
const savingRole = ref(false)
const savingUser = ref(false)
const resettingPassword = ref(false)
const deletingAuditLog = ref(false)
const overview = ref<RbacOverviewResponse>({
  users: [],
  roles: [],
  permissions: []
})
const auditLogs = ref<RbacAuditLogItem[]>([])
const currentProfile = ref<RbacCurrentUserProfileResponse>({
  userId: null,
  username: '',
  role: '',
  roleCodes: [],
  supplierId: null,
  permissions: [],
  dataScopes: []
})

const selectedRoleId = ref('')
const selectedUserId = ref('')
const selectedPermissionIds = ref<string[]>([])
const selectedUserRoleIds = ref<string[]>([])

// —— 新建账号弹窗 ——
const createDialogVisible = ref(false)
const creatingUser = ref(false)
const createFormRef = ref<FormInstance>()
const suppliersLoading = ref(false)
const supplierOptions = ref<Supplier[]>([])

function emptyCreateForm(): SysUserCreatePayload {
  return {
    username: '',
    password: '',
    realName: '',
    phone: '',
    email: '',
    userType: '',
    accountStatus: 'ACTIVE',
    supplierId: ''
  }
}
const createForm = reactive<SysUserCreatePayload>(emptyCreateForm())

// —— 新建角色弹窗 ——
const roleDialogVisible = ref(false)
const creatingRole = ref(false)
const roleFormRef = ref<FormInstance>()
const roleForm = reactive<SysRoleCreatePayload>({ roleCode: '', roleName: '', remark: '' })

const roleRules: FormRules<SysRoleCreatePayload> = {
  roleCode: [
    { required: true, message: '请输入角色编码', trigger: 'blur' },
    { pattern: /^[A-Z][A-Z0-9_]*$/, message: '角色编码用大写字母/数字/下划线，如 MANAGER', trigger: 'blur' }
  ],
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }]
}

const createRules: FormRules<SysUserCreatePayload> = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入初始密码', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  userType: [{ required: true, message: '请选择账户类型', trigger: 'change' }],
  supplierId: [
    {
      validator: (_rule, value, callback) => {
        if (createForm.userType === 'SUPPLIER' && !value) {
          callback(new Error('供应商账号必须关联供应商档案'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
}

const roleOptions = computed(() => overview.value.roles)
const permissionOptions = computed(() => overview.value.permissions)
const userOptions = computed(() => overview.value.users)

const permissionGroups = computed(() => {
  const groups = new Map<
    string,
    { key: string; title: string; desc: string; items: typeof overview.value.permissions }
  >()

  for (const permission of permissionOptions.value) {
    const key = permission.permissionCode.split(':')[0] || 'other'
    if (!groups.has(key)) {
      groups.set(key, {
        key,
        title: permissionGroupTitle(key),
        desc: permissionGroupDesc(key),
        items: []
      })
    }
    groups.get(key)!.items.push(permission)
  }

  return Array.from(groups.values())
})

const selectedRole = computed(() => roleOptions.value.find((item) => item.id === selectedRoleId.value))
const selectedUser = computed(() => userOptions.value.find((item) => item.id === selectedUserId.value))
const canResetSelectedUserPassword = computed(() => {
  return Boolean(
    selectedUser.value &&
      currentProfile.value.userId &&
      selectedUser.value.id !== currentProfile.value.userId
  )
})

usePermissionSync(['system:rbac:manage'], '/dashboard')

watch(selectedRole, (role) => {
  selectedPermissionIds.value = role ? [...role.permissionIds] : []
})

watch(selectedUser, (user) => {
  selectedUserRoleIds.value = user ? [...user.roleIds] : []
})

async function loadAll() {
  loading.value = true
  try {
    const [overviewData, profileData, logData] = await Promise.all([
      fetchRbacOverview(),
      fetchRbacCurrentProfile(),
      fetchRbacAuditLogs()
    ])
    overview.value = overviewData
    currentProfile.value = profileData
    auditLogs.value = logData

    if (!selectedRoleId.value && overviewData.roles.length) {
      selectedRoleId.value = overviewData.roles[0].id
    }
    if (!selectedUserId.value && overviewData.users.length) {
      selectedUserId.value = overviewData.users[0].id
    }
  } finally {
    loading.value = false
  }
}

async function saveRolePermissions() {
  if (!selectedRoleId.value) return
  savingRole.value = true
  try {
    await updateRolePermissions(selectedRoleId.value, selectedPermissionIds.value)
    ElMessage.success('角色权限已保存并实时生效')
    await loadAll()
    emitPermissionRefresh()
  } finally {
    savingRole.value = false
  }
}

async function saveUserRoles() {
  if (!selectedUserId.value) return
  savingUser.value = true
  try {
    await updateUserRoles(selectedUserId.value, selectedUserRoleIds.value)
    ElMessage.success('用户角色已保存并实时生效')
    await loadAll()
    emitPermissionRefresh()
  } finally {
    savingUser.value = false
  }
}

async function handleResetSelectedUserPassword() {
  if (!selectedUser.value || !canResetSelectedUserPassword.value) return

  await ElMessageBox.confirm(
    `确认将账号 ${selectedUser.value.username} 的密码重置为 123456 吗？`,
    '重置密码确认',
    {
      type: 'warning',
      confirmButtonText: '确认重置',
      cancelButtonText: '取消'
    }
  )

  resettingPassword.value = true
  try {
    await resetUserPassword(selectedUser.value.id)
    ElMessage.success(`已将 ${selectedUser.value.username} 的密码重置为 123456`)
  } finally {
    resettingPassword.value = false
  }
}

async function openCreateUser() {
  Object.assign(createForm, emptyCreateForm())
  createFormRef.value?.clearValidate()
  createDialogVisible.value = true
  // 懒加载供应商档案，供「供应商」类型选择关联档案
  if (!supplierOptions.value.length) {
    suppliersLoading.value = true
    try {
      const { list } = await fetchSuppliers({ page: 1, pageSize: 200 })
      supplierOptions.value = list
    } catch {
      // 拉取失败不阻断建号（仅供应商类型才需要），保持下拉为空
    } finally {
      suppliersLoading.value = false
    }
  }
}

async function submitCreateUser() {
  if (!createFormRef.value) return
  const valid = await createFormRef.value.validate().catch(() => false)
  if (!valid) return

  creatingUser.value = true
  try {
    const payload: SysUserCreatePayload = {
      username: createForm.username.trim(),
      password: createForm.password,
      realName: createForm.realName.trim(),
      phone: createForm.phone?.trim() || undefined,
      email: createForm.email?.trim() || undefined,
      userType: createForm.userType,
      accountStatus: createForm.accountStatus || 'ACTIVE',
      supplierId: createForm.userType === 'SUPPLIER' ? createForm.supplierId : undefined
    }
    const created = await createUser(payload)

    // 方案 B：建号后绑定与账户类型同名的角色，让新账号成为「一等 RBAC 成员」，
    // 跟随管理员对该角色的自定义授权变化（而非仅靠 userType 默认权限回落）。
    const matchedRole = roleOptions.value.find(
      (role) => role.roleCode.toUpperCase() === created.userType.toUpperCase()
    )
    if (matchedRole) {
      try {
        await updateUserRoles(created.id, [matchedRole.id])
      } catch {
        ElMessage.warning('账号已创建，但角色自动绑定失败，请在「用户角色分配」中手动绑定')
      }
    } else {
      ElMessage.warning(
        `账号已创建，但未找到与「${created.userType}」匹配的角色，将按账户类型默认权限生效`
      )
    }

    ElMessage.success('账号已创建，请将用户名 / 初始密码交付使用者')
    createDialogVisible.value = false
    await loadAll()
    emitPermissionRefresh()
  } catch (error) {
    // 后端业务错误（如用户名已存在）或网络/后端未启动都会走到这里。
    // 响应拦截器目前不弹错误提示（见 request.ts 的 TODO），这里必须自己提示，
    // 否则就是「点了没反应、弹窗不关、也无提示」。
    const message =
      error instanceof Error && error.message ? error.message : '账号创建失败，请检查后端服务是否启动'
    ElMessage.error(message)
  } finally {
    creatingUser.value = false
  }
}

function openCreateRole() {
  Object.assign(roleForm, { roleCode: '', roleName: '', remark: '' })
  roleFormRef.value?.clearValidate()
  roleDialogVisible.value = true
}

async function submitCreateRole() {
  if (!roleFormRef.value) return
  const valid = await roleFormRef.value.validate().catch(() => false)
  if (!valid) return

  creatingRole.value = true
  try {
    await createRole({
      roleCode: roleForm.roleCode.trim().toUpperCase(),
      roleName: roleForm.roleName.trim(),
      remark: roleForm.remark?.trim() || undefined
    })
    ElMessage.success('角色已创建，请在「角色权限配置」里为它勾选权限')
    roleDialogVisible.value = false
    await loadAll()
    emitPermissionRefresh()
  } catch (error) {
    const message =
      error instanceof Error && error.message ? error.message : '角色创建失败，请检查后端服务是否启动'
    ElMessage.error(message)
  } finally {
    creatingRole.value = false
  }
}

async function removeLatestAuditLog() {
  deletingAuditLog.value = true
  try {
    const removed = await deleteLatestRbacAuditLog()
    if (removed) {
      ElMessage.success('最近一条权限变更日志已删除')
    } else {
      ElMessage.info('当前没有可删除的权限变更日志')
    }
    await loadAll()
  } finally {
    deletingAuditLog.value = false
  }
}

function permissionGroupTitle(key: string) {
  return (
    {
      dashboard: '仪表盘与看板',
      supplier: '供应商管理',
      contract: '合同管理',
      search: '检索能力',
      portal: '供应商门户',
      system: '系统管理'
    } as Record<string, string>
  )[key] ?? '其他权限'
}

function permissionGroupDesc(key: string) {
  return (
    {
      dashboard: '控制首页、预警卡片与管理看板的访问范围。',
      supplier: '控制供应商档案、资质、绩效与状态调整相关操作。',
      contract: '控制合同查看、编辑、审核、解析与履约操作。',
      search: '控制跨模块搜索与条件检索入口。',
      portal: '控制供应商个人门户与自助查询入口。',
      system: '控制角色、菜单、权限配置等后台管理能力。'
    } as Record<string, string>
  )[key] ?? '未归类的权限项，建议后续再细分资源域。'
}

function operationText(value: string) {
  return (
    {
      RBAC_ROLE_PERMISSION_UPDATE: '角色权限变更',
      RBAC_USER_ROLE_UPDATE: '用户角色变更'
    } as Record<string, string>
  )[value] ?? value
}

// —— 权限码/角色ID/权限ID → 中文名 的映射（数据来自 overview，已随 loadAll 加载）——
const permNameByCode = computed(() => {
  const m = new Map<string, string>()
  for (const p of overview.value.permissions) m.set(p.permissionCode, p.permissionName)
  return m
})
const permNameById = computed(() => {
  const m = new Map<string, string>()
  for (const p of overview.value.permissions) m.set(p.id, p.permissionName)
  return m
})
const roleNameById = computed(() => {
  const m = new Map<string, string>()
  for (const r of overview.value.roles) m.set(r.id, r.roleName)
  return m
})
const roleNameByCode = computed(() => {
  const m = new Map<string, string>()
  for (const r of overview.value.roles) m.set(r.roleCode, r.roleName)
  return m
})

const SCOPE_LABELS: Record<string, string> = {
  ALL_DATA: '全部数据',
  SUPPLIER_SELF_ONLY: '仅本供应商数据',
  SELF_ONLY: '仅本人数据'
}

/** 权限码 → 中文名（无映射时回落原码） */
function permLabel(code: string) {
  return permNameByCode.value.get(code) ?? code
}

/** 数据范围码 → 中文名 */
function scopeLabel(scope: string) {
  return SCOPE_LABELS[scope] ?? scope
}

/** 解析形如 "[1001, 1002]" 的 id 列表 */
function parseIdList(raw: string): string[] {
  const inner = raw.replace(/^\[/, '').replace(/\]$/, '').trim()
  return inner ? inner.split(',').map((s) => s.trim()).filter(Boolean) : []
}

/**
 * 把审计日志的 beforeValue/afterValue 翻译成中文。
 * 后端格式形如 "username=manager;roleIds=[2068...]" 或 "roleCode=PURCHASER;permissionIds=[2001, 2003]"，
 * 这里把 roleIds→角色名、permissionIds→权限名、roleCode→角色名，便于一目了然。
 */
function formatChange(value: string | null): string {
  if (!value) return '-'
  const out: string[] = []
  for (const part of value.split(';')) {
    const idx = part.indexOf('=')
    if (idx < 0) {
      out.push(part)
      continue
    }
    const key = part.slice(0, idx).trim()
    const val = part.slice(idx + 1).trim()
    if (key === 'username') {
      out.push(`用户=${val}`)
    } else if (key === 'roleIds') {
      const names = parseIdList(val).map((id) => roleNameById.value.get(id) ?? id)
      out.push(`角色=${names.length ? names.join('、') : '无'}`)
    } else if (key === 'roleCode') {
      out.push(`角色=${roleNameByCode.value.get(val) ?? val}`)
    } else if (key === 'permissionIds') {
      const names = parseIdList(val).map((id) => permNameById.value.get(id) ?? id)
      out.push(`权限=${names.length ? names.join('、') : '无'}`)
    } else {
      out.push(`${key}=${val}`)
    }
  }
  return out.join('；')
}

loadAll()
</script>

<style scoped>
.permission-page {
  display: grid;
  gap: 20px;
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 28px 30px;
  border-radius: 24px;
  background:
    radial-gradient(circle at top left, rgba(15, 118, 110, 0.18), transparent 40%),
    linear-gradient(135deg, #0f172a, #123b47 55%, #0f766e);
  color: #f8fafc;
}

.eyebrow {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  opacity: 0.7;
}

.hero-card h1 {
  margin: 0;
  font-size: 30px;
}

.hero-desc {
  max-width: 680px;
  margin: 10px 0 0;
  color: rgba(248, 250, 252, 0.82);
  line-height: 1.7;
}

.hero-actions {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.insight-grid,
.grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.panel {
  border-radius: 20px;
  border: 1px solid rgba(15, 23, 42, 0.08);
}

.panel-head h2 {
  margin: 0;
  font-size: 20px;
  color: #102a43;
}

.panel-head p {
  margin: 6px 0 0;
  font-size: 13px;
  color: #5c6b7a;
}

.profile-block,
.editor,
.log-list {
  display: grid;
  gap: 16px;
}

.profile-meta,
.log-meta,
.log-change {
  display: grid;
  gap: 6px;
  font-size: 13px;
  color: #475569;
}

.chip-section {
  display: grid;
  gap: 10px;
}

.chip-title {
  font-size: 14px;
  font-weight: 600;
  color: #102a43;
}

.chip-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.empty-inline {
  font-size: 12px;
  color: #94a3b8;
}

.log-item {
  padding: 14px 16px;
  border-radius: 16px;
  background: #f8fafc;
  border: 1px solid rgba(15, 23, 42, 0.08);
}

.log-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
}

.selector {
  width: 100%;
}

.permission-groups {
  display: grid;
  gap: 16px;
  max-height: 520px;
  overflow: auto;
  padding-right: 6px;
}

.permission-group {
  padding: 16px;
  border-radius: 18px;
  background: linear-gradient(180deg, rgba(248, 250, 252, 0.9), rgba(241, 245, 249, 0.95));
  border: 1px solid rgba(15, 23, 42, 0.08);
}

.group-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.group-head h3 {
  margin: 0;
  font-size: 16px;
  color: #102a43;
}

.group-head p {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: #64748b;
}

.group-count {
  flex-shrink: 0;
  align-self: flex-start;
  padding: 4px 10px;
  border-radius: 999px;
  background: rgba(15, 118, 110, 0.12);
  color: #0f766e;
  font-size: 12px;
  font-weight: 600;
}

.permission-list {
  display: grid;
  gap: 12px;
  max-height: 420px;
  overflow: auto;
}

.permission-item {
  margin-right: 0;
  padding: 12px 14px;
  border-radius: 14px;
  border: 1px solid rgba(15, 23, 42, 0.08);
  background: #f8fafc;
}

.permission-name {
  display: block;
  font-weight: 600;
  color: #102a43;
}

.permission-code {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  color: #64748b;
}

.permission-meta {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: #94a3b8;
}

.actions {
  display: flex;
  justify-content: flex-end;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}

.summary-card {
  border-radius: 18px;
}

.summary-label {
  display: block;
  margin-bottom: 8px;
  color: #64748b;
}

.summary-card strong {
  font-size: 28px;
  color: #102a43;
}

@media (max-width: 960px) {
  .insight-grid,
  .grid,
  .summary-grid {
    grid-template-columns: 1fr;
  }

  .hero-card,
  .group-head,
  .log-top {
    flex-direction: column;
  }
}
</style>
