<template>
  <div class="profile-page">
    <el-row :gutter="20">
      <el-col :xs="24" :lg="10">
        <el-card shadow="never" class="profile-card">
          <div class="profile-head">
            <el-avatar :size="58" class="profile-avatar">{{ avatarText }}</el-avatar>
            <div class="profile-meta">
              <div class="profile-name">{{ profile.realName || userStore.displayName || userStore.username }}</div>
              <div class="profile-role">{{ roleText }}</div>
            </div>
          </div>

          <el-descriptions :column="1" border>
            <el-descriptions-item label="用户名">{{ profile.username || '-' }}</el-descriptions-item>
            <el-descriptions-item label="姓名">{{ profile.realName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ profile.phone || '-' }}</el-descriptions-item>
            <el-descriptions-item label="邮箱">{{ profile.email || '-' }}</el-descriptions-item>
            <el-descriptions-item label="账号状态">{{ accountStatusText }}</el-descriptions-item>
            <el-descriptions-item label="关联供应商">{{ profile.supplierId || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="14">
        <el-card shadow="never" class="profile-card">
          <template #header><span>编辑个人资料</span></template>
          <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-width="88px">
            <el-form-item label="姓名" prop="realName">
              <el-input v-model="profileForm.realName" placeholder="请输入姓名" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="profileForm.phone" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="profileSaving" @click="submitProfile">保存资料</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <el-card shadow="never" class="profile-card">
          <template #header><span>修改密码</span></template>
          <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="88px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="不少于 6 位" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="passwordSaving" @click="submitPassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { changeMyPassword, fetchMyProfile, updateMyProfile, type UserProfile } from '@/api/profileService'

const router = useRouter()
const userStore = useUserStore()
const profileFormRef = ref<FormInstance>()
const passwordFormRef = ref<FormInstance>()
const profileSaving = ref(false)
const passwordSaving = ref(false)

const profile = reactive<UserProfile>({
  userId: '',
  username: '',
  realName: '',
  phone: '',
  email: '',
  userType: '',
  accountStatus: '',
  supplierId: ''
})

const profileForm = reactive({
  realName: '',
  phone: '',
  email: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const profileRules: FormRules = {
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }]
}

const passwordRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '新密码长度不能少于 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的新密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

const roleText = computed(() => {
  const map: Record<string, string> = {
    PURCHASER: '采购员',
    ADMIN: '系统管理员',
    EXECUTIVE: '企业管理者',
    SUPPLIER: '供应商',
    MANAGER: '供应链管理人员'
  }
  return map[profile.userType] ?? profile.userType ?? '-'
})

const accountStatusText = computed(() => {
  const map: Record<string, string> = {
    ACTIVE: '正常',
    FROZEN: '冻结',
    DISABLED: '禁用'
  }
  return map[profile.accountStatus] ?? profile.accountStatus ?? '-'
})

const avatarText = computed(() => (profile.realName || userStore.displayName || userStore.username || '用').charAt(0))

async function loadProfile() {
  const data = await fetchMyProfile()
  Object.assign(profile, data)
  profileForm.realName = data.realName || ''
  profileForm.phone = data.phone || ''
  profileForm.email = data.email || ''
}

async function submitProfile() {
  if (!profileFormRef.value) return
  const valid = await profileFormRef.value.validate().catch(() => false)
  if (!valid) return

  profileSaving.value = true
  try {
    const updated = await updateMyProfile({
      realName: profileForm.realName.trim(),
      phone: profileForm.phone.trim() || undefined,
      email: profileForm.email.trim() || undefined
    })
    Object.assign(profile, updated)
    localStorage.setItem('displayName', updated.realName)
    userStore.displayName = updated.realName
    ElMessage.success('个人资料已更新')
  } catch (error) {
    ElMessage.error((error as Error).message || '更新个人资料失败')
  } finally {
    profileSaving.value = false
  }
}

async function submitPassword() {
  if (!passwordFormRef.value) return
  const valid = await passwordFormRef.value.validate().catch(() => false)
  if (!valid) return

  passwordSaving.value = true
  try {
    await changeMyPassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    passwordFormRef.value.resetFields()
    ElMessage.success('密码修改成功，请重新登录')
    userStore.logout()
    router.replace('/login')
  } catch (error) {
    ElMessage.error((error as Error).message || '修改密码失败')
  } finally {
    passwordSaving.value = false
  }
}

onMounted(() => {
  loadProfile().catch((error) => {
    ElMessage.error((error as Error).message || '加载个人资料失败')
  })
})
</script>

<style scoped>
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.profile-card {
  border-radius: 18px;
}

.profile-card + .profile-card {
  margin-top: 20px;
}

.profile-head {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 18px;
}

.profile-avatar {
  background: var(--scm-gradient);
  color: #fff;
  font-size: 20px;
}

.profile-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.profile-name {
  font-size: 22px;
  font-weight: 700;
  color: var(--scm-text);
}

.profile-role {
  font-size: 13px;
  color: var(--scm-text-secondary);
}
</style>
