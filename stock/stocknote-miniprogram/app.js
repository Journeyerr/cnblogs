const auth = require('./utils/auth')
const api = require('./utils/api')

App({
  globalData: { userInfo: null },
  async onLaunch() {
    if (auth.getRefresh()) {
      try {
        const data = await api.request({ url: '/auth/refresh', method: 'POST', isRefresh: true })
        auth.setTokens(data)
      } catch (e) {
        auth.clear()
      }
    }
  },
  checkLogin() {
    if (!auth.isLogin()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return false
    }
    return true
  }
})
