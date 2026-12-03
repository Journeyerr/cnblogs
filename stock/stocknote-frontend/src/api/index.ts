import http from './http'

export const api = {
  login: (username: string, password: string) => http.post('/auth/login', { username, password }),
  logout: () => http.post('/auth/logout'),

  dashboard: {
    summary: () => http.get('/dashboard/summary'),
    monthly: (year?: number) => http.get('/dashboard/monthly-pnl', { params: { year } }),
    byInstrument: () => http.get('/dashboard/pnl-by-instrument'),
    recent: (limit = 5) => http.get('/dashboard/recent', { params: { limit } })
  },

  trades: {
    page: (params: any) => http.get('/trades', { params }),
    get: (id: number) => http.get(`/trades/${id}`),
    create: (data: any) => http.post('/trades', data),
    update: (id: number, data: any) => http.put(`/trades/${id}`, data),
    remove: (id: number) => http.delete(`/trades/${id}`),
    reviews: (id: number) => http.get(`/trades/${id}/reviews`)
  },

  positions: {
    list: () => http.get('/positions'),
    clear: (instrumentId: number, data: any) => http.post(`/positions/${instrumentId}/clear`, data)
  },

  reviews: {
    page: (params: any) => http.get('/reviews', { params }),
    get: (id: number) => http.get(`/reviews/${id}`),
    create: (data: any) => http.post('/reviews', data),
    update: (id: number, data: any) => http.put(`/reviews/${id}`, data),
    remove: (id: number) => http.delete(`/reviews/${id}`)
  },

  instruments: {
    search: (q: string, limit = 20) => http.get('/instruments/search', { params: { q, limit } }),
    detail: (code: string) => http.get(`/instruments/${code}`),
    klines: (code: string, limit = 120) => http.get(`/instruments/${code}/klines`, { params: { limit } })
  },

  watchlist: {
    list: () => http.get('/watchlist'),
    add: (code: string) => http.post('/watchlist', { instrumentCode: code }),
    remove: (id: number) => http.delete(`/watchlist/${id}`)
  },

  behaviorTags: {
    list: (direction?: string) => http.get('/behavior-tags', { params: { direction } }),
    confirm: (id: number) => http.post(`/behavior-tags/records/${id}/confirm`),
    ignore: (id: number) => http.post(`/behavior-tags/records/${id}/ignore`)
  },

  analytics: {
    tradingStyle: () => http.get('/analytics/trading-style')
  },

  users: {
    list: () => http.get('/users'),
    create: (data: any) => http.post('/users', data)
  },

  upload: (file: File, bizType: string, bizId: number) => {
    const fd = new FormData()
    fd.append('file', file)
    fd.append('bizType', bizType)
    fd.append('bizId', String(bizId))
    return http.post('/attachments/upload', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },

  attachments: {
    list: (bizType: string, bizId: number) =>
      http.get('/attachments', { params: { bizType, bizId } }),
    delete: (id: number) => http.delete(`/attachments/${id}`),
    upload: (file: File, bizType: string, bizId: number) => {
      const fd = new FormData()
      fd.append('file', file)
      fd.append('bizType', bizType)
      fd.append('bizId', String(bizId))
      return http.post('/attachments/upload', fd, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
    }
  },

  recognizeTrade: (imageUrl: string) => http.post('/trades/recognize', { imageUrl }),

  exportTrades: (params: any) => http.get('/export/trades.csv', { params, responseType: 'blob' }),
  exportReviews: (params: any) => http.get('/export/reviews.csv', { params, responseType: 'blob' })
}
