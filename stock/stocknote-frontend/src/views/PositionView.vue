<template>
  <div class="position-page">
    <!-- 统计概览 -->
    <div class="summary-grid">
      <div class="summary-card time-card">
        <div class="summary-label">当前时间</div>
        <div class="time-clock">{{ clock }}</div>
        <div class="time-sub">{{ today }} {{ weekday }}</div>
      </div>
      <div class="summary-card">
        <div class="summary-label">持仓标的</div>
        <div class="summary-value">{{ rows.length }} <span class="summary-unit">只</span></div>
      </div>
      <div class="summary-card">
        <div class="summary-label">持仓成本</div>
        <div class="summary-value">¥{{ sum('costAmount') }}</div>
      </div>
      <div class="summary-card">
        <div class="summary-label"> 持仓市值</div>
        <div class="summary-value">¥{{ sum('marketValue') }}</div>
        <div v-if="totalPnlRate !== null" class="summary-sub" :class="Number(sum('floatingPnl')) >= 0 ? 'up' : 'down'">
          {{ Number(sum('floatingPnl')) >= 0 ? '+' : '' }}{{ totalPnlRate }}%
        </div>
      </div>
      <div class="summary-card highlight" :class="Number(sum('floatingPnl')) >= 0 ? 'profit' : 'loss'">
        <div class="summary-label">浮动盈亏</div>
        <div class="summary-value" :class="Number(sum('floatingPnl')) >= 0 ? 'up' : 'down'">
          {{ Number(sum('floatingPnl')) >= 0 ? '+' : '' }}¥{{ sum('floatingPnl') }}
        </div>
      </div>
      <div class="summary-card">
        <div class="summary-label">累计已实现</div>
        <div class="summary-value" :class="Number(sum('realizedPnl')) >= 0 ? 'up' : 'down'">
          {{ Number(sum('realizedPnl')) >= 0 ? '+' : '' }}¥{{ sum('realizedPnl') }}
        </div>
      </div>
    </div>

    <el-card class="position-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">持仓明细</span>
          <el-button type="primary" size="small" @click="openTrade(null, 'BUY')">
            <span class="btn-plus">+</span> 新增持仓
          </el-button>
        </div>
      </template>

      <el-table :data="rows" stripe :row-class-name="rowClass">
        <el-table-column label="标的" width="120" align="left">
          <template #default="{ row }">
            <div class="instrument-name" style="text-align:left">{{ row.instrumentName || row.instrumentCode }}</div>
            <div class="instrument-code" style="text-align:left">
              {{ row.instrumentCode }}
              <span v-if="row.stale" class="stale-badge">行情过期</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="持仓股数" min-width="95" align="right">
          <template #default="{ row }"><span class="num">{{ row.quantity }}</span><span class="unit">股</span></template>
        </el-table-column>
        <el-table-column label="均价 / 现价" min-width="135" align="right">
          <template #default="{ row }">
            <div class="price-row"><span class="price-label">成本</span><span class="num">{{ money(row.costBasis, 4) }}</span></div>
            <div class="price-row"><span class="price-label">最新</span><span class="num">{{ row.lastPrice == null ? '-' : money(row.lastPrice, 4) }}</span></div>
          </template>
        </el-table-column>
        <el-table-column label="持仓成本" min-width="110" align="right">
          <template #default="{ row }"><span class="num">¥{{ money(row.costAmount) }}</span></template>
        </el-table-column>
        <el-table-column label="持仓市值" min-width="110" align="right">
          <template #default="{ row }"><span class="num">¥{{ row.marketValue == null ? '-' : money(row.marketValue) }}</span></template>
        </el-table-column>
        <el-table-column label="浮动盈亏" min-width="125" align="right">
          <template #default="{ row }">
            <div v-if="row.floatingPnl == null" class="muted">-</div>
            <template v-else>
              <div class="pnl-main" :class="row.floatingPnl >= 0 ? 'up' : 'down'">
                {{ row.floatingPnl >= 0 ? '+' : '' }}{{ money(row.floatingPnl) }}
              </div>
              <div class="pnl-rate" :class="row.floatingPnl >= 0 ? 'up' : 'down'">{{ pnlRate(row) }}</div>
            </template>
          </template>
        </el-table-column>
        <el-table-column label="累计已实现" min-width="105" align="right">
          <template #default="{ row }">
            <span class="num" :class="row.realizedPnl >= 0 ? 'up' : 'down'">
              {{ row.realizedPnl >= 0 ? '+' : '' }}{{ money(row.realizedPnl) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="持股天数" min-width="85" align="right">
          <template #default="{ row }"><span class="num">{{ holdDays(row) }}</span><span class="unit">天</span></template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openTrade(row, 'BUY')">加仓</el-button>
            <el-button link size="small" @click="openTrade(row, 'SELL')">卖出</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="mobile-list">
        <div v-for="row in rows" :key="row.instrumentId" class="position-item">
          <div class="item-head">
            <div>
              <div class="instrument-name">{{ row.instrumentName || row.instrumentCode }}</div>
              <div class="instrument-code">{{ row.instrumentCode }}<span v-if="row.stale" class="stale-badge">行情过期</span></div>
            </div>
            <div class="item-pnl" v-if="row.floatingPnl != null">
              <div class="pnl-main" :class="row.floatingPnl >= 0 ? 'up' : 'down'">
                {{ row.floatingPnl >= 0 ? '+' : '' }}{{ money(row.floatingPnl) }}
              </div>
              <div class="pnl-rate" :class="row.floatingPnl >= 0 ? 'up' : 'down'">{{ pnlRate(row) }}</div>
            </div>
          </div>
          <div class="item-grid">
            <div class="grid-cell"><span class="grid-label">持仓</span><span class="grid-val">{{ row.quantity }} 股</span></div>
            <div class="grid-cell"><span class="grid-label">成本</span><span class="grid-val">{{ money(row.costBasis, 4) }}</span></div>
            <div class="grid-cell"><span class="grid-label">现价</span><span class="grid-val">{{ row.lastPrice == null ? '-' : money(row.lastPrice, 4) }}</span></div>
            <div class="grid-cell"><span class="grid-label">市值</span><span class="grid-val">¥{{ row.marketValue == null ? '-' : money(row.marketValue) }}</span></div>
            <div class="grid-cell"><span class="grid-label">成本额</span><span class="grid-val">¥{{ money(row.costAmount) }}</span></div>
            <div class="grid-cell"><span class="grid-label">已实现</span><span class="grid-val" :class="row.realizedPnl >= 0 ? 'up' : 'down'">{{ money(row.realizedPnl) }}</span></div>
            <div class="grid-cell"><span class="grid-label">持股天数</span><span class="grid-val">{{ holdDays(row) }} 天</span></div>
          </div>
          <div class="item-actions">
            <el-button size="small" type="primary" plain @click="openTrade(row, 'BUY')">加仓</el-button>
            <el-button size="small" plain @click="openTrade(row, 'SELL')">卖出</el-button>
          </div>
        </div>
      </div>

      <el-empty v-if="!rows.length" description="暂无持仓，点击右上角「新增持仓」开始记录" />
    </el-card>

    <el-dialog v-model="tradeVisible" :title="tradeTitle" width="600px" class="trade-dialog" top="5vh">
      <div class="summary-bar">
        <div class="summary-item">
          <span class="summary-item-label">{{ tradeDirection === 'BUY' ? '预计金额' : '预计收入' }}</span>
          <span class="summary-item-value">¥{{ tradeAmount }}</span>
        </div>
        <div class="summary-item">
          <span class="summary-item-label">总费用</span>
          <span class="summary-item-value">¥{{ money(tradeForm.fee) }}</span>
        </div>
        <div class="summary-item total">
          <span class="summary-item-label">{{ tradeDirection === 'BUY' ? '合计支出' : '实际到账' }}</span>
          <span class="summary-item-value">{{ tradeDirection === 'BUY' ? '-' : '+' }}¥{{ tradeTotal }}</span>
        </div>
      </div>
      <el-form :model="tradeForm" label-width="90px">
        <el-form-item label="持仓标的">
          <div class="instrument-row">
            <div v-if="tradeTarget" class="holding-target">
              <span class="target-name">{{ tradeForm.instrumentLabel }}</span>
              <span class="target-hold">持股 {{ currentHolding }} 股</span>
              <span v-if="tradeDirection === 'SELL'" class="target-after">卖后剩 {{ afterSellHolding }} 股</span>
            </div>
            <el-autocomplete v-else v-model="tradeForm.instrumentLabel" :fetch-suggestions="searchInstrument"
                             placeholder="输入名称或代码搜索" clearable
                             @select="onInstrumentSelect">
              <template #default="{ item }">
                <div>{{ item.name }} ({{ item.code }})</div>
              </template>
            </el-autocomplete>
            <div class="ocr-inline">
              <ImageUploader v-model="tradeForm.attachmentIds" biz-type="TRADE" :biz-id="0" :limit="1"
                             @uploaded="onOcrImageUploaded" />
              <el-button v-if="ocrImageUrl" type="primary" plain :loading="ocrLoading" @click="recognizeFromImage">
                识别
              </el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item :label="tradeDirection === 'BUY' ? '买入数量' : '卖出数量'">
          <el-input-number v-model="tradeForm.quantity" :min="0" :max="tradeDirection === 'SELL' ? currentHolding : undefined"
                           :step="100" step-strictly style="width:100%" />
        </el-form-item>
        <el-form-item v-if="tradeDirection === 'SELL' && tradeTarget" label="快捷仓位">
          <div class="quick-positions">
            <el-button v-for="q in availableRatios" :key="q.label" size="small"
                       :type="isQuickActive(q.ratio) ? 'primary' : 'default'"
                       @click="applyQuickRatio(q.ratio)">
              {{ q.label }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="成交价格"><el-input-number v-model="tradeForm.price" :min="0.0001" :precision="4" :step="priceStep(tradeForm.price)" style="width:100%" /></el-form-item>
        <el-form-item label="成交时间"><el-date-picker v-model="tradeForm.tradeTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="行为标签">
          <BehaviorTagPicker v-model="tradeForm.tagIds" :tags="behaviorTags" :direction="tradeDirection" />
        </el-form-item>
        <el-form-item label="交易计划">
          <PlanItemPicker :model-value="planValue" @update:model-value="v => Object.assign(tradeForm, v)" />
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="tradeForm.note" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="tradeVisible = false">取消</el-button>
        <el-button type="primary" @click="submitTrade">确认{{ tradeDirection === 'BUY' ? '买入' : '卖出' }}</el-button>
      </template>
    </el-dialog>

  </div>
</template>
<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '@/api'
import { calcTotalFee, priceStep } from '@/utils/commission'
import BehaviorTagPicker from '@/components/BehaviorTagPicker.vue'
import PlanItemPicker from '@/components/PlanItemPicker.vue'
import ImageUploader from '@/components/ImageUploader.vue'

const rows = ref<any[]>([])
const behaviorTags = ref<any[]>([])
const ocrImageUrl = ref('')
const ocrLoading = ref(false)
const feeManuallySet = ref(false)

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

const tradeVisible = ref(false), tradeDirection = ref<'BUY' | 'SELL'>('BUY')
const tradeTarget = ref<any>(null)
const tradeForm = ref<any>({
  instrumentCode: '', instrumentLabel: '', quantity: 100, price: 0, tradeTime: '', fee: 5, note: '',
  tagIds: [], hasStopLoss: false, hasTarget: false, hasPositionPlan: false, attachmentIds: []
})
const planValue = computed(() => ({
  hasStopLoss: !!tradeForm.value.hasStopLoss,
  hasTarget: !!tradeForm.value.hasTarget,
  hasPositionPlan: !!tradeForm.value.hasPositionPlan
}))
const tradeTitle = computed(() => tradeTarget.value
  ? (tradeDirection.value === 'BUY' ? '加仓' : '卖出')
  : '新增持仓')

const quickRatios = [
  { label: '清仓', ratio: 1 },
  { label: '1/2', ratio: 1 / 2 },
  { label: '1/3', ratio: 1 / 3 },
  { label: '2/3', ratio: 2 / 3 },
  { label: '1/4', ratio: 1 / 4 },
  { label: '2/5', ratio: 2 / 5 }
]
const currentHolding = computed(() => {
  if (!tradeTarget.value) return 0
  const fresh = rows.value.find(r => r.instrumentId === tradeTarget.value.instrumentId)
  return Number((fresh || tradeTarget.value).quantity || 0)
})
const afterSellHolding = computed(() => Math.max(0, currentHolding.value - Number(tradeForm.value.quantity || 0)))

watch(() => [tradeForm.value.price, tradeForm.value.quantity, tradeDirection.value], () => {
  if (!feeManuallySet.value) {
    tradeForm.value.fee = calcTotalFee(tradeForm.value.price, tradeForm.value.quantity, tradeDirection.value)
  }
})

function onOcrImageUploaded(payload: { id: number; url: string }) {
  ocrImageUrl.value = payload.url
}

async function recognizeFromImage() {
  if (!ocrImageUrl.value) return
  ocrLoading.value = true
  try {
    const r: any = await api.recognizeTrade(ocrImageUrl.value)
    const d = r.data || {}
    if (d.direction) tradeDirection.value = d.direction
    if (d.price != null) tradeForm.value.price = Number(d.price)
    if (d.quantity != null) tradeForm.value.quantity = Number(d.quantity)
    if (d.fee != null) {
      tradeForm.value.fee = Number(d.fee)
      feeManuallySet.value = true
    }
    if (d.tradeTime) tradeForm.value.tradeTime = String(d.tradeTime).replace(' ', 'T').slice(0, 19)
    if (d.instrumentCode) {
      tradeForm.value.instrumentCode = d.instrumentCode
      tradeForm.value.instrumentLabel = labelOf(d.instrumentCode, d.instrumentName || '')
    }
    if (d.note) tradeForm.value.note = [tradeForm.value.note, d.note].filter(Boolean).join('；')
    ElMessage.success('识别完成，请核对后提交')
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '识别失败，请重试')
  } finally {
    ocrLoading.value = false
  }
}

function quickQuantity(ratio: number) {
  if (ratio === 1) return currentHolding.value
  return Math.floor(currentHolding.value * ratio / 100) * 100
}
function applyQuickRatio(ratio: number) {
  tradeForm.value.quantity = quickQuantity(ratio)
}
const availableRatios = computed(() => {
  const used = new Set<number>()
  return quickRatios.filter(q => {
    const n = quickQuantity(q.ratio)
    if (n <= 0 || used.has(n)) return false
    used.add(n)
    return true
  })
})
function isQuickActive(ratio: number) {
  const qty = Number(tradeForm.value.quantity || 0)
  return currentHolding.value > 0 && qty > 0 && quickQuantity(ratio) === qty
}

function money(v: any, scale = 2) {
  if (v == null) return '-'
  return Number(v).toFixed(scale)
}
function sum(field: string) {
  return money(rows.value.reduce((acc, r) => acc + (Number(r[field]) || 0), 0))
}
const totalPnlRate = computed(() => {
  const cost = Number(sum('costAmount'))
  if (!cost) return null
  return ((Number(sum('floatingPnl')) / cost) * 100).toFixed(2)
})
function pnlRate(row: any) {
  if (row.floatingPnl == null || !row.costAmount) return ''
  const rate = (Number(row.floatingPnl) / Number(row.costAmount)) * 100
  return (rate >= 0 ? '+' : '') + rate.toFixed(2) + '%'
}
function rowClass({ row }: any) {
  return row.floatingPnl != null ? (row.floatingPnl >= 0 ? 'row-profit' : 'row-loss') : ''
}
function holdDays(row: any) {
  if (row.holdDays && row.holdDays > 0) return row.holdDays
  if (!row.firstBuyTime) return 0
  const start = new Date(String(row.firstBuyTime).replace('T', ' ').slice(0, 10) + 'T00:00:00')
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return Math.floor((today.getTime() - start.getTime()) / 86400000) + 1
}

const tradeAmount = computed(() => money(Number(tradeForm.value.price || 0) * Number(tradeForm.value.quantity || 0)))
const tradeTotal = computed(() => {
  const amount = Number(tradeAmount.value)
  const fee = Number(tradeForm.value.fee || 0)
  return money(tradeDirection.value === 'BUY' ? amount + fee : amount - fee)
})

async function searchInstrument(queryString: string, cb: (items: any[]) => void) {
  if (!queryString) { cb([]); return }
  try {
    const r: any = await api.instruments.search(queryString, 20)
    cb((r.data || []).map((i: any) => ({
      value: `${i.name} (${i.code})`,
      code: i.code,
      name: i.name,
      price: i.lastPrice
    })))
  } catch (e) {
    cb([])
  }
}
function labelOf(code: string, name?: string) {
  return name ? `${name} (${code})` : code
}
function onInstrumentSelect(item: any) {
  tradeForm.value.instrumentCode = item.code
  tradeForm.value.instrumentLabel = item.value
  if (item.price && Number(item.price) > 0) {
    tradeForm.value.price = Number(item.price)
    tradeForm.value.fee = calcTotalFee(tradeForm.value.price, tradeForm.value.quantity, tradeDirection.value)
  }
}

function defaultTradeTime() {
  const d = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T09:30:00`
}

function openTrade(row: any, direction: 'BUY' | 'SELL') {
  tradeTarget.value = row
  tradeDirection.value = direction
  const price = row ? (row.lastPrice || row.costBasis || 0) : 0
  const quantity = row ? 100 : 0
  tradeForm.value = {
    instrumentCode: row ? row.instrumentCode : '',
    instrumentLabel: row ? labelOf(row.instrumentCode, row.instrumentName) : '',
    quantity,
    price,
    tradeTime: defaultTradeTime(),
    fee: calcTotalFee(price, quantity, direction),
    note: '', tagIds: [], hasStopLoss: false, hasTarget: false, hasPositionPlan: false, attachmentIds: []
  }
  ocrImageUrl.value = ''
  feeManuallySet.value = false
  tradeVisible.value = true
}
async function submitTrade() {
  let code = String(tradeForm.value.instrumentCode || '').trim()
  if (!/^\d{6}$/.test(code)) {
    const label = String(tradeForm.value.instrumentLabel || '')
    const found = label.match(/\d{6}/)
    if (found) code = found[0]
  }
  if (!/^\d{6}$/.test(code)) {
    ElMessage.warning('请选择或输入 6 位标的代码')
    return
  }
  if (!tradeForm.value.quantity || tradeForm.value.quantity <= 0) {
    ElMessage.warning('请输入购买数量')
    return
  }
  if (tradeForm.value.quantity % 100 !== 0) {
    ElMessage.warning('数量必须是 100 的整数倍')
    return
  }
  if (!tradeForm.value.price || tradeForm.value.price <= 0) {
    ElMessage.warning('请输入成交价格')
    return
  }
  if (tradeDirection.value === 'SELL' && tradeForm.value.quantity > currentHolding.value) {
    ElMessage.warning('卖出数量不能超过当前持仓')
    return
  }
  if (!tradeForm.value.hasStopLoss && !tradeForm.value.hasTarget && !tradeForm.value.hasPositionPlan) {
    try {
      await ElMessageBox.confirm('三项交易计划都未勾选，确认确实没有交易计划吗？', '交易计划确认', {
        type: 'warning', confirmButtonText: '确实没有', cancelButtonText: '返回勾选'
      })
    } catch (e) {
      tradeVisible.value = true
      return
    }
  }
  try {
    await api.trades.create({
      instrumentCode: code,
      direction: tradeDirection.value,
      quantity: tradeForm.value.quantity,
      price: tradeForm.value.price,
      tradeTime: tradeForm.value.tradeTime,
      fee: tradeForm.value.fee,
      note: tradeForm.value.note,
      tagIds: tradeForm.value.tagIds,
      hasStopLoss: tradeForm.value.hasStopLoss,
      hasTarget: tradeForm.value.hasTarget,
      hasPositionPlan: tradeForm.value.hasPositionPlan,
      attachmentIds: tradeForm.value.attachmentIds
    })
    ElMessage.success(tradeDirection.value === 'BUY' ? '已买入，持仓已更新' : '已卖出，持仓已更新')
    tradeVisible.value = false
    await load()
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '操作失败')
  }
}
async function load() {
  const r: any = await api.positions.list()
  rows.value = r.data || []
}
onMounted(async () => {
  timer = window.setInterval(() => { now.value = new Date() }, 1000)
  load()
  try {
    const r: any = await api.behaviorTags.list()
    behaviorTags.value = r.data || []
  } catch (e) { /* 标签加载失败不影响页面 */ }
})
onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<style scoped>
.summary-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 12px;
  margin-bottom: 14px;
}
.time-card { background: #f5f7fa; }
.time-clock { font-size: 22px; font-weight: 600; color: #303133; font-variant-numeric: tabular-nums; line-height: 1.2; letter-spacing: 1px; }
.time-sub { font-size: 12px; color: #909399; margin-top: 6px; }
.summary-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px 18px;
  box-shadow: 0 1px 4px rgba(0,0,0,.05);
  border: 1px solid #ebeef5;
  position: relative;
  overflow: hidden;
}
.summary-card.highlight::before {
  content: '';
  position: absolute;
  left: 0; top: 0; bottom: 0;
  width: 3px;
}
.summary-card.profit::before { background: #f56c6c; }
.summary-card.loss::before { background: #67c23a; }
.summary-label { font-size: 13px; color: #909399; margin-bottom: 8px; }
.summary-value { font-size: 22px; font-weight: 600; color: #303133; line-height: 1.2; font-variant-numeric: tabular-nums; }
.summary-unit { font-size: 14px; color: #909399; font-weight: 400; }
.summary-sub { font-size: 13px; margin-top: 6px; font-variant-numeric: tabular-nums; }

.position-card { border-radius: 10px; }
.position-card :deep(.el-table) { font-size: 14px; }
.position-card :deep(.row-profit td:first-child) { box-shadow: inset 3px 0 0 #f56c6c; }
.position-card :deep(.row-loss td:first-child) { box-shadow: inset 3px 0 0 #67c23a; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.card-title { font-size: 16px; font-weight: 600; }
.btn-plus { font-size: 17px; font-weight: 700; line-height: 0; }

.instrument-name { font-weight: 600; font-size: 15px; color: #303133; }
.instrument-code { font-size: 13px; color: #909399; margin-top: 3px; }
.stale-badge {
  display: inline-block; margin-left: 6px; padding: 0 5px;
  font-size: 12px; color: #e6a23c; background: #fdf6ec;
  border-radius: 3px; line-height: 17px;
}
.num { font-variant-numeric: tabular-nums; }
.unit { font-size: 13px; color: #909399; margin-left: 2px; }
.price-row { line-height: 21px; font-variant-numeric: tabular-nums; }
.price-label { color: #c0c4cc; font-size: 12px; margin-right: 6px; }
.pnl-main { font-weight: 600; font-variant-numeric: tabular-nums; }
.pnl-rate { font-size: 12px; font-variant-numeric: tabular-nums; opacity: .85; }
.muted { color: #c0c4cc; }
.form-tip { font-size: 13px; color: #909399; line-height: 1.4; margin-top: 4px; }
.fee-display {
  width: 100%; height: 32px; line-height: 32px; padding: 0 11px;
  background: #f5f7fa; border: 1px solid #e4e7ed; border-radius: 4px;
  font-size: 14px; color: #606266; font-variant-numeric: tabular-nums;
}
.summary-bar {
  display: flex; justify-content: space-around; align-items: center;
  background: linear-gradient(135deg, #f8f9fb 0%, #eef1f5 100%);
  border: 1px solid #e4e7ed; border-radius: 8px;
  padding: 14px 10px; margin-bottom: 18px;
}
.summary-item { display: flex; flex-direction: column; align-items: center; gap: 4px; }
.summary-item-label { font-size: 12px; color: #909399; }
.summary-item-value { font-size: 17px; font-weight: 600; color: #303133; font-variant-numeric: tabular-nums; }
.summary-item.total .summary-item-value { font-size: 20px; color: #409eff; }
.instrument-row { display: flex; align-items: center; gap: 8px; width: 100%; }
.instrument-row .holding-target { flex: 1; min-width: 0; }
.instrument-row :deep(.el-autocomplete) { flex: 1; min-width: 0; }
.holding-target {
  display: flex; align-items: center; flex-wrap: wrap; gap: 8px;
  box-sizing: border-box;
  min-height: 32px; padding: 4px 11px;
  background: #f5f7fa; border: 1px solid #e4e7ed; border-radius: 4px;
  font-size: 14px; line-height: 24px;
}
.target-name { flex: 1; min-width: 0; font-weight: 600; color: #303133; }
.target-hold {
  margin-left: auto;
  color: #1a6fc4; font-weight: 600; font-variant-numeric: tabular-nums;
  padding-left: 8px; border-left: 1px solid #dcdfe6;
}
.target-after { color: #909399; font-variant-numeric: tabular-nums; }
.ocr-inline { display: flex; align-items: center; gap: 6px; flex-shrink: 0; }
.ocr-inline :deep(.image-uploader) { display: flex; align-items: center; }
.ocr-inline :deep(.upload-tip) { display: none; }
.ocr-inline :deep(.el-upload--picture-card),
.ocr-inline :deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 32px; height: 32px; line-height: 32px;
}
.ocr-inline :deep(.el-upload-list--picture-card) { display: inline-flex; vertical-align: middle; margin: 0 0 0 6px; }
.quick-positions { display: flex; flex-wrap: wrap; gap: 8px; }
.quick-positions .el-button { margin: 0; min-width: 64px; }

.mobile-list { display: none; }
.position-item {
  background: #fff; border: 1px solid #ebeef5; border-radius: 10px;
  padding: 14px; margin-bottom: 12px;
}
.item-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 12px; }
.item-pnl { text-align: right; }
.item-grid {
  display: grid; grid-template-columns: repeat(3, 1fr);
  gap: 10px 8px; padding: 12px 0;
  border-top: 1px solid #f0f2f5; border-bottom: 1px solid #f0f2f5;
}
.grid-cell { display: flex; flex-direction: column; gap: 3px; }
.grid-label { font-size: 12px; color: #c0c4cc; }
.grid-val { font-size: 14px; color: #303133; font-variant-numeric: tabular-nums; }
.item-actions { display: flex; gap: 8px; margin-top: 12px; }
.item-actions .el-button { flex: 1; margin: 0; }

@media (max-width: 768px) {
  .summary-grid { grid-template-columns: repeat(2, 1fr); gap: 8px; }
  .summary-card { padding: 12px; }
  .summary-value { font-size: 19px; }
  .position-card :deep(.el-table) { display: none; }
  .mobile-list { display: block; }
}
</style>

<style>
.trade-dialog.el-dialog {
  max-height: 90vh;
  margin-top: 5vh !important;
  display: flex;
  flex-direction: column;
}
.trade-dialog .el-dialog__header { flex-shrink: 0; }
.trade-dialog .el-dialog__body {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  padding-top: 12px;
  padding-bottom: 12px;
}
.trade-dialog .el-dialog__footer {
  flex-shrink: 0;
  border-top: 1px solid #ebeef5;
  padding: 12px 20px;
}
@media (max-width: 768px) {
  .trade-dialog.el-dialog { width: 94% !important; max-height: 94vh; margin-top: 3vh !important; }
}
</style>
