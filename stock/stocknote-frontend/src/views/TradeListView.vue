<template>
  <div class="trade-page">
    <el-card class="filter-card">
      <el-form inline :model="query" @submit.prevent>
        <el-form-item label="标的">
          <el-input v-model="query.keyword" placeholder="名称/代码，模糊查询" clearable style="width:200px"
                    @keyup.enter="load(1)" @clear="load(1)" />
        </el-form-item>
        <el-form-item label="方向">
          <el-select v-model="query.direction" clearable style="width:110px">
            <el-option label="买入" value="BUY" /><el-option label="卖出" value="SELL" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期"><el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item>
          <el-button type="primary" @click="load(1)">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="trade-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">交易记录 <span class="count-badge">{{ total }} 笔</span></span>
        </div>
      </template>

      <el-table :data="rows" stripe :row-class-name="rowClass">
        <el-table-column label="时间" width="160">
          <template #default="{ row }">
            <div class="num">{{ formatTime(row.tradeTime) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="标的" min-width="150">
          <template #default="{ row }">
            <div class="instrument-name">{{ row.instrumentName || row.instrumentCode }}</div>
            <div class="instrument-code">{{ row.instrumentCode }}</div>
          </template>
        </el-table-column>
        <el-table-column label="方向" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.direction === 'BUY' ? 'danger' : 'success'" size="small">
              {{ row.direction === 'BUY' ? '买入' : '卖出' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="价格" width="100" align="right">
          <template #default="{ row }"><span class="num">{{ money(row.price, 4) }}</span></template>
        </el-table-column>
        <el-table-column label="数量" width="100" align="right">
          <template #default="{ row }"><span class="num">{{ row.quantity }}</span></template>
        </el-table-column>
        <el-table-column label="手续费" width="100" align="right">
          <template #default="{ row }"><span class="num">{{ money(row.fee) }}</span></template>
        </el-table-column>
        <el-table-column label="已实现盈亏" width="130" align="right">
          <template #default="{ row }">
            <span class="num pnl-main" :class="pnlClass(row.realizedPnl)">{{ pnlText(row.realizedPnl) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="持仓" width="90" align="right">
          <template #default="{ row }"><span class="num">{{ row.quantityAfter }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="130" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="showDetail(row)">详情</el-button>
            <el-button link size="small" @click="$router.push(`/trades/${row.id}/edit`)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="mobile-list">
        <div v-for="t in rows" :key="t.id" class="trade-item"
             :class="Number(t.realizedPnl || 0) > 0 ? 'profit' : (Number(t.realizedPnl || 0) < 0 ? 'loss' : '')">
          <div class="item-head">
            <div>
              <div class="instrument-name">{{ t.instrumentName || t.instrumentCode }}</div>
              <div class="instrument-code">{{ t.instrumentCode }} · {{ formatTime(t.tradeTime) }}</div>
            </div>
            <el-tag :type="t.direction === 'BUY' ? 'danger' : 'success'" size="small">{{ t.direction === 'BUY' ? '买入' : '卖出' }}</el-tag>
          </div>
          <div class="item-grid">
            <div class="grid-cell"><span class="grid-label">价格</span><span class="grid-val">{{ money(t.price, 4) }}</span></div>
            <div class="grid-cell"><span class="grid-label">数量</span><span class="grid-val">{{ t.quantity }}</span></div>
            <div class="grid-cell"><span class="grid-label">手续费</span><span class="grid-val">{{ money(t.fee) }}</span></div>
            <div class="grid-cell"><span class="grid-label">持仓</span><span class="grid-val">{{ t.quantityAfter }}</span></div>
            <div class="grid-cell"><span class="grid-label">已实现盈亏</span><span class="grid-val" :class="pnlClass(t.realizedPnl)">{{ pnlText(t.realizedPnl) }}</span></div>
          </div>
          <div class="item-actions">
            <el-button size="small" type="primary" plain @click="showDetail(t)">详情</el-button>
            <el-button size="small" plain @click="$router.push(`/trades/${t.id}/edit`)">编辑</el-button>
          </div>
        </div>
      </div>

      <div class="pagination-wrap">
        <el-pagination layout="prev,pager,next" :total="total" :page-size="query.size" :current-page="query.page" @current-change="load" />
      </div>
      <el-empty v-if="!rows.length" description="暂无交易记录" />
    </el-card>

    <el-dialog v-model="detailVisible" title="交易详情" width="560px" class="detail-dialog">
      <template v-if="detail">
        <div class="detail-head">
          <div>
            <div class="detail-name">{{ instrumentLabel(detail) }}</div>
            <div class="detail-sub">{{ formatTime(detail.tradeTime) }}</div>
          </div>
          <el-tag :type="detail.direction === 'BUY' ? 'danger' : 'success'" effect="dark" round size="large">
            {{ detail.direction === 'BUY' ? '买入' : '卖出' }}
          </el-tag>
        </div>

        <div class="detail-summary">
          <div class="detail-metric">
            <span class="metric-label">成交金额</span>
            <span class="metric-value">¥{{ money(Number(detail.price || 0) * Number(detail.quantity || 0)) }}</span>
          </div>
          <div class="detail-metric">
            <span class="metric-label">手续费</span>
            <span class="metric-value">¥{{ money(detail.fee) }}</span>
          </div>
          <div class="detail-metric">
            <span class="metric-label">已实现盈亏</span>
            <span class="metric-value" :class="pnlClass(detail.realizedPnl)">{{ pnlText(detail.realizedPnl) }}</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="section-title">成交明细</div>
          <div class="detail-grid">
            <div class="detail-cell"><span class="cell-label">成交价格</span><span class="cell-value">{{ money(detail.price, 4) }}</span></div>
            <div class="detail-cell"><span class="cell-label">成交数量</span><span class="cell-value">{{ detail.quantity }} 股</span></div>
            <div class="detail-cell"><span class="cell-label">持仓均价</span><span class="cell-value">{{ money(detail.costBasisAfter, 4) }}</span></div>
            <div class="detail-cell"><span class="cell-label">成交后持仓</span><span class="cell-value">{{ detail.quantityAfter }} 股</span></div>
          </div>
        </div>

        <div class="detail-section">
          <div class="section-title">过程分与结果分</div>
          <div class="score-grid">
            <div class="score-cell"><span>计划</span><strong>{{ Number(detail.planScore || 0).toFixed(0) }}</strong></div>
            <div class="score-cell"><span>纪律</span><strong>{{ Number(detail.disciplineScore || 0).toFixed(0) }}</strong></div>
            <div class="score-cell"><span>情绪</span><strong>{{ Number(detail.emotionScore || 0).toFixed(0) }}</strong></div>
            <div class="score-cell"><span>一致性</span><strong>{{ Number(detail.consistencyScore || 0).toFixed(0) }}</strong></div>
            <div class="score-cell primary"><span>过程总分</span><strong>{{ Number(detail.processScore || 0).toFixed(0) }}</strong></div>
            <div class="score-cell result"><span>结果分</span><strong>{{ Number(detail.resultScore || 0).toFixed(0) }}</strong></div>
          </div>
          <div v-if="detail.scoreDetails && detail.scoreDetails.length" class="score-details">
            <div v-for="(d, i) in detail.scoreDetails" :key="i" class="score-detail-row">
              <el-tag size="small" effect="plain">{{ d.itemName }}</el-tag>
              <span class="score-detail-dim">{{ dimName(d.dimension) }}</span>
              <span :class="Number(d.scoreChange) >= 0 ? 'up' : 'down'">
                {{ Number(d.scoreChange) >= 0 ? '+' : '' }}{{ Number(d.scoreChange).toFixed(1) }}
              </span>
              <span class="score-detail-reason">{{ d.reason }}</span>
            </div>
          </div>
        </div>

        <div class="detail-section">
          <div class="section-title">行为标签</div>
          <div v-if="detail.tags && detail.tags.length" class="detail-tags">
            <el-tag v-for="t in detail.tags" :key="t.id" size="small" effect="plain">
              {{ t.name }} {{ Number(t.weight) >= 0 ? '+' : '' }}{{ Number(t.weight).toFixed(1) }}
            </el-tag>
          </div>
          <div v-else class="detail-empty">未记录行为标签</div>
        </div>

        <div v-if="detail.pendingTags && detail.pendingTags.length" class="detail-section">
          <div class="section-title">待确认标签</div>
          <div v-for="p in detail.pendingTags" :key="p.id" class="pending-row">
            <span class="pending-name">{{ p.name }}</span>
            <span class="pending-reason">{{ p.reason }}</span>
            <el-button size="small" type="primary" @click="confirmTag(p.id, true)">确认</el-button>
            <el-button size="small" @click="confirmTag(p.id, false)">忽略</el-button>
          </div>
        </div>

        <div v-if="detail.ruleHits && detail.ruleHits.length" class="detail-section">
          <div class="section-title">规则命中</div>
          <div v-for="(h, i) in detail.ruleHits" :key="i" class="pending-row">
            <span class="pending-name">{{ h.ruleName }}</span>
            <span class="pending-reason">{{ h.reason }}</span>
            <span :class="Number(h.deduction) < 0 ? 'down' : ''">{{ Number(h.deduction).toFixed(1) }}</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="section-title">交易计划</div>
          <div class="detail-tags">
            <el-tag v-if="detail.hasStopLoss" size="small" type="success" effect="plain">有明确止损位</el-tag>
            <el-tag v-if="detail.hasTarget" size="small" type="success" effect="plain">有目标位</el-tag>
            <el-tag v-if="detail.hasPositionPlan" size="small" type="success" effect="plain">有仓位计划</el-tag>
            <span v-if="!detail.hasStopLoss && !detail.hasTarget && !detail.hasPositionPlan" class="detail-empty">未记录交易计划</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="section-title">备注</div>
          <div class="detail-note">{{ detail.note || '无备注' }}</div>
        </div>
      </template>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button type="primary" @click="$router.push(`/trades/${detail.id}/edit`)">编辑</el-button>
      </template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '@/api'

const query = ref<any>({ page: 1, size: 20, keyword: '', direction: '', start: '', end: '' })
const range = ref<string[]>([])
const rows = ref<any[]>([]), total = ref(0)
const detailVisible = ref(false), detail = ref<any>(null)

function money(v: any, scale = 2) {
  if (v == null) return '-'
  return Number(v).toFixed(scale)
}
function pnlClass(v: any) {
  const n = Number(v ?? 0)
  return n > 0 ? 'up' : (n < 0 ? 'down' : '')
}
function pnlText(v: any) {
  if (v == null) return '-'
  const n = Number(v)
  return (n > 0 ? '+' : '') + money(n)
}
function formatTime(v?: string) {
  if (!v) return '-'
  return v.replace('T', ' ').slice(0, 16)
}
function instrumentLabel(row: any) {
  const name = row.instrumentName || ''
  const code = row.instrumentCode || ''
  if (name && code) return `${name} (${code})`
  return name || code || '-'
}
function rowClass({ row }: any) {
  const c = pnlClass(row.realizedPnl)
  return c === 'up' ? 'row-profit' : (c === 'down' ? 'row-loss' : '')
}
function showDetail(row: any) {
  detail.value = row
  detailVisible.value = true
}
function dimName(d: string) {
  return ({ PLAN: '计划', DISCIPLINE: '纪律', EMOTION: '情绪', CONSISTENCY: '一致性' } as any)[d] || d
}
async function confirmTag(id: number, confirm: boolean) {
  try {
    if (confirm) await api.behaviorTags.confirm(id)
    else await api.behaviorTags.ignore(id)
    ElMessage.success(confirm ? '已确认标签' : '已忽略标签')
    const r: any = await api.trades.get(detail.value.id)
    detail.value = r.data
    await load(query.value.page)
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '操作失败')
  }
}

async function load(page = 1) {
  query.value.page = page
  if (range.value?.length === 2) {
    query.value.start = range.value[0] + 'T00:00:00'
    query.value.end = range.value[1] + 'T23:59:59'
  } else {
    query.value.start = ''
    query.value.end = ''
  }
  const r: any = await api.trades.page(query.value)
  rows.value = r.data.records
  total.value = r.data.total
}
onMounted(() => load())
</script>
<style scoped>
.filter-card { border-radius: 10px; margin-bottom: 12px; }
.trade-card { border-radius: 10px; }
.trade-card :deep(.el-table) { font-size: 14px; }
.trade-card :deep(.row-profit td:first-child) { box-shadow: inset 3px 0 0 #f56c6c; }
.trade-card :deep(.row-loss td:first-child) { box-shadow: inset 3px 0 0 #67c23a; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.card-title { font-size: 16px; font-weight: 600; }
.count-badge { font-size: 12px; color: #909399; font-weight: 400; margin-left: 6px; }

.instrument-name { font-weight: 600; font-size: 15px; color: #303133; }
.instrument-code { font-size: 12px; color: #909399; margin-top: 3px; }
.num { font-variant-numeric: tabular-nums; font-size: 14px; }
.pnl-main { font-weight: 600; }
.pagination-wrap { display: flex; justify-content: center; padding: 16px 0 4px; }

.mobile-list { display: none; }
.trade-item {
  background: #fff; border: 1px solid #ebeef5; border-radius: 10px;
  padding: 14px; margin-bottom: 12px; overflow: hidden; position: relative;
}
.trade-item::before { content: ''; position: absolute; left: 0; top: 0; bottom: 0; width: 3px; }
.trade-item.profit::before { background: #f56c6c; }
.trade-item.loss::before { background: #67c23a; }
.item-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 12px; }
.item-grid {
  display: grid; grid-template-columns: repeat(3, 1fr);
  gap: 10px 8px; padding: 12px 0;
  border-top: 1px solid #f0f2f5; border-bottom: 1px solid #f0f2f5;
}
.grid-cell { display: flex; flex-direction: column; gap: 3px; }
.grid-label { font-size: 12px; color: #c0c4cc; }
.grid-val { font-size: 14px; color: #303133; font-variant-numeric: tabular-nums; }
.grid-val.up { color: #f56c6c; }
.grid-val.down { color: #67c23a; }
.item-actions { display: flex; gap: 8px; margin-top: 12px; }
.item-actions .el-button { flex: 1; margin: 0; }

@media (max-width: 768px) {
  .trade-card :deep(.el-table) { display: none; }
  .mobile-list { display: block; }
}
</style>

<style>
.detail-dialog.el-dialog { border-radius: 12px; overflow: hidden; }
.detail-dialog .el-dialog__header {
  border-bottom: 1px solid #f0f2f5; margin-right: 0; padding: 18px 22px;
}
.detail-dialog .el-dialog__title { font-size: 17px; font-weight: 600; color: #303133; }
.detail-dialog .el-dialog__headerbtn { top: 18px; right: 20px; }
.detail-dialog .el-dialog__body { padding: 20px 22px 6px; }
.detail-dialog .el-dialog__footer { border-top: 1px solid #f0f2f5; padding: 14px 22px; }

.detail-dialog .detail-head {
  display: flex; justify-content: space-between; align-items: flex-start;
  gap: 16px; margin-bottom: 18px;
}
.detail-dialog .detail-name { font-size: 18px; font-weight: 600; color: #303133; line-height: 1.3; }
.detail-dialog .detail-sub { font-size: 13px; color: #909399; margin-top: 6px; font-variant-numeric: tabular-nums; }

.detail-dialog .detail-summary {
  display: flex; justify-content: space-around; align-items: center;
  background: linear-gradient(135deg, #f8f9fb 0%, #eef1f5 100%);
  border: 1px solid #e4e7ed; border-radius: 10px;
  padding: 16px 10px; margin-bottom: 20px;
}
.detail-dialog .detail-metric { display: flex; flex-direction: column; align-items: center; gap: 6px; }
.detail-dialog .metric-label { font-size: 12px; color: #909399; }
.detail-dialog .metric-value { font-size: 17px; font-weight: 600; color: #303133; font-variant-numeric: tabular-nums; }
.detail-dialog .metric-value.up { color: #f56c6c; }
.detail-dialog .metric-value.down { color: #67c23a; }

.detail-dialog .detail-section { margin-bottom: 20px; }
.detail-dialog .section-title {
  font-size: 13px; font-weight: 600; color: #606266;
  margin-bottom: 10px; padding-left: 8px;
  border-left: 3px solid #409eff; line-height: 1.2;
}
.detail-dialog .detail-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px 12px; }
.detail-dialog .detail-cell {
  display: flex; justify-content: space-between; align-items: center;
  background: #fafafa; border-radius: 6px; padding: 9px 12px;
}
.detail-dialog .cell-label { font-size: 13px; color: #909399; }
.detail-dialog .cell-value { font-size: 14px; color: #303133; font-weight: 500; font-variant-numeric: tabular-nums; }
.detail-dialog .discipline-badge {
  font-size: 12px; font-weight: 600; color: #909399;
  background: #f5f7fa; border-radius: 10px; padding: 2px 8px; margin-left: 8px;
}
.detail-dialog .discipline-badge.positive { color: #67c23a; background: #f0f9eb; }
.detail-dialog .discipline-badge.negative { color: #f56c6c; background: #fef0f0; }
.detail-dialog .detail-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.detail-dialog .detail-empty { font-size: 13px; color: #c0c4cc; }
.detail-dialog .detail-note {
  background: #fafafa; border-radius: 6px; padding: 10px 12px;
  font-size: 14px; color: #606266; line-height: 1.6; white-space: pre-wrap;
}

.detail-dialog .score-grid { display: grid; grid-template-columns: repeat(6, 1fr); gap: 8px; }
.detail-dialog .score-cell {
  display: flex; flex-direction: column; align-items: center; gap: 4px;
  background: #fafbfc; border: 1px solid #ebeef5; border-radius: 6px; padding: 8px 2px;
}
.detail-dialog .score-cell span { font-size: 11px; color: #909399; }
.detail-dialog .score-cell strong { font-size: 17px; color: #303133; font-variant-numeric: tabular-nums; }
.detail-dialog .score-cell.primary strong { color: #409eff; }
.detail-dialog .score-cell.result strong { color: #e6a23c; }
.detail-dialog .score-details { margin-top: 10px; display: flex; flex-direction: column; gap: 6px; }
.detail-dialog .score-detail-row { display: flex; align-items: center; gap: 8px; font-size: 12px; }
.detail-dialog .score-detail-dim { color: #909399; }
.detail-dialog .score-detail-reason { color: #c0c4cc; flex: 1; }
.detail-dialog .pending-row {
  display: flex; align-items: center; gap: 10px; padding: 8px 0;
  border-bottom: 1px solid #f0f2f5; font-size: 13px;
}
.detail-dialog .pending-name { font-weight: 600; color: #303133; }
.detail-dialog .pending-reason { flex: 1; color: #909399; }

@media (max-width: 600px) {
  .detail-dialog { width: 92% !important; }
  .detail-dialog .score-grid { grid-template-columns: repeat(3, 1fr); }
  .detail-dialog .detail-grid { grid-template-columns: 1fr; }
  .detail-dialog .detail-summary { padding: 14px 4px; }
  .detail-dialog .metric-value { font-size: 15px; }
}
</style>
