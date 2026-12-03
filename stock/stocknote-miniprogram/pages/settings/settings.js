const api = require('../../utils/api')
const auth = require('../../utils/auth')
const util = require('../../utils/util')

Page({
  data: { users: [], newUser: '', newPwd: '' },
  onLoad() { if (!auth.isLogin()) { wx.reLaunch({ url: '/pages/login/login' }); return } },
  onShow() { this.loadUsers() },
  async loadUsers() {
    try { this.setData({ users: await api.users.list() || [] }) }
    catch (e) { util.toast(e.message) }
  },
  onUser(e) { this.setData({ newUser: e.detail.value }) },
  onPwd(e) { this.setData({ newPwd: e.detail.value }) },
  async createUser() {
    if (!this.data.newUser || !this.data.newPwd) { util.toast('请输入用户名和密码'); return }
    try {
      await api.users.create({ username: this.data.newUser, password: this.data.newPwd })
      this.setData({ newUser: '', newPwd: '' })
      util.toast('已创建', 'success')
      this.loadUsers()
    } catch (e) { util.toast(e.message) }
  },
  goWatchlist() { wx.navigateTo({ url: '/pages/watchlist/watchlist' }) },
  goInstruments() { wx.navigateTo({ url: '/pages/instruments/instruments' }) },
  goStyle() { wx.navigateTo({ url: '/pages/style/style' }) },
  async exportTrades() { this.export(api.BASE_URL + '/export/trades.csv') },
  async exportReviews() { this.export(api.BASE_URL + '/export/reviews.csv') },
  export(url) {
    wx.showLoading({ title: '导出中' })
    wx.request({
      url, header: { Authorization: 'Bearer ' + auth.getAccess() }, responseType: 'arraybuffer',
      success: (res) => {
        const fs = wx.getFileSystemManager()
        const path = wx.env.USER_DATA_PATH + '/export.csv'
        fs.writeFileSync(path, res.data, 'binary')
        wx.shareFileMessage({
          filePath: path,
          fileName: 'stocknote-export.csv',
          success: () => {},
          fail: () => util.toast('已导出，可在小程序文件中查看')
        })
      },
      fail: () => util.toast('导出失败'),
      complete: () => wx.hideLoading()
    })
  },
  async doLogout() {
    if (!await util.confirm('确认退出登录？', '退出')) return
    try { await api.logout() } catch (e) { /* 忽略 */ }
    auth.clear()
    wx.reLaunch({ url: '/pages/login/login' })
  }
})
