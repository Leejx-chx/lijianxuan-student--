<template>
  <div class="login-wrap">
    <div class="login-box">
      <!-- 品牌区：Logo + 系统全称 + Slogan（位于深色背景上，白字） -->
      <div class="brand">
        <div class="logo-box">
          <el-icon><Share /></el-icon>
        </div>
        <h1 class="brand-title">智能供应链核心管理与 AI 赋能平台</h1>
        <p class="brand-sub">AI 赋能的供应商风险与合同智能管理</p>
      </div>

      <!-- 登录卡片 -->
      <el-card class="login-card" shadow="never">
        <!-- 登录表单：ref 用于提交前触发校验 -->
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="onSubmit">
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入您的用户名"
              size="large"
              :prefix-icon="User"
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入您的密码"
              size="large"
              show-password
              :prefix-icon="Lock"
            />
          </el-form-item>

          <!-- 记住我 / 忘记密码（记住我仅记忆用户名，忘记密码为预留入口） -->
          <div class="form-extra">
            <el-checkbox v-model="remember">记住我</el-checkbox>
            <el-link type="primary" underline="never" @click="onForgot">忘记密码?</el-link>
          </div>

          <el-button
            type="primary"
            size="large"
            class="login-btn"
            :loading="loading"
            @click="onSubmit"
          >
            登录平台
          </el-button>
        </el-form>
      </el-card>

      <!-- 底部：演示账号提示（接真实后端后删除）+ 版权 -->
      <div class="login-foot">
        <p class="test-hint">
          测试账号：管理员 admin ｜ 采购员 purchaser ｜ 供应链管理人员 manager ｜ 企业管理者 executive ｜ 供应商 supplier · 密码均为 123456
        </p>
        <p class="copyright">© 2026 SmartChain AI · 第 11 组. 版权所有</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Lock, Share } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
// 记住我：仅在前端记忆用户名，纯展示用，不影响登录逻辑
const remember = ref(false)

const form = reactive({
  username: localStorage.getItem('rememberedUser') ?? '',
  password: ''
})

// 表单校验规则：用户名、密码都不能为空（验收标准里的基础校验）
const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

/** 点击登录：先校验，再调用 store.login，最后按角色跳转 */
async function onSubmit() {
  if (!formRef.value) return
  // 1. 表单校验，不通过会在输入框下方显示红字
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    // 2. 调用登录（真实后端或假登录，由 USE_REAL_API 开关决定）；账号密码不对会抛错
    await userStore.login(form.username, form.password)

    // 记住我：记忆用户名（仅前端便利功能）
    if (remember.value) {
      localStorage.setItem('rememberedUser', form.username)
    } else {
      localStorage.removeItem('rememberedUser')
    }

    // 3. 按角色跳转：供应商进门户，企业管理者进决策看板，其余进系统主页
    if (userStore.hasRole('SUPPLIER')) {
      router.push('/portal')
    } else if (userStore.hasRole('EXECUTIVE')) {
      router.push('/executive')
    } else {
      router.push('/dashboard')
    }
    ElMessage.success('登录成功')
  } catch (e) {
    // 验收标准③：错误密码提示「用户名或密码错误」
    ElMessage.error((e as Error).message || '用户名或密码错误')
  } finally {
    loading.value = false
  }
}

/** 忘记密码：预留入口，本迭代暂不实现找回流程 */
function onForgot() {
  ElMessage.info('请联系系统管理员重置密码（找回流程为后续扩展点）')
}
</script>

<style scoped>
/* 深色全屏背景，仅登录页使用（详见前端 UI 设计规范 2.3） */
.login-wrap {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
}
.login-box {
  width: 400px;
  max-width: 100%;
}

/* 品牌区 */
.brand {
  text-align: center;
  margin-bottom: 20px;
}
.logo-box {
  width: 56px;
  height: 56px;
  margin: 0 auto 14px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #2563eb 0%, #7c3aed 100%);
  box-shadow: 0 6px 16px rgba(37, 99, 235, 0.35);
}
.logo-box .el-icon {
  font-size: 28px;
  color: #fff;
}
.brand-title {
  margin: 0 0 6px;
  font-size: 20px;
  font-weight: 600;
  color: #f8fafc;
}
.brand-sub {
  margin: 0;
  font-size: 13px;
  color: #94a3b8;
}

/* 登录卡片 */
.login-card {
  border: none;
  border-radius: 16px;
  background: #ffffff;
}
.login-card :deep(.el-card__body) {
  padding: 28px 28px 24px;
}

/* 记住我 / 忘记密码 一行 */
.form-extra {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: -6px 0 18px;
}

/* 渐变主按钮 */
.login-btn {
  width: 100%;
  border: none;
  font-size: 15px;
  letter-spacing: 2px;
  background: linear-gradient(135deg, #2563eb 0%, #7c3aed 100%);
}
.login-btn:hover {
  opacity: 0.92;
  background: linear-gradient(135deg, #2563eb 0%, #7c3aed 100%);
}

/* 底部提示 */
.login-foot {
  margin-top: 22px;
  text-align: center;
}
.test-hint {
  margin: 0 0 8px;
  font-size: 12px;
  color: #94a3b8;
}
.copyright {
  margin: 0;
  font-size: 12px;
  color: #64748b;
}
</style>
