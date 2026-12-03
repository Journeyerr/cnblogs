<template>
  <div class="dashboard-page">
    <!-- 统计概览 -->
    <div class="summary-grid">
      <div class="summary-card time-card">
        <div class="summary-label">当前时间</div>
        <div class="time-clock">{{ clock }}</div>
        <div class="time-sub">{{ today }} {{ weekday }}</div>
      </div>
      <div class="summary-card">
        <div class="summary-label">本月交易</div>
        <div class="summary-value">{{ summary.monthTradeCount ?? 0 }} <span class="summary-unit">笔</span></div>
      </div>
      <div class="summary-card highlight" :class="(summary.monthPnl ?? 0) >= 0 ? 'profit' : 'loss'">
        <div class="summary-label">本月盈亏</div>
        <div class="summary-value" :class="(summary.monthPnl ?? 0) >= 0 ? 'up' : 'down'">
          {{ sign(summary.monthPnl) }}¥{{ money(summary.monthPnl) }}
        </div>
      </div>
      <div class="summary-card">
        <div class="summary-label">累计交易</div>
        <div class="summary-value">{{ summary.tradeCount ?? 0 }} <span class="summary-unit">笔</span></div>
      </div>
      <div class="summary-card highlight" :class="(summary.realizedPnl ?? 0) >= 0 ? 'profit' : 'loss'">
        <div class="summary-label">累计盈亏</div>
        <div class="summary-value" :class="(summary.realizedPnl ?? 0) >= 0 ? 'up' : 'down'">
          {{ sign(summary.realizedPnl) }}¥{{ money(summary.realizedPnl) }}
        </div>
      </div>
      <div class="summary-card">
        <div class="summary-label">胜率</div>
        <div class="summary-value">{{ winRate }}<span class="summary-unit">%</span></div>
      </div>
    </div>

    <el-row :gutter="12">
      <el-col :xs="24" :md="12">
        <el-card class="chart-card">
          <template #header><span class="card-title">月度盈亏</span></template>
          <EChart v-if="monthly.length" :option="monthlyOption" />
          <el-empty v-else description="暂无卖出交易，记录卖出后显示月度盈亏" :image-size="70" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card class="chart-card">
          <template #header><span class="card-title">按标的盈亏</span></template>
          <EChart v-if="byInst.length" :option="instrumentOption" />
          <el-empty v-else description="暂无卖出交易，记录卖出后显示标的盈亏" :image-size="70" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card class="chart-card">
          <template #header><span class="card-title">最近记录</span></template>
          <el-tabs>
            <el-tab-pane label="交易">
              <div v-for="t in recent.trades" :key="t.id" class="recent-row">
                <div class="recent-main">
                  <span class="instrument-name">{{ t.instrumentName || t.instrumentCode }}</span>
                  <el-tag :type="t.direction === 'BUY' ? 'danger' : 'success'" size="small">{{ t.direction === 'BUY' ? '买入' : '卖出' }}</el-tag>
                </div>
                <div class="recent-sub">
                  ¥{{ money(t.price) }} × {{ t.quantity }} 股 = <span class="recent-total">¥{{ money(tradeAmount(t)) }}</span>
                  <span class="recent-time-sep">·</span> {{ formatTime(t.tradeTime) }}
                </div>
                <div v-if="t.direction === 'SELL'" class="recent-pnl" :class="pnlClassValue(t.realizedPnl)">
                  {{ t.realizedPnl == null ? '-' : sign(t.realizedPnl) + '¥' + money(t.realizedPnl) }}
                </div>
              </div>
              <el-empty v-if="!recent.trades.length" description="暂无交易记录" :image-size="50" />
            </el-tab-pane>
            <el-tab-pane label="复盘">
              <div v-for="r in recent.reviews" :key="r.id" class="recent-row">
                <div class="recent-main"><router-link :to="`/reviews/${r.id}`" class="instrument-name review-link">{{ r.title || '复盘' }}</router-link></div>
                <div class="recent-sub">{{ r.reviewDate }}</div>
              </div>
              <el-empty v-if="!recent.reviews.length" description="暂无复盘记录" :image-size="50" />
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>
<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { api } from '@/api'
import EChart from '@/components/EChart.vue'

const now = ref(new Date())
let timer: number | undefined
const today = computed(() => {
  const d = now.value
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
})
const clock = computed(() => {
  const d = now.value
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:${String(d.getSeconds()).padStart(2, '0')}`
})
const weekday = computed(() => ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'][now.value.getDay()])

const summary = ref<any>({})
const monthly = ref<any[]>([]), byInst = ref<any[]>([])
const recent = ref<any>({ trades: [], reviews: [] })

const winRate = computed(() => ((summary.value.winRate ?? 0) * 100).toFixed(1))
function money(v: any) {
  if (v == null) return '-'
  return Number(v).toFixed(2)
}
function sign(v: any) {
  return Number(v) >= 0 ? '+' : ''
}
function tradeAmount(t: any) {
  return Number(t.price || 0) * Number(t.quantity || 0)
}
function pnlClassValue(v: any) {
  const n = Number(v ?? 0)
  return n > 0 ? 'up' : (n < 0 ? 'down' : '')
}
function formatTime(v?: string) {
  if (!v) return '-'
  return v.replace('T', ' ').slice(0, 16)
}
const monthlyOption = computed(() => ({
  xAxis: { type: 'category', data: monthly.value.map(x => x.month) },
  yAxis: { type: 'value' },
  series: [{ type: 'bar', data: monthly.value.map(x => x.pnl) }],
  tooltip: { trigger: 'axis' }
}))
const instrumentOption = computed(() => ({
  xAxis: { type: 'category', data: byInst.value.map(x => x.name || x.code) },
  yAxis: { type: 'value' },
  series: [{ type: 'bar', data: byInst.value.map(x => x.pnl) }],
  tooltip: { trigger: 'axis' }
}))
onMounted(async () => {
  timer = window.setInterval(() => { now.value = new Date() }, 1000)
  const [s, m, i, r] = await Promise.all([
    api.dashboard.summary(), api.dashboard.monthly(),
    api.dashboard.byInstrument(), api.dashboard.recent()
  ])
  summary.value = (s as any).data
  monthly.value = (m as any).data
  byInst.value = (i as any).data
  recent.value = (r as any).data
})
onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>
<style scoped>
.summary-grid { display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px; margin-bottom: 14px; }
.time-card { background: #f5f7fa; }
.time-clock { font-size: 22px; font-weight: 600; color: #303133; font-variant-numeric: tabular-nums; line-height: 1.2; letter-spacing: 1px; }
.time-sub { font-size: 12px; color: #909399; margin-top: 6px; }
.summary-card {
  background: #fff; border-radius: 10px; padding: 16px 18px;
  box-shadow: 0 1px 4px rgba(0,0,0,.05); border: 1px solid #ebeef5;
  position: relative; overflow: hidden;
}
.summary-card.highlight::before { content: ''; position: absolute; left: 0; top: 0; bottom: 0; width: 3px; }
.summary-card.profit::before { background: #f56c6c; }
.summary-card.loss::before { background: #67c23a; }
.summary-label { font-size: 13px; color: #909399; margin-bottom: 8px; }
.summary-value { font-size: 22px; font-weight: 600; color: #303133; line-height: 1.2; font-variant-numeric: tabular-nums; }
.summary-unit { font-size: 14px; color: #909399; font-weight: 400; }

.chart-card { border-radius: 10px; margin-bottom: 12px; }
.card-title { font-size: 16px; font-weight: 600; }
.instrument-name { font-weight: 600; font-size: 15px; color: #303133; }
.review-link { text-decoration: none; }
.review-link:hover { color: #409eff; }
.recent-total { font-weight: 600; color: #303133; }
.recent-time-sep { color: #dcdfe6; margin: 0 4px; }
.recent-row {
  display: grid; grid-template-columns: 1fr auto; align-items: center;
  padding: 10px 0; border-bottom: 1px solid #f0f2f5; font-size: 14px;
}
.recent-row:last-child { border-bottom: none; }
.recent-main { display: flex; align-items: center; gap: 8px; }
.recent-sub { grid-column: 1; font-size: 12px; color: #a0a4ac; margin-top: 3px; }
.recent-pnl { grid-column: 2; grid-row: 1 / 3; font-weight: 600; font-variant-numeric: tabular-nums; font-size: 15px; }

@media (max-width: 768px) {
  .summary-grid { grid-template-columns: repeat(2, 1fr); gap: 8px; }
  .summary-card { padding: 12px; }
  .summary-value { font-size: 19px; }
}
</style>
