const api = require('../../utils/api')
const auth = require('../../utils/auth')
const util = require('../../utils/util')
const chart = require('../../utils/chart')

Page({
  data: { data: { summary: {}, processBands: [], ruleStats: [], emotionStats: [], sellReasonStats: [], quadrants: [] }, topTags: [], trendData: [] },
  onLoad() { if (!auth.isLogin()) { wx.reLaunch({ url: '/pages/login/login' }); return } },
  onShow() { this.load() },
  onPullDownRefresh() { this.load().then(() => wx.stopPullDownRefresh()) },
  async load() {
    try {
      const d = await api.analytics.tradingStyle() || {}
      this.setData({
        data: d,
        topTags: (d.tagStats || []).slice(0, 8),
        trendData: (d.trends || []).map(t => ({ label: t.month, value: t.avgProcessScore }))
      }, () => {
        if (this.data.trendData.length) {
          this.createSelectorQuery().select('#trendChart').fields({ node: true, size: true }).exec((res) => {
            if (res[0] && res[0].node) {
              res[0].node.__rect = { width: res[0].width, height: res[0].height }
              chart.drawLine(res[0].node, this.data.trendData)
            }
          })
        }
      })
    } catch (e) { util.toast(e.message) }
  }
})
