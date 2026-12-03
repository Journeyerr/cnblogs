const api = require('../../utils/api')
const util = require('../../utils/util')

Page({
  data: { review: {}, trades: [] },
  onLoad(options) { this.id = options.id; this.load() },
  async load() {
    try {
      const d = await api.reviews.get(this.id) || {}
      let trades = []
      if ((d.tradeIds || []).length) {
        const r = await api.trades.page({ page: 1, size: 100 }) || { records: [] }
        trades = r.records.filter(t => (d.tradeIds || []).indexOf(t.id) >= 0)
      }
      this.setData({ review: d, trades })
    } catch (e) { util.toast(e.message) }
  },
  preview(e) { wx.previewImage({ urls: this.data.review.imageUrls || [], current: e.currentTarget.dataset.url }) },
  goEdit() { wx.navigateTo({ url: '/pages/review-form/review-form?id=' + this.id }) },
  async remove() {
    if (!await util.confirm('确认删除这条复盘吗？', '删除确认')) return
    try {
      await api.reviews.remove(this.id)
      util.toast('已删除', 'success')
      wx.navigateBack()
    } catch (e) { util.toast(e.message) }
  }
})
