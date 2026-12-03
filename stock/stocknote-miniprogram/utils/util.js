function money(v, scale = 2) {
  if (v == null || v === '') return '-'
  return Number(v).toFixed(scale)
}
function sign(v) { return Number(v) >= 0 ? '+' : '' }
function pnlClass(v) { const n = Number(v || 0); return n > 0 ? 'up' : (n < 0 ? 'down' : '') }
function tradeAmount(t) { return Number(t.price || 0) * Number(t.quantity || 0) }
function formatTime(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '-' }
function formatDate(v) { return v ? String(v).slice(0, 10) : '-' }
function labelOf(code, name) { return (name || '') + ' (' + code + ')' }
function defaultTradeTime() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + 'T' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds())
}
function priceStep(price) { return Number(price || 0) > 10 ? 1 : 0.1 }
function calcFee(price, quantity, direction) {
  const amount = Number(price || 0) * Number(quantity || 0)
  if (amount <= 0) return 5
  let fee = Math.max(5, amount * 0.0001354)
  if (direction === 'SELL') fee += amount * 0.0005
  return Number((fee + 0.12).toFixed(2))
}
function quickRatios(holding) {
  const defs = [
    { label: '清仓', ratio: 1 }, { label: '1/2', ratio: 1 / 2 }, { label: '1/3', ratio: 1 / 3 },
    { label: '2/3', ratio: 2 / 3 }, { label: '1/4', ratio: 1 / 4 }, { label: '2/5', ratio: 2 / 5 }
  ]
  const used = {}
  const result = []
  defs.forEach(d => {
    const n = d.ratio === 1 ? holding : Math.floor(holding * d.ratio / 100) * 100
    if (n > 0 && !used[n]) { used[n] = true; result.push({ label: d.label, quantity: n }) }
  })
  return result
}
function dimName(d) {
  return ({ PLAN: '计划', DISCIPLINE: '纪律', EMOTION: '情绪', CONSISTENCY: '一致性' })[d] || d
}
function groupName(g) {
  return ({ DECISION: '决策依据', EXECUTION: '执行质量', EMOTION: '情绪状态', SELL_REASON: '卖出原因' })[g] || g
}
function toast(title, icon = 'none') { wx.showToast({ title, icon, duration: 1800 }) }
function confirm(content, title = '提示') {
  return new Promise(resolve => {
    wx.showModal({ title, content, success: (r) => resolve(!!r.confirm), fail: () => resolve(false) })
  })
}

module.exports = {
  money, sign, pnlClass, tradeAmount, formatTime, formatDate, labelOf, defaultTradeTime,
  priceStep, calcFee, quickRatios, dimName, groupName, toast, confirm
}
