const api = require('../../utils/api')
const util = require('../../utils/util')
const chart = require('../../utils/chart')

Page({
  data: { info: {}, points: [] },
  onLoad(options) {
    this.code = options.code
    wx.setNavigationBarTitle({ title: options.code })
    this.load()
  },
  async load() {
    try {
      const [info, k] = await Promise.all([api.instruments.detail(this.code), api.instruments.klines(this.code, 120)])
      const points = (k && k.points) || []
      this.setData({ info: info || {}, points }, () => {
        if (points.length) {
          this.createSelectorQuery().select('#klineChart').fields({ node: true, size: true }).exec((res) => {
            if (res[0] && res[0].node) {
              res[0].node.__rect = { width: res[0].width, height: res[0].height }
              chart.drawLine(res[0].node, points.slice(-60).map(p => ({ label: p.date.slice(5), value: p.close })))
            }
          })
        }
      })
    } catch (e) { util.toast(e.message) }
  }
})
