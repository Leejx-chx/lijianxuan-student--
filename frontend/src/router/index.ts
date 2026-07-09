import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'

/**
 * 路由表。对应 #70883740「角色分配与登录」：
 * - /login                 登录页
 * - /  → MainLayout        采购员 / 管理员的主框架，默认进 /dashboard
 * - /portal                供应商门户（独立布局）
 *
 * 其余业务模块（供应商管理、合同管理、智能检索等）后续迭代在 children 下补充。
 */
const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '系统主页', permission: 'dashboard:view' }
      },
      {
        // 企业管理者专属：决策看板（只读，供应链/合同风险全局概览）
        path: 'executive',
        name: 'ExecutiveDashboard',
        component: () => import('@/views/executive/ExecutiveDashboardView.vue'),
        meta: { title: '决策看板', roles: ['EXECUTIVE', 'ADMIN'], permission: 'dashboard:executive:view' }
      },
      {
        path: 'dashboard/qualification-warnings',
        name: 'QualificationWarningDetail',
        component: () => import('@/views/dashboard/QualificationWarningDetailView.vue'),
        meta: { title: '资质预警明细', permission: 'dashboard:view' }
      },
      // —— 以下为共用外壳下的占位路由 ——
      // 各模块负责人实现时，把对应 component 换成自己的业务页面即可；
      // 外壳/菜单/主题色会自动继承，路由路径需与侧边栏 index 保持一致。
      {
        path: 'supplier',
        name: 'Supplier',
        component: () => import('@/views/supplier/SupplierListView.vue'),
        meta: { title: '供应商管理', owner: '周江 / 吴子桐', permission: 'supplier:view' }
      },
      {
        // 供应商详情 / 风险画像（US-1.3）
        path: 'supplier/:id',
        name: 'SupplierDetail',
        component: () => import('@/views/supplier/SupplierDetailView.vue'),
        meta: { title: '供应商详情', owner: '周江 / 吴子桐', permission: 'supplier:view' }
      },
      {
        // 资质上传与 AI 识别（US-1.2）
        path: 'supplier/:id/qualification',
        name: 'SupplierQualification',
        component: () => import('@/views/supplier/QualificationView.vue'),
        meta: { title: '资质上传与识别', owner: '周江 / 吴子桐', permission: 'supplier:view' }
      },
      {
        path: 'contract',
        name: 'Contract',
        component: () => import('@/views/contract/ContractListView.vue'),
        meta: { title: '合同中心', owner: '陈家玮 / 赵泽全 / 邢奕洋', permissions: ['contract:view', 'contract:view:self'] }
      },
      {
        path: 'contract/:id',
        name: 'ContractDetail',
        component: () => import('@/views/contract/ContractDetailView.vue'),
        meta: { title: '合同详情', owner: '陈家玮 / 赵泽全 / 邢奕洋', permissions: ['contract:view', 'contract:view:self'] }
      },
      {
        path: 'system/user',
        name: 'SystemUser',
        component: () => import('@/views/system/PermissionConfigView.vue'),
        meta: { title: '用户管理', owner: '邢奕洋', permission: 'system:rbac:manage' }
      },
      {
        path: 'system/config',
        name: 'SystemConfig',
        component: () => import('@/views/system/SystemConfigView.vue'),
        meta: { title: '系统设置', owner: '系统管理员' }
      },
      {
        path: 'profile',
        name: 'ProfileCenter',
        component: () => import('@/views/system/ProfileCenterView.vue'),
        meta: { title: '个人中心', owner: '项目组' }
      },
      {
        // 70883744 关键操作审计与追溯 · 赵泽全
        // ⚠️ 菜单入口需团队协调统一改 MainLayout.vue，在此之前管理员可直接访问 URL
        path: 'system/audit-logs',
        name: 'SystemAuditLogs',
        component: () => import('@/views/system/AuditLogView.vue'),
        meta: { title: '审计日志', owner: '赵泽全' }
      },
      {
        path: 'support',
        name: 'Support',
        component: () => import('@/views/common/PlaceholderView.vue'),
        meta: { title: '技术支持', owner: '项目组' }
      }
    ]
  },
  {
    path: '/portal',
    name: 'SupplierPortal',
    component: () => import('@/views/portal/SupplierPortalView.vue'),
    meta: { title: '供应商门户', portal: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

/**
 * 全局前置守卫：登录态校验 + 按角色纠偏。
 *
 * 思路（就是几个 if-else）：
 *  1. 去登录页 → 放行。
 *  2. 没登录（无 token）→ 踢回登录页。
 *  3. 已登录但角色和页面不匹配 → 纠偏到该角色应去的页面。
 */
router.beforeEach((to) => {
  const userStore = useUserStore()
  const loggedIn = !!userStore.token
  const isSupplier = userStore.hasRole('SUPPLIER')
  const supplierAllowedPaths = ['/portal', '/contract']
  const supplierCanAccess = supplierAllowedPaths.some((path) => to.path === path || to.path.startsWith(`${path}/`))

  // 1. 登录页放行
  if (to.path === '/login') {
    return true
  }

  // 2. 未登录，统一回登录页
  if (!loggedIn) {
    return '/login'
  }

  if (!userStore.permissionsLoaded) {
    return userStore
      .refreshPermissions()
      .then(() => true)
      .catch(() => '/login')
  }

  // 3. 按角色纠偏
  //    供应商只能进门户；进了别的内页就纠偏到 /portal
  if (isSupplier && !supplierCanAccess) {
    return '/portal'
  }
  //    非供应商不应进供应商门户；纠偏到系统主页
  if (!isSupplier && to.meta.portal) {
    return '/dashboard'
  }
  //    企业管理者的主页是决策看板；进默认系统主页时纠偏到 /executive
  if (userStore.hasRole('EXECUTIVE') && to.path === '/dashboard') {
    return '/executive'
  }

  const requiredPermissions = Array.isArray(to.meta.permissions)
    ? to.meta.permissions.filter((item): item is string => typeof item === 'string' && item.length > 0)
    : typeof to.meta.permission === 'string'
      ? [to.meta.permission]
      : []
  if (requiredPermissions.length && !requiredPermissions.some((permission) => userStore.hasPermission(permission))) {
    if (isSupplier) {
      return '/portal'
    }
    if (userStore.hasPermission('dashboard:executive:view')) {
      return '/executive'
    }
    if (userStore.hasPermission('dashboard:view')) {
      return '/dashboard'
    }
    return false
  }

  return true
})

export default router
