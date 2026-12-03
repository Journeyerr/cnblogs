const api = require('../../utils/api')
const auth = require('../../utils/auth')
const util = require('../../utils/util')

Page({
  data: {
    rows: [], loaded: false, totalValue: 0, floatPnl: 0,
    tradeVisible: false, direction: 'BUY', target: null, title: '新增持仓',
    form: {}, holding: 0, afterSell: 0, availableRatios: [],
    tradeDate: '', tradeTime: '', suggestions: [],
    behaviorTags: [], tagGroups: [], selectedTags: [],
    ocrUrl: '', ocrLoading: false, submitting: false, feeManuallySet: false
  },
  onLoad() { if (!auth.isLogin()) { wx.reLaunch({ url: '/pages/login/login' }); return } },
  onShow() { this.load() },
  onPullDownRefresh() { this.load().then(() => wx.stopPullDownRefresh()) },
  async load() {
    try {
      const rows = await api.positions.list() || []
      this.setData({
        rows,
        totalValue: rows.reduce((s, r) => s + Number(r.marketValue || 0), 0),
        floatPnl: rows.reduce((s, r) => s + Number(r.floatingPnl || 0), 0),
        loaded: true
      })
    } catch (e) { util.toast(e.message); this.setData({ loaded: true }) }
  },
  resetForm(row, direction) {
    const price = row ? (row.lastPrice || row.costBasis || 0) : 0
    const quantity = row && direction === 'SELL' ? Math.min(100, row.quantity) : 100
    const now = new Date()
    const p = (n) => String(n).padStart(2, '0')
    this.setData({
      direction, target: row,
      title: row ? (direction === 'BUY' ? '加仓' : '卖出') : '新增持仓',
      form: {
        instrumentCode: row ? row.instrumentCode : '',
        instrumentLabel: row ? util.labelOf(row.instrumentCode, row.instrumentName) : '',
        quantity, price, fee: util.calcFee(price, quantity, direction), note: '',
        hasStopLoss: false, hasTarget: false, hasPositionPlan: false, attachmentIds: []
      },
      tradeDate: now.getFullYear() + '-' + p(now.getMonth() + 1) + '-' + p(now.getDate()),
      tradeTime: p(now.getHours()) + ':' + p(now.getMinutes()) + ':' + p(now.getSeconds()),
      holding: row ? Number(row.quantity || 0) : 0,
      selectedTags: [], suggestions: [], ocrUrl: '', feeManuallySet: false,
      tradeVisible: true
    }, () => this.recalc())
  },
  openTrade(e) {
    this.loadTags().then(() => this.resetForm(e.currentTarget.dataset.item, e.currentTarget.dataset.dir))
  },
  addPosition() { this.loadTags().then(() => this.resetForm(null, 'BUY')) },
  closeTrade() { this.setData({ tradeVisible: false }) },
  noop() {},
  recalc() {
    const f = this.data.form
    this.setData({
      afterSell: Math.max(0, this.data.holding - Number(f.quantity || 0)),
      availableRatios: this.data.direction === 'SELL' ? util.quickRatios(this.data.holding) : []
    })
  },
  onQuantity(e) { this.setData({ 'form.quantity': Number(e.detail.value) || 0 }, () => this.recalcFee()) },
  onPrice(e) { this.setData({ 'form.price': Number(e.detail.value) || 0 }, () => this.recalcFee()) },
  onFee(e) { this.setData({ 'form.fee': Number(e.detail.value) || 0 }) },
  recalcFee() {
    const f = this.data.form
    if (!this.data.feeManuallySet) this.setData({ 'form.fee': util.calcFee(f.price, f.quantity, this.data.direction) })
    this.recalc()
  },
  onDate(e) { this.setData({ tradeDate: e.detail.value }) },
  onTime(e) { this.setData({ tradeTime: e.detail.value }) },
  onNote(e) { this.setData({ 'form.note': e.detail.value }) },
  onPlan(e) {
    const v = e.detail.value
    this.setData({
      'form.hasStopLoss': v.indexOf('stop') >= 0,
      'form.hasTarget': v.indexOf('target') >= 0,
      'form.hasPositionPlan': v.indexOf('position') >= 0
    })
  },
  applyRatio(e) {
    this.setData({ 'form.quantity': e.currentTarget.dataset.qty }, () => this.recalcFee())
  },
  onInstrumentInput(e) {
    this.setData({ 'form.instrumentLabel': e.detail.value })
    const q = e.detail.value.trim()
    if (/^\d{6}$/.test(q)) {
      this.setData({ 'form.instrumentCode': q, suggestions: [] })
    } else {
      this.setData({ 'form.instrumentCode': '' })
    }
  },
  async searchInstrument() {
    const q = this.data.form.instrumentLabel.trim()
    if (!q) return
    try { this.setData({ suggestions: await api.instruments.search(q, 20) || [] }) }
    catch (e) { util.toast(e.message) }
  },
  selectInstrument(e) {
    const item = e.currentTarget.dataset.item
    this.setData({
      'form.instrumentCode': item.code,
      'form.instrumentLabel': util.labelOf(item.code, item.name),
      suggestions: [],
      'form.price': item.lastPrice || this.data.form.price
    }, () => this.recalcFee())
  },
  async chooseImage() {
    try {
      const res = await wx.chooseMedia({ count: 1, mediaType: ['image'], sourceType: ['album', 'camera'] })
      wx.showLoading({ title: '上传中' })
      const data = await api.upload(res.tempFiles[0].tempFilePath, 'TRADE', 0)
      wx.hideLoading()
      this.setData({ ocrUrl: data.url, 'form.attachmentIds': [data.id] })
      util.toast('上传成功，点击识别')
    } catch (e) { wx.hideLoading(); if (e.message) util.toast(e.message) }
  },
  async recognize() {
    if (!this.data.ocrUrl) return
    this.setData({ ocrLoading: true })
    try {
      const d = await api.trades.recognize(this.data.ocrUrl) || {}
      const patch = {}
      if (d.direction) patch.direction = d.direction
      if (d.price != null) patch['form.price'] = Number(d.price)
      if (d.quantity != null) patch['form.quantity'] = Number(d.quantity)
      if (d.fee != null) patch['form.fee'] = Number(d.fee)
      if (d.tradeTime) {
        patch.tradeDate = String(d.tradeTime).slice(0, 10)
        patch.tradeTime = String(d.tradeTime).slice(11, 19)
      }
      if (d.instrumentCode) {
        patch['form.instrumentCode'] = d.instrumentCode
        patch['form.instrumentLabel'] = util.labelOf(d.instrumentCode, d.instrumentName || '')
      }
      if (d.note) patch['form.note'] = [this.data.form.note, d.note].filter(Boolean).join('；')
      patch.feeManuallySet = d.fee != null
      this.setData(patch, () => this.recalc())
      util.toast('识别完成，请核对')
    } catch (e) { util.toast(e.message) } finally { this.setData({ ocrLoading: false }) }
  },
  async loadTags() {
    try {
      const tags = await api.behaviorTags.list(this.data.direction) || []
      const defs = [
        { key: 'DECISION', label: '决策依据', required: true },
        { key: 'EXECUTION', label: '执行质量', required: true },
        { key: 'EMOTION', label: '情绪状态', required: true }
      ]
      if (this.data.direction === 'SELL') defs.push({ key: 'SELL_REASON', label: '卖出原因', required: true })
      const groups = defs.map(g => Object.assign({}, g, {
        tags: tags.filter(t => t.tagGroup === g.key && (t.direction === 'BOTH' || t.direction === this.data.direction))
          .map(t => Object.assign({}, t, { selected: false })),
        count: 0
      }))
      this.setData({ behaviorTags: tags, tagGroups: groups })
    } catch (e) { util.toast(e.message) }
  },
  syncTagGroups() {
    const ids = this.data.selectedTags
    const groups = this.data.tagGroups.map(g => Object.assign({}, g, {
      tags: g.tags.map(t => Object.assign({}, t, { selected: ids.indexOf(t.id) >= 0 })),
      count: g.tags.filter(t => ids.indexOf(t.id) >= 0).length
    }))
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
    this.setData({ selectedTags: ids }, () => this.syncTagGroups())
  },
  async submitTrade() {
    const f = this.data.form
    const code = String(f.instrumentCode || '').match(/\d{6}/)
    if (!code) { util.toast('请选择或输入6位标的代码'); return }
    if (!f.quantity || f.quantity <= 0 || f.quantity % 100 !== 0) { util.toast('数量须为100的整数倍'); return }
    if (!f.price || f.price <= 0) { util.toast('请输入成交价格'); return }
    if (this.data.direction === 'SELL' && f.quantity > this.data.holding) { util.toast('卖出数量不能超过持仓'); return }
    if (!f.hasStopLoss && !f.hasTarget && !f.hasPositionPlan) {
      if (!await util.confirm('三项交易计划都未勾选，确认确实没有交易计划吗？', '交易计划确认')) return
    }
    const groups = this.data.tagGroups
    for (const g of groups) if (!g.count) { util.toast('请选择' + g.label + '标签'); return }
    this.setData({ submitting: true })
    try {
      await api.trades.create({
        instrumentCode: code[0], direction: this.data.direction, quantity: f.quantity,
        price: f.price, tradeTime: this.data.tradeDate + 'T' + this.data.tradeTime,
        fee: f.fee || 0, note: f.note, tagIds: this.data.selectedTags,
        hasStopLoss: f.hasStopLoss, hasTarget: f.hasTarget, hasPositionPlan: f.hasPositionPlan,
        attachmentIds: f.attachmentIds || []
      })
      util.toast('交易已保存', 'success')
      this.setData({ tradeVisible: false })
      this.load()
    } catch (e) { util.toast(e.message) } finally { this.setData({ submitting: false }) }
  }
})
