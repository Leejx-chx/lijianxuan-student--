import axios, { type AxiosInstance } from 'axios'

/**
 * Axios 实例与统一拦截器。
 * - 请求：自动携带 JWT
 * - 响应：解包后端统一 Result 结构，非 0 code 统一抛错
 */
const request: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api',
  timeout: 15000
})

function clearAuthStorage() {
  localStorage.removeItem('token')
  localStorage.removeItem('username')
  localStorage.removeItem('displayName')
  localStorage.removeItem('role')
  localStorage.removeItem('supplierId')
}

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  const username = localStorage.getItem('username')
  const role = localStorage.getItem('role')
  const supplierId = localStorage.getItem('supplierId')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  if (username) {
    config.headers['X-Username'] = username
  }
  if (role) {
    config.headers['X-Role'] = role
  }
  if (supplierId) {
    config.headers['X-Supplier-Id'] = supplierId
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code !== 0) {
      if ((res.code === 2001 || res.code === 2004) && window.location.pathname !== '/login') {
        clearAuthStorage()
        window.location.href = '/login'
      }
      // TODO: 接入 ElMessage 统一错误提示；401 跳转登录
      return Promise.reject(new Error(res.message || 'Error'))
    }
    return res.data
  },
  (error) => Promise.reject(error)
)

export default request
