const api = require('../../utils/api')
const util = require('../../utils/util')

Page({
  data: { detail: {}, confirmedTags: [] },
  onLoad(options) { this.id = options.id; this.load() },
  async load() {
    try {
      const d = await api.trades.get(this.id) || {}
      const confirmed = (d.tags || []).filter(t => t && t.code)
      this.setData({ detail: d, confirmedTags: confirmed })
    } catch (e) { util.toast(e.message) }
  },
  async handlePending(e) {
    const { id, act } = e.currentTarget.dataset
    try {
      if (act === 'confirm') await api.behaviorTags.confirm(id)
      else await api.behaviorTags.ignore(id)
      util.toast('操作成功', 'success')
      this.load()
    } catch (err) { util.toast(err.message) }
  }
})
