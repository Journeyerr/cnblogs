const api = require('../../utils/api')
const auth = require('../../utils/auth')
const util = require('../../utils/util')

Page({
  data: { rows: [], page: 1, size: 20, loaded: false },
  onLoad() { if (!auth.isLogin()) { wx.reLaunch({ url: '/pages/login/login' }); return } },
  onShow() { this.reload() },
  onPullDownRefresh() { this.reload().then(() => wx.stopPullDownRefresh()) },
  reload() { this.setData({ page: 1 }); return this.load(true) },
  loadMore() { this.setData({ page: this.data.page + 1 }); return this.load(false) },
  async load(reset) {
    try {
      const r = await api.reviews.page({ page: this.data.page, size: this.data.size }) || { records: [] }
      this.setData({ rows: reset ? r.records : this.data.rows.concat(r.records), loaded: true })
    } catch (e) { util.toast(e.message); this.setData({ loaded: true }) }
  },
  goDetail(e) { wx.navigateTo({ url: '/pages/review-detail/review-detail?id=' + e.currentTarget.dataset.id }) },
  goNew() { wx.navigateTo({ url: '/pages/review-form/review-form' }) }
})
