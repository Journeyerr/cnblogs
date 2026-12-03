const auth = require('./auth')

// 生产环境 API 域名；微信小程序后台需配置 request/uploadFile 合法域名
const BASE_URL = 'https://stockapi.echophp.top/api'

let refreshing = null

function request(options) {
  const { url, method = 'GET', data, header = {}, isRefresh = false, retry = false } = options
  return new Promise((resolve, reject) => {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, header)
    if (isRefresh) {
      const rt = auth.getRefresh()
      if (rt) headers['X-Refresh-Token'] = rt
    } else {
      const at = auth.getAccess()
      if (at) headers.Authorization = 'Bearer ' + at
    }
    wx.request({
      url: BASE_URL + url,
      method,
      data,
      header: headers,
      timeout: 10000,
      success: async (res) => {
        const body = res.data || {}
        if (res.statusCode === 200 && body.code === 0) {
          resolve(body.data)
          return
        }
        if (res.statusCode === 401 && !isRefresh && !retry) {
          if (!refreshing) {
            refreshing = request({ url: '/auth/refresh', method: 'POST', isRefresh: true })
              .then((d) => { auth.setTokens(d); return true })
              .catch(() => false)
              .finally(() => { refreshing = null })
          }
          if (await refreshing) {
            request(Object.assign({}, options, { retry: true })).then(resolve, reject)
            return
          }
          auth.clear()
          wx.reLaunch({ url: '/pages/login/login' })
          reject(new Error('登录已过期'))
          return
        }
        reject(new Error(body.message || ('请求失败(' + res.statusCode + ')')))
      },
      fail: (err) => reject(new Error(err.errMsg || '网络异常'))
    })
  })
}

function get(url, data) { return request({ url, method: 'GET', data }) }
function post(url, data) { return request({ url, method: 'POST', data }) }
function put(url, data) { return request({ url, method: 'PUT', data }) }
function del(url, data) { return request({ url, method: 'DELETE', data }) }

function upload(filePath, bizType, bizId) {
  return new Promise((resolve, reject) => {
    const at = auth.getAccess()
    wx.uploadFile({
      url: BASE_URL + '/attachments/upload',
      filePath,
      name: 'file',
      formData: { bizType, bizId: String(bizId || 0) },
      header: at ? { Authorization: 'Bearer ' + at } : {},
      success: (res) => {
        let body
        try { body = JSON.parse(res.data) } catch (e) { reject(new Error('上传返回解析失败')); return }
        if (body.code === 0) resolve(body.data)
        else reject(new Error(body.message || '上传失败'))
      },
      fail: (err) => reject(new Error(err.errMsg || '上传失败'))
    })
  })
}

module.exports = {
  BASE_URL, request, get, post, put, del, upload,
  login: (username, password) => post('/auth/login', { username, password }),
  logout: () => post('/auth/logout'),
  dashboard: {
    summary: () => get('/dashboard/summary'),
    monthly: (year) => get('/dashboard/monthly-pnl', year ? { year } : {}),
    byInstrument: () => get('/dashboard/pnl-by-instrument'),
    recent: (limit = 5) => get('/dashboard/recent', { limit })
  },
  positions: {
    list: () => get('/positions'),
    clear: (instrumentId, data) => post('/positions/' + instrumentId + '/clear', data)
  },
  trades: {
    page: (params) => get('/trades', params),
    get: (id) => get('/trades/' + id),
    create: (data) => post('/trades', data),
    update: (id, data) => put('/trades/' + id, data),
    remove: (id) => del('/trades/' + id),
    reviews: (id) => get('/trades/' + id + '/reviews'),
    recognize: (imageUrl) => post('/trades/recognize', { imageUrl })
  },
  reviews: {
    page: (params) => get('/reviews', params),
    get: (id) => get('/reviews/' + id),
    create: (data) => post('/reviews', data),
    update: (id, data) => put('/reviews/' + id, data),
    remove: (id) => del('/reviews/' + id)
  },
  behaviorTags: {
    list: (direction) => get('/behavior-tags', direction ? { direction } : {}),
    confirm: (id) => post('/behavior-tags/records/' + id + '/confirm'),
    ignore: (id) => post('/behavior-tags/records/' + id + '/ignore')
  },
  analytics: { tradingStyle: () => get('/analytics/trading-style') },
  attachments: {
    list: (bizType, bizId) => get('/attachments', { bizType, bizId }),
    remove: (id) => del('/attachments/' + id),
    upload
  },
  instruments: {
    search: (q, limit = 20) => get('/instruments/search', { q, limit }),
    detail: (code) => get('/instruments/' + code),
    klines: (code, limit = 120) => get('/instruments/' + code + '/klines', { limit })
  },
  watchlist: {
    list: () => get('/watchlist'),
    add: (instrumentCode) => post('/watchlist', { instrumentCode }),
    remove: (id) => del('/watchlist/' + id)
  },
  users: {
    list: () => get('/users'),
    create: (data) => post('/users', data)
  },
  exportTrades: (params) => get('/export/trades.csv', params),
  exportReviews: (params) => get('/export/reviews.csv', params)
}
