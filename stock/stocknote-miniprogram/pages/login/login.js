const api = require('../../utils/api')
const auth = require('../../utils/auth')
const util = require('../../utils/util')

Page({
  data: { username: '', password: '', loading: false },
  onLoad() {
    if (require('../../utils/auth').isLogin()) wx.switchTab({ url: '/pages/index/index' })
  },
  onUser(e) { this.setData({ username: e.detail.value }) },
  onPwd(e) { this.setData({ password: e.detail.value }) },
  async doLogin() {
    const { username, password } = this.data
    if (!username || !password) { util.toast('请输入用户名和密码'); return }
    this.setData({ loading: true })
    try {
      const data = await api.login(username, password)
      auth.setTokens(data)
      wx.reLaunch({ url: '/pages/index/index' })
    } catch (e) {
      util.toast(e.message)
    } finally {
      this.setData({ loading: false })
    }
  }
})
