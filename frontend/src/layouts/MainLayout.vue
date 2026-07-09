<template>
  <el-container class="layout">
    <!-- ============ 左侧边栏 ============ -->
    <el-aside class="aside" :width="collapsed ? '64px' : '240px'">
      <!-- 品牌 -->
      <div class="brand">
        <div class="brand-logo"><el-icon><Share /></el-icon></div>
        <span v-show="!collapsed" class="brand-text">SmartChain AI</span>
      </div>

      <!-- 主菜单 -->
      <el-menu :collapse="collapsed" :default-active="activeMenu" router class="menu" :collapse-transition="false">
        <!-- 企余业管理者专属决策看板；其角色显示通用仪表盘 -->
        <el-menu-item v-if="isExecutive && canExecutiveDashboard" index="/executive">
          <el-icon><DataAnalysis /></el-icon>
          <template #title>决策看板</template>
        </el-menu-item>
        <!-- 企业管理者只看决策看板，不显示通用仪表盘 -->
        <el-menu-item v-if="!isSupplier && !isExecutive && canDashboard" index="/dashboard">
          <el-icon><Odometer /></el-icon>
          <template #title>仪表盘</template>
        </el-menu-item>
        <el-menu-item v-if="!isSupplier && canSupplier" index="/supplier">
          <el-icon><OfficeBuilding /></el-icon>
          <template #title>供应商管理</template>
        </el-menu-item>
        <el-menu-item v-if="canContract" index="/contract">
          <el-icon><Document /></el-icon>
          <template #title>合同中心</template>
        </el-menu-item>
        <el-menu-item v-if="canRbacManage" index="/system/user">
          <el-icon><User /></el-icon>
          <template #title>用户管理</template>
        </el-menu-item>
      </el-menu>

      <!-- 底部菜单：设置 / 技术支持 -->
      <div v-if="!isSupplier" class="aside-foot">
        <el-menu :collapse="collapsed" :default-active="activeMenu" router class="menu" :collapse-transition="false">
          <el-menu-item index="/profile">
            <el-icon><UserFilled /></el-icon>
            <template #title>个人中心</template>
          </el-menu-item>
          <el-menu-item v-if="isAdmin" index="/system/config">
            <el-icon><Setting /></el-icon>
            <template #title>设置</template>
          </el-menu-item>
          <el-menu-item index="/support">
            <el-icon><Service /></el-icon>
            <template #title>技术支持</template>
          </el-menu-item>
        </el-menu>
      </div>
    </el-aside>

    <el-container>
      <!-- ============ 顶栏 ============ -->
      <el-header class="header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="collapsed = !collapsed">
            <Expand v-if="collapsed" />
            <Fold v-else />
          </el-icon>
        </div>
        <div class="header-right">
          <el-badge is-dot class="hd-badge">
            <el-icon class="hd-icon"><Bell /></el-icon>
          </el-badge>
          <el-icon class="hd-icon"><QuestionFilled /></el-icon>
          <el-dropdown>
            <span class="user">
              <el-avatar :size="32" class="user-avatar">{{ avatarText }}</el-avatar>
              <span class="user-meta">
                <span class="user-name">{{ userStore.displayName || userStore.username }}</span>
                <span class="user-role">{{ roleText }}</span>
              </span>
              <el-icon class="user-caret"><CaretBottom /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="onLogout">
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- ============ 内容区 ============ -->
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import {
  Share,
  Odometer,
  DataAnalysis,
  OfficeBuilding,
  Document,
  User,
  UserFilled,
  Setting,
  Service,
  Fold,
  Expand,
  Bell,
  QuestionFilled,
  CaretBottom,
  SwitchButton
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 侧边栏收起状态
const collapsed = ref(false)

// 当前高亮菜单：取当前路由路径
const activeMenu = computed(() => route.path)

// 仅管理员可见“用户管理 / 设置”
const isAdmin = computed(() => userStore.isAdmin)
// 企业管理者：决策角色，菜单显示专属决策看板（替代通用仪表盘）
const isExecutive = computed(() => userStore.isExecutive)
const isSupplier = computed(() => userStore.isSupplier)
const canDashboard = computed(() => userStore.hasPermission('dashboard:view'))
const canExecutiveDashboard = computed(() => userStore.hasPermission('dashboard:executive:view'))
const canSupplier = computed(() => userStore.hasPermission('supplier:view'))
const canContract = computed(() => userStore.hasPermission('contract:view') || isSupplier.value)
const canRbacManage = computed(() => userStore.hasPermission('system:rbac:manage'))

// 角色英文转中文显示
const roleText = computed(() => {
  const map: Record<string, string> = {
    PURCHASER: '采购员',
    MANAGER: '供应链管理人员',
    ADMIN: '系统管理员',
    EXECUTIVE: '企业管理者',
    SUPPLIER: '供应商'
  }
  return map[userStore.role] ?? '未知'
})

// 头像取显示名首字
const avatarText = computed(() => {
  const name = userStore.displayName || userStore.username || '用'
  return name.charAt(0)
})

/** 退出登录：清空登录态并回到登录页 */
function onLogout() {
  userStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
}

/* ============ 侧边栏 ============ */
.aside {
  background: #fff;
  border-right: 1px solid var(--scm-border);
  display: flex;
  flex-direction: column;
  transition: width 0.2s;
  overflow: hidden;
}
.brand {
  height: 64px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 16px;
  border-bottom: 1px solid var(--scm-border);
  white-space: nowrap;
}
.brand-logo {
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--scm-gradient);
  color: #fff;
  font-size: 18px;
}
.brand-text {
  font-size: 17px;
  font-weight: 700;
  color: var(--scm-text);
}
.menu {
  border-right: none;
}
/* 选中态：浅蓝底 + 蓝字 + 左侧高亮条（规范 3.3） */
.menu :deep(.el-menu-item.is-active) {
  background: var(--scm-primary-tint);
  color: var(--scm-primary);
  border-left: 3px solid var(--scm-primary);
}
.menu :deep(.el-menu-item) {
  border-left: 3px solid transparent;
}
.aside-foot {
  margin-top: auto;
  border-top: 1px solid var(--scm-border);
}

/* ============ 顶栏 ============ */
.header {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid var(--scm-border);
  padding: 0 20px;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}
.collapse-btn {
  font-size: 20px;
  color: var(--scm-text-secondary);
  cursor: pointer;
}
.global-search {
  width: 320px;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 18px;
}
.hd-icon {
  font-size: 19px;
  color: var(--scm-text-secondary);
  cursor: pointer;
}
.user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}
.user-avatar {
  background: var(--scm-gradient);
  color: #fff;
  font-size: 14px;
}
.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}
.user-name {
  font-size: 14px;
  color: var(--scm-text);
}
.user-role {
  font-size: 12px;
  color: var(--scm-text-secondary);
}
.user-caret {
  font-size: 12px;
  color: var(--scm-text-secondary);
}

/* ============ 内容区 ============ */
.main {
  padding: var(--scm-page-margin);
  background: var(--scm-bg);
  overflow-y: auto;
}
</style>
