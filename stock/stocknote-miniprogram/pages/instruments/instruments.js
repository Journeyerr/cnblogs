const api = require('../../utils/api')
const util = require('../../utils/util')

Page({
  data: { keyword: '', rows: [], searched: false },
  onInput(e) { this.setData({ keyword: e.detail.value }) },
  async search() {
    const q = this.data.keyword.trim()
    if (!q) { util.toast('请输入关键词'); return }
    try { this.setData({ rows: await api.instruments.search(q, 20) || [], searched: true }) }
    catch (e) { util.toast(e.message) }
  },
  goDetail(e) { wx.navigateTo({ url: '/pages/instrument-detail/instrument-detail?code=' + e.currentTarget.dataset.code }) }
})
