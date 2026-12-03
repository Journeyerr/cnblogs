<template>
  <div class="style-page">
    <div v-loading="loading">
      <div class="page-header">
        <div>
          <h2>交易行为分析</h2>
          <p class="page-sub">过程分只评价行为，结果分只记录盈亏，二者独立统计、并排展示</p>
        </div>
      </div>

      <template v-if="data">
        <div class="summary-grid">
          <div class="summary-card hero">
            <div class="summary-label">交易风格</div>
            <div class="style-label">{{ data.summary.styleLabel }}</div>
            <div class="style-desc">{{ data.summary.styleDescription }}</div>
          </div>
          <div class="summary-card">
            <div class="summary-label">累计交易</div>
            <div class="summary-value">{{ data.summary.totalTrades }} <span class="unit">笔</span></div>
          </div>
          <div class="summary-card">
            <div class="summary-label">平均过程分 / 结果分</div>
            <div class="summary-value">{{ num(data.summary.avgProcessScore) }} <span class="unit">/</span> {{ num(data.summary.avgResultScore) }}</div>
          </div>
          <div class="summary-card">
            <div class="summary-label">四维均分</div>
            <div class="dim-line">计划 {{ num(data.summary.avgPlanScore) }} · 纪律 {{ num(data.summary.avgDisciplineScore) }}</div>
            <div class="dim-line">情绪 {{ num(data.summary.avgEmotionScore) }} · 一致 {{ num(data.summary.avgConsistencyScore) }}</div>
          </div>
        </div>

        <el-row :gutter="14" class="chart-row">
          <el-col :xs="24" :md="12">
            <el-card class="chart-card">
              <template #header><span class="card-title">四维过程分趋势</span></template>
              <div ref="trendRef" class="chart"></div>
              <div v-if="!data.trends.length" class="chart-empty">暂无数据</div>
            </el-card>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-card class="chart-card">
              <template #header><span class="card-title">过程分区间与结果</span></template>
              <div ref="bandRef" class="chart"></div>
              <div v-if="!data.processBands.some((b:any)=>b.tradeCount)" class="chart-empty">暂无数据</div>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="14" class="chart-row">
          <el-col :xs="24" :md="12">
            <el-card class="chart-card">
              <template #header><span class="card-title">高频行为标签 TOP 8</span></template>
              <div v-if="data.tagStats.length" class="rule-list">
                <div v-for="(t, i) in data.tagStats.slice(0, 8)" :key="t.code" class="rule-row">
                  <span class="rank">{{ i + 1 }}</span>
                  <span class="rule-name">{{ t.name }}</span>
                  <el-tag size="small" type="info" effect="plain">{{ groupName(t.tagGroup) }}</el-tag>
                  <span class="rule-count">{{ t.useCount }} 次</span>
                  <span class="rule-score">过程 {{ num(t.avgProcessScore) }}</span>
                  <span class="rule-score">结果 {{ num(t.avgResultScore) }}</span>
                </div>
              </div>
              <div v-else class="chart-empty">暂无数据</div>
            </el-card>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-card class="chart-card">
              <template #header><span class="card-title">规则命中 TOP 8</span></template>
              <div v-if="data.ruleStats.length" class="rule-list">
                <div v-for="(r, i) in data.ruleStats" :key="r.ruleCode" class="rule-row">
                  <span class="rank">{{ i + 1 }}</span>
                  <span class="rule-name">{{ r.ruleName }}</span>
                  <span class="rule-score down">{{ Number(r.avgDeduction).toFixed(1) }}</span>
                  <span class="rule-count">{{ r.hitCount }} 次</span>
                </div>
              </div>
              <div v-else class="chart-empty">暂无数据</div>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="14" class="chart-row">
          <el-col :xs="24" :md="12">
            <el-card class="chart-card">
              <template #header><span class="card-title">情绪分布</span></template>
              <TagTable :rows="data.emotionStats" />
            </el-card>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-card class="chart-card">
              <template #header><span class="card-title">卖出原因分布</span></template>
              <TagTable :rows="data.sellReasonStats" />
            </el-card>
          </el-col>
        </el-row>

        <el-card class="chart-card">
          <template #header><span class="card-title">过程 / 结果四象限</span></template>
          <div class="quadrant-grid">
            <div v-for="q in data.quadrants" :key="q.label" class="quadrant">
              <div class="quadrant-label">{{ q.label }}</div>
              <div class="quadrant-value">{{ q.tradeCount }} 笔</div>
              <div class="quadrant-sub">过程 {{ num(q.avgProcessScore) }} · 结果 {{ num(q.avgResultScore) }}</div>
            </div>
          </div>
        </el-card>
      </template>

      <el-empty v-else-if="!loading" description="暂无分析数据" />
    </div>
  </div>
</template>
<script setup lang="ts">
import { ref, h, onMounted, nextTick, onUnmounted } from 'vue'
import { api } from '@/api'
import * as echarts from 'echarts'

const TagTable = {
  props: { rows: { type: Array, default: () => [] } },
  setup(props: any) {
    return () => props.rows.length
      ? h('div', { class: 'tag-table' }, props.rows.map((t: any) =>
          h('div', { class: 'tag-row', key: t.code }, [
            h('span', { class: 'tag-name' }, t.name),
            h('span', { class: 'tag-count' }, `${t.useCount} 次`),
            h('span', { class: 'tag-score' }, `过程 ${Number(t.avgProcessScore).toFixed(1)} / 结果 ${Number(t.avgResultScore).toFixed(1)}`)
          ])))
      : h('div', { class: 'chart-empty' }, '暂无数据')
  }
}

const loading = ref(false)
const data = ref<any>(null)
const trendRef = ref<HTMLElement | null>(null)
const bandRef = ref<HTMLElement | null>(null)
let charts: echarts.ECharts[] = []

function num(v: any) { return Number(v || 0).toFixed(1) }
function groupName(g: string) {
  return ({ DECISION: '决策依据', EXECUTION: '执行质量', EMOTION: '情绪状态', SELL_REASON: '卖出原因' } as any)[g] || g
}

function renderCharts() {
  charts.forEach(c => c.dispose())
  charts = []
  const d = data.value
  if (!d) return
  if (trendRef.value && d.trends.length) {
    const c = echarts.init(trendRef.value)
    const series = [
      ['过程总分', 'avgProcessScore', '#409EFF'],
      ['计划', 'avgPlanScore', '#e6a23c'],
      ['纪律', 'avgDisciplineScore', '#f56c6c'],
      ['情绪', 'avgEmotionScore', '#67c23a']
    ].map(([name, field, color]) => ({
      name: name as string, type: 'line', smooth: true, symbolSize: 6,
      data: d.trends.map((m: any) => Number(m[field as string])),
      itemStyle: { color: color as string }
    }))
    c.setOption({
      grid: { left: 40, right: 16, top: 36, bottom: 28 },
      tooltip: { trigger: 'axis' }, legend: { data: series.map((s: any) => s.name), top: 0 },
      xAxis: { type: 'category', data: d.trends.map((m: any) => m.month) },
      yAxis: { type: 'value', max: 100 }, series
    })
    charts.push(c)
  }
  if (bandRef.value) {
    const c = echarts.init(bandRef.value)
    c.setOption({
      grid: { left: 40, right: 16, top: 24, bottom: 28 },
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: d.processBands.map((b: any) => b.label) },
      yAxis: [
        { type: 'value', name: '笔数', max: Math.max(1, ...d.processBands.map((b: any) => b.tradeCount)) },
        { type: 'value', name: '结果分', min: 0, max: 100 }
      ],
      series: [
        { name: '交易数', type: 'bar', barWidth: '40%', data: d.processBands.map((b: any) => b.tradeCount), itemStyle: { color: '#409EFF' } },
        { name: '平均结果分', type: 'line', yAxisIndex: 1, data: d.processBands.map((b: any) => Number(b.avgResultScore)), itemStyle: { color: '#e6a23c' } }
      ]
    })
    charts.push(c)
  }
}
function onResize() { charts.forEach(c => c.resize()) }
async function load() {
  loading.value = true
  try {
    const r: any = await api.analytics.tradingStyle()
    data.value = r.data
    await nextTick()
    renderCharts()
  } finally { loading.value = false }
}
onMounted(() => { load(); window.addEventListener('resize', onResize) })
onUnmounted(() => { window.removeEventListener('resize', onResize); charts.forEach(c => c.dispose()) })
</script>
<style scoped>
.style-page { padding: 4px; }
.page-header { margin-bottom: 16px; }
.page-header h2 { margin: 0; font-size: 20px; }
.page-sub { margin: 6px 0 0; font-size: 13px; color: #909399; }
.summary-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin-bottom: 14px; }
.summary-card { background: #fff; border: 1px solid #ebeef5; border-radius: 10px; padding: 16px 18px; min-height: 92px; }
.summary-card.hero { background: linear-gradient(135deg, #f0f7ff 0%, #e8f0fe 100%); border-color: #d9e8ff; }
.summary-label { font-size: 13px; color: #909399; margin-bottom: 8px; }
.summary-value { font-size: 22px; font-weight: 600; font-variant-numeric: tabular-nums; }
.unit { font-size: 13px; font-weight: 400; color: #909399; }
.style-label { font-size: 22px; font-weight: 700; color: #409eff; }
.style-desc { font-size: 12px; color: #909399; margin-top: 6px; line-height: 1.4; }
.dim-line { font-size: 13px; color: #606266; line-height: 1.7; }
.chart-row { margin-bottom: 14px; }
.chart-card { border-radius: 10px; }
.card-title { font-size: 15px; font-weight: 600; }
.chart { height: 280px; }
.chart-empty { height: 240px; display: flex; align-items: center; justify-content: center; color: #c0c4cc; font-size: 13px; }
.rule-list { padding: 4px 0; }
.rule-row { display: flex; align-items: center; gap: 8px; padding: 8px 4px; border-bottom: 1px solid #f0f2f5; font-size: 13px; }
.rule-row:last-child { border-bottom: none; }
.rank { width: 22px; height: 22px; line-height: 22px; text-align: center; border-radius: 50%; background: #f0f2f5; color: #909399; font-size: 12px; }
.rule-name { flex: 1; color: #303133; }
.rule-score { font-size: 12px; color: #606266; font-variant-numeric: tabular-nums; }
.rule-score.down { color: #f56c6c; }
.rule-count { font-size: 12px; color: #909399; }
.tag-table { padding: 4px 0; }
.tag-row { display: flex; align-items: center; gap: 10px; padding: 8px 4px; border-bottom: 1px solid #f0f2f5; font-size: 13px; }
.tag-name { flex: 1; color: #303133; }
.tag-count { color: #409eff; }
.tag-score { color: #909399; font-variant-numeric: tabular-nums; }
.quadrant-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; padding: 14px 0; }
.quadrant { background: #fafbfc; border: 1px solid #ebeef5; border-radius: 8px; padding: 12px; text-align: center; }
.quadrant-label { font-size: 12px; color: #909399; }
.quadrant-value { font-size: 20px; font-weight: 600; color: #303133; margin: 6px 0; }
.quadrant-sub { font-size: 11px; color: #c0c4cc; }
@media (max-width: 768px) {
  .summary-grid { grid-template-columns: repeat(2, 1fr); }
  .quadrant-grid { grid-template-columns: repeat(2, 1fr); }
  .chart { height: 240px; }
}
</style>
