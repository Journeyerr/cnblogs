const api = require('../../utils/api')
const util = require('../../utils/util')

Page({
  data: { rows: [], code: '', loaded: false },
  onShow() { this.load() },
  async load() {
    try { this.setData({ rows: await api.watchlist.list() || [], loaded: true }) }
    catch (e) { util.toast(e.message); this.setData({ loaded: true }) }
  },
  onInput(e) { this.setData({ code: e.detail.value }) },
  async add() {
    const code = this.data.code.trim()
    if (!/^\d{6}$/.test(code)) { util.toast('请输入6位代码'); return }
    try { await api.watchlist.add(code); this.setData({ code: '' }); this.load() }
    catch (e) { util.toast(e.message) }
  },
  async remove(e) {
    try { await api.watchlist.remove(e.currentTarget.dataset.id); this.load() }
    catch (err) { util.toast(err.message) }
  },
  goDetail(e) { wx.navigateTo({ url: '/pages/instrument-detail/instrument-detail?code=' + e.currentTarget.dataset.code }) }
})
