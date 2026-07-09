import { onBeforeUnmount, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const DEFAULT_INTERVAL = 15000
const PERMISSION_REFRESH_EVENT = 'scm-permissions-updated'

export function usePermissionSync(requiredPermissions: string[] = [], fallbackPath = '/dashboard') {
  const router = useRouter()
  const userStore = useUserStore()
  let timer: number | undefined

  const verify = async (silent = false) => {
    if (!userStore.token) return
    const latest = await userStore.refreshPermissions()
    if (!requiredPermissions.length) return latest

    const allowed = requiredPermissions.some((permission) => userStore.hasPermission(permission))
    if (!allowed) {
      if (!silent) {
        ElMessage.warning('当前账号权限已变更，已为你切换到可访问页面')
      }
      router.replace(userStore.hasRole('SUPPLIER') ? '/portal' : fallbackPath)
    }
    return latest
  }

  const handlePermissionRefresh = () => {
    verify(true).catch(() => undefined)
  }

  onMounted(() => {
    verify(true)
    window.addEventListener(PERMISSION_REFRESH_EVENT, handlePermissionRefresh)
    timer = window.setInterval(() => {
      verify(false).catch(() => undefined)
    }, DEFAULT_INTERVAL)
  })

  onBeforeUnmount(() => {
    window.removeEventListener(PERMISSION_REFRESH_EVENT, handlePermissionRefresh)
    if (timer) {
      window.clearInterval(timer)
    }
  })

  return { verifyPermissions: verify }
}

export function emitPermissionRefresh() {
  window.dispatchEvent(new Event(PERMISSION_REFRESH_EVENT))
}
