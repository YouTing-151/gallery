import axios from 'axios'
import { ElMessage } from 'element-plus'

// 统一 axios 实例：自动带 JWT，统一处理 401/403 与业务错误
const request = axios.create({ baseURL: '/api', timeout: 15000 })

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    // 后端统一返回 { code, message, data }；silent 用于首页这类「取不到也不影响浏览」的请求
    if (body && typeof body.code !== 'undefined' && body.code !== 200) {
      if (!response.config?.silent) ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const msg = error.response?.data?.message || error.message
    if (error.config?.silent) return Promise.reject(error)
    if (status === 401) {
      localStorage.removeItem('token')
      ElMessage.error('登录已失效，请重新登录')
      if (!location.hash.includes('/login')) location.hash = '#/login'
    } else if (status === 403) {
      ElMessage.error('没有权限执行该操作')
    } else {
      ElMessage.error(msg || '网络异常')
    }
    return Promise.reject(error)
  }
)

export default request