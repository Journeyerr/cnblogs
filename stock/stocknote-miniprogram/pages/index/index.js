const api = require('../../utils/api')
const auth = require('../../utils/auth')
const util = require('../../utils/util')
const chart = require('../../utils/chart')

function pad2(n) { return n < 10 ? '0' + n : '' + n }
function currentTimeText() {
  const d = new Date()
  return pad2(d.getHours()) + ':' + pad2(d.getMinutes()) + ':' + pad2(d.getSeconds())
}

Page({
  data: {
    summary: {}, monthly: [], byInst: [], recent: { trades: [], reviews: [] },
    winRate: '0.0', activeTab: 'trades', util, currentTime: currentTimeText()
  },
  onLoad() {
    if (!auth.isLogin()) { wx.reLaunch({ url: '/pages/login/login' }); return }
    this.startClock()
  },
  onShow() { this.startClock(); this.load() },
  onHide() { this.stopClock() },
  onUnload() { this.stopClock() },
  onPullDownRefresh() { this.load().then(() => wx.stopPullDownRefresh()) },
  async load() {
    try {
      const [s, m, i, r] = await Promise.all([
        api.dashboard.summary(), api.dashboard.monthly(), api.dashboard.byInstrument(), api.dashboard.recent(5)
      ])
      const summary = s || {}
      this.setData({
        summary, monthly: m || [], byInst: i || [], recent: r || { trades: [], reviews: [] },
        winRate: ((summary.winRate || 0) * 100).toFixed(1)
      }, () => this.draw())
    } catch (e) { util.toast(e.message) }
  },
  draw() {
    if (this.data.monthly.length) {
      this.createSelectorQuery().select('#monthlyChart').fields({ node: true, size: true }).exec((res) => {
        if (res[0] && res[0].node) {
          res[0].node.__rect = { width: res[0].width, height: res[0].height }
          chart.drawBars(res[0].node, this.data.monthly.map(x => ({ label: x.month, value: x.pnl })))
        }
      })
    }
    if (this.data.byInst.length) {
      this.createSelectorQuery().select('#instrumentChart').fields({ node: true, size: true }).exec((res) => {
        if (res[0] && res[0].node) {
          res[0].node.__rect = { width: res[0].width, height: res[0].height }
          chart.drawBars(res[0].node, this.data.byInst.map(x => ({ label: x.name || x.code, value: x.pnl })))
        }
      })
    }
  },
  startClock() {
    this.updateCurrentTime()
    if (!this.timeTimer) this.timeTimer = setInterval(() => this.updateCurrentTime(), 1000)
  },
  stopClock() {
    if (this.timeTimer) { clearInterval(this.timeTimer); this.timeTimer = null }
  },
  updateCurrentTime() { this.setData({ currentTime: currentTimeText() }) },
  switchTab(e) { this.setData({ activeTab: e.currentTarget.dataset.tab }) },
  goTrade(e) { wx.navigateTo({ url: '/pages/trade-detail/trade-detail?id=' + e.currentTarget.dataset.id }) },
  goReview(e) { wx.navigateTo({ url: '/pages/review-detail/review-detail?id=' + e.currentTarget.dataset.id }) }
})
