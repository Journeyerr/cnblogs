import axios from 'axios'
import { useAuthStore } from '@/stores/auth'

const isDev = Boolean((import.meta as any).env?.DEV)
const http = axios.create({
  baseURL: isDev ? '/api' : 'https://stockapi.echophp.top/api',
  timeout: 10000
})

let refreshing: Promise<boolean> | null = null

http.interceptors.request.use(cfg => {
  const store = useAuthStore()
  if (cfg.url === '/auth/refresh') {
    if (store.refreshToken) {
      cfg.headers = { ...(cfg.headers as any), 'X-Refresh-Token': store.refreshToken }
    }
  } else if (store.accessToken) {
    cfg.headers = { ...(cfg.headers as any), Authorization: `Bearer ${store.accessToken}` }
  }
  return cfg
})

http.interceptors.response.use(
  r => r.data,
  async err => {
    const store = useAuthStore()
    const cfg: any = err.config || {}
    if (err.response?.status === 401 && !cfg._retry && cfg.url !== '/auth/refresh') {
      cfg._retry = true
      if (!store.refreshToken) {
        store.logout()
        window.location.href = '/login'
        return Promise.reject(err)
      }
      if (!refreshing) {
        refreshing = http.post('/auth/refresh')
          .then((r: any) => {
            store.setTokens(r.data.accessToken, r.data.refreshToken || store.refreshToken)
            return true
          })
          .catch(() => false)
          .finally(() => { refreshing = null })
      }
      if (await refreshing) return http(cfg)
      store.logout()
      window.location.href = '/login'
    }
    return Promise.reject(err)
  }
)

export default http
