const api = require('../../utils/api')
const auth = require('../../utils/auth')
const util = require('../../utils/util')

Page({
  data: {
    rows: [], page: 1, size: 20, keyword: '', direction: '',
    dirs: [{ key: '', label: '全部' }, { key: 'BUY', label: '买入' }, { key: 'SELL', label: '卖出' }],
    loaded: false
  },
  onLoad() { if (!auth.isLogin()) { wx.reLaunch({ url: '/pages/login/login' }); return } },
  onShow() { this.reload() },
  onPullDownRefresh() { this.reload().then(() => wx.stopPullDownRefresh()) },
  onKeyword(e) { this.setData({ keyword: e.detail.value }) },
  setDir(e) { this.setData({ direction: e.currentTarget.dataset.dir }, () => this.reload()) },
  reload() { this.setData({ page: 1 }); return this.load(true) },
  loadMore() { this.setData({ page: this.data.page + 1 }); return this.load(false) },
  async load(reset) {
    try {
      const r = await api.trades.page({
        page: this.data.page, size: this.data.size,
        keyword: this.data.keyword, direction: this.data.direction
      }) || { records: [] }
      this.setData({ rows: reset ? r.records : this.data.rows.concat(r.records), loaded: true })
    } catch (e) { util.toast(e.message); this.setData({ loaded: true }) }
  },
  goDetail(e) { wx.navigateTo({ url: '/pages/trade-detail/trade-detail?id=' + e.currentTarget.dataset.id }) }
})
