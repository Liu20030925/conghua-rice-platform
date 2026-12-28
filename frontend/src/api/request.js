import axios from 'axios'
import { ElMessage } from 'element-plus/es/components/message/index'
import router from '../router'
import { useUserStore } from '../store/user'
import { trackEnd, trackStart } from '../utils/pageGate'

const request = axios.create({
  baseURL: '/api',
  timeout: 60000
})

request.interceptors.request.use((config) => {
  // 记一笔在途请求：换页幕布要等这批请求安静下来才拉开
  trackStart()
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = 'Bearer ' + token
  return config
})

/** 统一登出：同步 Pinia 状态（否则导航栏会残留已登录信息）并带上回跳地址 */
function forceLogout(message) {
  try {
    useUserStore().logout()
  } catch {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }
  ElMessage.error(message || '请先登录')
  const current = router.currentRoute.value
  if (current.path !== '/login') {
    router.push({ path: '/login', query: { redirect: current.fullPath } })
  }
}

request.interceptors.response.use(
  (resp) => {
    trackEnd()
    const res = resp.data
    if (res.code === 200) return res.data
    if (res.code === 401) {
      forceLogout(res.message)
    } else if (res.code === 403) {
      ElMessage.error(res.message || '无权限访问')
    } else {
      ElMessage.error(res.message || '请求失败')
    }
    return Promise.reject(new Error(res.message || '请求失败'))
  },
  (err) => {
    trackEnd()
    /* 用户主动取消的请求（停止问答等）静默处理，不弹错误提示 */
    if (axios.isCancel?.(err) || err?.code === 'ERR_CANCELED' || err?.name === 'CanceledError') {
      return Promise.reject(err)
    }
    // 真正的 HTTP 401（网关/反代/Spring 安全层直接返回）也要清登录态，不能只弹"网络错误"
    if (err.response?.status === 401) {
      forceLogout(err.response?.data?.message)
      return Promise.reject(err)
    }
    ElMessage.error(err.response?.data?.message || '网络错误')
    return Promise.reject(err)
  }
)

export default request
