import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { MOCK_ACCOUNTS, type Role } from '@/mock/accounts'
import { USE_REAL_API } from '@/api/config'
import { loginApi } from '@/api/auth'
import { fetchCurrentPermissions, fetchRbacCurrentProfile } from '@/api/rbacService'

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem('token') ?? '')
  const username = ref<string>(localStorage.getItem('username') ?? '')
  const displayName = ref<string>(localStorage.getItem('displayName') ?? '')
  const role = ref<Role | ''>((localStorage.getItem('role') as Role) ?? '')
  const roleCodes = ref<string[]>(JSON.parse(localStorage.getItem('roleCodes') ?? '[]'))
  const supplierId = ref<string>(localStorage.getItem('supplierId') ?? '')
  const permissions = ref<string[]>(JSON.parse(localStorage.getItem('permissions') ?? '[]'))
  const dataScopes = ref<string[]>(JSON.parse(localStorage.getItem('dataScopes') ?? '[]'))
  const permissionsLoaded = ref<boolean>(permissions.value.length > 0)

  const isSupplier = computed(() => hasRole('SUPPLIER'))
  const isAdmin = computed(() => hasRole('ADMIN'))
  const isExecutive = computed(() => hasRole('EXECUTIVE'))

  async function login(inputName: string, inputPwd: string): Promise<Role> {
    if (USE_REAL_API) {
      const data = await loginApi(inputName, inputPwd)
      setSession(data.token, data.username, data.displayName, data.role, data.supplierId ?? '')
      await refreshPermissions()
      return role.value as Role
    }

    const matched = MOCK_ACCOUNTS.find(
      (acc) => acc.username === inputName && acc.password === inputPwd
    )
    if (!matched) {
      throw new Error('用户名或密码错误')
    }
    const fakeToken = 'mock-token-' + matched.username
    setSession(fakeToken, matched.username, matched.displayName, matched.role, matched.username === 'supplier' ? '1' : '')
    roleCodes.value = [matched.role]
    permissions.value = []
    dataScopes.value = []
    localStorage.setItem('roleCodes', JSON.stringify(roleCodes.value))
    localStorage.setItem('permissions', '[]')
    localStorage.setItem('dataScopes', '[]')
    return matched.role
  }

  function setSession(t: string, name: string, display: string, r: Role, sid = '') {
    token.value = t
    username.value = name
    displayName.value = display
    role.value = r
    supplierId.value = sid
    localStorage.setItem('token', t)
    localStorage.setItem('username', name)
    localStorage.setItem('displayName', display)
    localStorage.setItem('role', r)
    localStorage.setItem('supplierId', sid)
  }

  async function refreshPermissions() {
    if (!USE_REAL_API || !token.value) {
      permissions.value = []
      roleCodes.value = []
      dataScopes.value = []
      localStorage.setItem('permissions', '[]')
      localStorage.setItem('roleCodes', '[]')
      localStorage.setItem('dataScopes', '[]')
      return []
    }

    const [permissionResult, profile] = await Promise.all([
      fetchCurrentPermissions(),
      fetchRbacCurrentProfile()
    ])

    permissions.value = permissionResult
    roleCodes.value = profile.roleCodes ?? []
    dataScopes.value = profile.dataScopes ?? []
    if (profile.role) {
      role.value = profile.role as Role
      localStorage.setItem('role', profile.role)
    }
    if (profile.supplierId) {
      supplierId.value = profile.supplierId
      localStorage.setItem('supplierId', profile.supplierId)
    }

    permissionsLoaded.value = true
    localStorage.setItem('permissions', JSON.stringify(permissionResult))
    localStorage.setItem('roleCodes', JSON.stringify(roleCodes.value))
    localStorage.setItem('dataScopes', JSON.stringify(dataScopes.value))
    return permissionResult
  }

  function hasPermission(permission: string) {
    if (!permission) return false
    return permissions.value.includes('*') || permissions.value.includes(permission)
  }

  function hasRole(targetRole: string) {
    if (!targetRole) return false
    return roleCodes.value.includes(targetRole) || role.value === targetRole
  }

  function logout() {
    token.value = ''
    username.value = ''
    displayName.value = ''
    role.value = ''
    roleCodes.value = []
    supplierId.value = ''
    permissions.value = []
    dataScopes.value = []
    permissionsLoaded.value = false
    localStorage.removeItem('token')
    localStorage.removeItem('username')
    localStorage.removeItem('displayName')
    localStorage.removeItem('role')
    localStorage.removeItem('roleCodes')
    localStorage.removeItem('supplierId')
    localStorage.removeItem('permissions')
    localStorage.removeItem('dataScopes')
  }

  return {
    token,
    username,
    displayName,
    role,
    roleCodes,
    supplierId,
    permissions,
    dataScopes,
    permissionsLoaded,
    isSupplier,
    isAdmin,
    isExecutive,
    login,
    logout,
    refreshPermissions,
    hasPermission,
    hasRole
  }
})
