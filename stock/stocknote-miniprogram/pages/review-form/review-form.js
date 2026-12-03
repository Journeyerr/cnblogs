const api = require('../../utils/api')
const util = require('../../utils/util')

Page({
  data: {
    id: null, form: {}, trades: [], tradeIds: [], selectedMap: {},
    images: [], attachmentIds: [], submitting: false
  },
  async onLoad(options) {
    this.id = options.id || null
    const now = new Date()
    const today = now.getFullYear() + '-' + String(now.getMonth() + 1).padStart(2, '0') + '-' + String(now.getDate()).padStart(2, '0')
    this.setData({ form: { reviewDate: today, title: '', content: '', improvement: '', emotionScore: 3, executionScore: 3 } })
    await this.loadTrades()
    if (this.id) {
      wx.setNavigationBarTitle({ title: '编辑复盘' })
      try {
        const d = await api.reviews.get(this.id) || {}
        const ids = d.tradeIds || []
        const map = {}
        ids.forEach(id => { map[id] = true })
        this.setData({
          form: d, tradeIds: ids, selectedMap: map,
          trades: this.data.trades.map(t => Object.assign({}, t, { selected: !!map[t.id] })),
          images: (d.imageUrls || []).map(u => ({ url: u })), attachmentIds: d.attachmentIds || []
        })
      } catch (e) { util.toast(e.message) }
    }
  },
  async loadTrades() {
    try {
      const r = await api.trades.page({ page: 1, size: 100 }) || { records: [] }
      const cutoff = new Date()
      cutoff.setDate(cutoff.getDate() - 5)
      cutoff.setHours(0, 0, 0, 0)
      const trades = r.records.filter(t => t.tradeTime && new Date(String(t.tradeTime).replace(' ', 'T')) >= cutoff)
      this.setData({ trades })
    } catch (e) { util.toast(e.message) }
  },
  onDate(e) { this.setData({ 'form.reviewDate': e.detail.value }) },
  onField(e) { this.setData({ ['form.' + e.currentTarget.dataset.k]: e.detail.value }) },
  onEmotion(e) { this.setData({ 'form.emotionScore': Number(e.detail.value) }) },
  onExecution(e) { this.setData({ 'form.executionScore': Number(e.detail.value) }) },
  toggleTrade(e) {
    const id = e.currentTarget.dataset.id
    const map = Object.assign({}, this.data.selectedMap)
    if (map[id]) delete map[id]; else map[id] = true
    this.setData({
      selectedMap: map, tradeIds: Object.keys(map).map(Number),
      trades: this.data.trades.map(t => Object.assign({}, t, { selected: !!map[t.id] }))
    })
  },
  async chooseImage() {
    try {
      const res = await wx.chooseMedia({ count: 3, mediaType: ['image'], sourceType: ['album', 'camera'] })
      wx.showLoading({ title: '上传中' })
      for (const f of res.tempFiles) {
        const data = await api.upload(f.tempFilePath, 'REVIEW', 0)
        this.setData({ images: this.data.images.concat([{ url: data.url }]), attachmentIds: this.data.attachmentIds.concat([data.id]) })
      }
      wx.hideLoading()
    } catch (e) { wx.hideLoading(); if (e.message) util.toast(e.message) }
  },
  preview(e) { wx.previewImage({ urls: this.data.images.map(i => i.url), current: e.currentTarget.dataset.url }) },
  async save() {
    const f = this.data.form
    if (!f.title) { util.toast('请输入标题'); return }
    this.setData({ submitting: true })
    try {
      const data = {
        reviewDate: f.reviewDate, title: f.title, content: f.content, improvement: f.improvement,
        emotionScore: f.emotionScore, executionScore: f.executionScore,
        tradeIds: this.data.tradeIds, attachmentIds: this.data.attachmentIds
      }
      if (this.id) await api.reviews.update(this.id, data)
      else await api.reviews.create(data)
      util.toast('已保存，AI 总结生成中', 'success')
      wx.navigateBack()
    } catch (e) { util.toast(e.message) } finally { this.setData({ submitting: false }) }
  }
})
