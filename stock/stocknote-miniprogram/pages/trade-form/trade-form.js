const api = require('../../utils/api')
const util = require('../../utils/util')

Page({
  data: {
    id: null, form: {}, tagGroups: [], selectedTags: [], submitting: false
  },
  async onLoad(options) {
    this.id = options.id || null
    if (this.id) {
      wx.setNavigationBarTitle({ title: '编辑交易' })
      try {
        const d = await api.trades.get(this.id) || {}
        this.setData({ form: d, selectedTags: (d.tags || []).map(t => t.id) })
      } catch (e) { util.toast(e.message) }
    } else {
      wx.setNavigationBarTitle({ title: '新增交易' })
      this.setData({ form: { direction: 'BUY', quantity: 100, price: 0, fee: 5, hasStopLoss: false, hasTarget: false, hasPositionPlan: false } })
    }
    await this.loadTags()
    this.syncTags()
  },
  async loadTags() {
    try {
      const direction = this.data.form.direction || 'BUY'
      const tags = await api.behaviorTags.list(direction) || []
      const defs = [
        { key: 'DECISION', label: '决策依据' }, { key: 'EXECUTION', label: '执行质量' }, { key: 'EMOTION', label: '情绪状态' }
      ]
      if (direction === 'SELL') defs.push({ key: 'SELL_REASON', label: '卖出原因' })
      this.setData({ tagGroups: defs.map(g => Object.assign({}, g, { tags: [], count: 0 })), allTags: tags })
    } catch (e) { util.toast(e.message) }
  },
  syncTags() {
    const ids = this.data.selectedTags
    const groups = this.data.tagGroups.map(g => {
      const tags = (this.data.allTags || []).filter(t => t.tagGroup === g.key && (t.direction === 'BOTH' || t.direction === this.data.form.direction))
        .map(t => Object.assign({}, t, { selected: ids.indexOf(t.id) >= 0 }))
      return Object.assign({}, g, { tags, count: tags.filter(t => t.selected).length })
    })
    this.setData({ tagGroups: groups })
  },
  toggleTag(e) {
    const id = e.currentTarget.dataset.id
    const groupKey = e.currentTarget.dataset.group
    const group = this.data.tagGroups.find(g => g.key === groupKey)
    const ids = this.data.selectedTags.slice()
    const i = ids.indexOf(id)
    if (i >= 0) ids.splice(i, 1)
    else {
      if (group && group.count >= 2) { util.toast('同一分类最多选 2 个'); return }
      ids.push(id)
    }
    this.setData({ selectedTags: ids }, () => this.syncTags())
  },
  onCode(e) { this.setData({ 'form.instrumentCode': e.detail.value }) },
  onField(e) { this.setData({ ['form.' + e.currentTarget.dataset.k]: Number(e.detail.value) || 0 }) },
  onNote(e) { this.setData({ 'form.note': e.detail.value }) },
  setDir(e) { this.setData({ 'form.direction': e.currentTarget.dataset.dir }, () => this.loadTags().then(() => this.syncTags())) },
  onPlan(e) {
    const v = e.detail.value
    this.setData({
      'form.hasStopLoss': v.indexOf('stop') >= 0,
      'form.hasTarget': v.indexOf('target') >= 0,
      'form.hasPositionPlan': v.indexOf('position') >= 0
    })
  },
  async save() {
    const f = this.data.form
    if (!f.hasStopLoss && !f.hasTarget && !f.hasPositionPlan) {
      if (!await util.confirm('三项交易计划都未勾选，确认确实没有交易计划吗？', '交易计划确认')) return
    }
    this.setData({ submitting: true })
    try {
      const data = this.id
        ? { note: f.note, tagIds: this.data.selectedTags, hasStopLoss: f.hasStopLoss, hasTarget: f.hasTarget, hasPositionPlan: f.hasPositionPlan }
        : {
          instrumentCode: f.instrumentCode, direction: f.direction, tradeTime: util.defaultTradeTime(),
          price: f.price, quantity: f.quantity, fee: f.fee || 0, note: f.note,
          tagIds: this.data.selectedTags, hasStopLoss: f.hasStopLoss, hasTarget: f.hasTarget, hasPositionPlan: f.hasPositionPlan
        }
      if (this.id) await api.trades.update(this.id, data)
      else await api.trades.create(data)
      util.toast('已保存', 'success')
      wx.navigateBack()
    } catch (e) { util.toast(e.message) } finally { this.setData({ submitting: false }) }
  }
})
