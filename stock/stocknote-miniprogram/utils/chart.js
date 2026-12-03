function setup(canvas) {
  if (!canvas) return null
  const ctx = canvas.getContext('2d')
  const dpr = wx.getWindowInfo ? wx.getWindowInfo().pixelRatio : 1
  const rect = canvas.__rect || { width: 300, height: 300 }
  canvas.width = rect.width * dpr
  canvas.height = rect.height * dpr
  ctx.scale(dpr, dpr)
  return ctx
}
function drawBars(canvas, data, opts = {}) {
  if (!canvas || !data || !data.length) return
  const ctx = setup(canvas)
  if (!ctx) return
  const w = canvas.width / (wx.getWindowInfo ? wx.getWindowInfo().pixelRatio : 1)
  const h = canvas.height / (wx.getWindowInfo ? wx.getWindowInfo().pixelRatio : 1)
  const pad = { l: 44, r: 10, t: 16, b: 30 }
  const cw = w - pad.l - pad.r, ch = h - pad.t - pad.b
  ctx.clearRect(0, 0, w, h)
  const vals = data.map(d => Number(d.value || 0))
  const max = Math.max(1, ...vals.map(Math.abs))
  const zeroY = pad.t + ch / 2
  const scale = (ch / 2 - 8) / max
  ctx.strokeStyle = '#dcdfe6'; ctx.lineWidth = 1
  ctx.beginPath(); ctx.moveTo(pad.l, zeroY); ctx.lineTo(w - pad.r, zeroY); ctx.stroke()
  const barW = Math.min(28, cw / data.length * 0.6)
  data.forEach((d, i) => {
    const x = pad.l + cw / data.length * (i + 0.5)
    const v = vals[i]
    const bh = Math.abs(v) * scale
    ctx.fillStyle = v >= 0 ? '#f56c6c' : '#67c23a'
    ctx.fillRect(x - barW / 2, v >= 0 ? zeroY - bh : zeroY, barW, bh)
    ctx.fillStyle = '#909399'; ctx.font = '10px sans-serif'; ctx.textAlign = 'center'
    ctx.fillText(String(d.label || ''), x, h - 8)
  })
  ctx.textAlign = 'right'
  ctx.fillText(String(max), pad.l - 4, pad.t + 8)
  ctx.fillText('0', pad.l - 4, zeroY + 3)
}
function drawLine(canvas, data, opts = {}) {
  if (!canvas || !data || !data.length) return
  const ctx = setup(canvas)
  if (!ctx) return
  const dpr = wx.getWindowInfo ? wx.getWindowInfo().pixelRatio : 1
  const w = canvas.width / dpr, h = canvas.height / dpr
  const pad = { l: 40, r: 12, t: 16, b: 28 }
  const cw = w - pad.l - pad.r, ch = h - pad.t - pad.b
  ctx.clearRect(0, 0, w, h)
  const vals = data.map(d => Number(d.value || 0))
  const max = Math.max(1, ...vals), min = Math.min(0, ...vals)
  const range = max - min || 1
  const px = i => pad.l + (data.length === 1 ? cw / 2 : cw / (data.length - 1) * i)
  const py = v => pad.t + ch - (v - min) / range * ch
  ctx.strokeStyle = '#ebeef5'; ctx.lineWidth = 1
  for (let i = 0; i <= 3; i++) {
    const y = pad.t + ch / 3 * i
    ctx.beginPath(); ctx.moveTo(pad.l, y); ctx.lineTo(w - pad.r, y); ctx.stroke()
  }
  ctx.strokeStyle = opts.color || '#2f7cf6'; ctx.lineWidth = 2
  ctx.beginPath()
  vals.forEach((v, i) => { i === 0 ? ctx.moveTo(px(i), py(v)) : ctx.lineTo(px(i), py(v)) })
  ctx.stroke()
  ctx.fillStyle = '#909399'; ctx.font = '10px sans-serif'; ctx.textAlign = 'center'
  data.forEach((d, i) => ctx.fillText(String(d.label || ''), px(i), h - 6))
}
function bind(canvas, drawFn) {
  if (!canvas) return
  this.createSelectorQuery().select('#' + canvas.id).fields({ node: true, size: true }).exec((res) => {
    if (!res[0] || !res[0].node) return
    const node = res[0].node
    node.__rect = { width: res[0].width, height: res[0].height }
    drawFn(node)
  })
}
module.exports = { drawBars, drawLine, bind }
