<template>
  <div class="trade-form-page">
    <el-card v-if="id" class="form-card">
      <template #header>
        <div class="card-header">
          <div>
            <span class="card-title">编辑交易</span>
            <span class="card-sub">可修改行为标签、交易计划与备注</span>
          </div>
          <el-tag :type="form.direction === 'BUY' ? 'danger' : 'success'" effect="dark" round>
            {{ form.direction === 'BUY' ? '买入' : '卖出' }}
          </el-tag>
        </div>
      </template>

      <div class="symbol-head">
        <div class="symbol-name">{{ form.instrumentName || form.instrumentCode }}</div>
        <div class="symbol-meta">{{ form.instrumentCode }} · {{ formatTime(form.tradeTime) }}</div>
      </div>

      <div class="readonly-grid">
        <div class="readonly-cell"><span class="cell-label">成交价格</span><span class="cell-value">{{ money(form.price, 4) }}</span></div>
        <div class="readonly-cell"><span class="cell-label">成交数量</span><span class="cell-value">{{ form.quantity }} 股</span></div>
        <div class="readonly-cell"><span class="cell-label">成交金额</span><span class="cell-value">¥{{ money(Number(form.price || 0) * Number(form.quantity || 0)) }}</span></div>
        <div class="readonly-cell"><span class="cell-label">手续费</span><span class="cell-value">¥{{ money(form.fee) }}</span></div>
        <div class="readonly-cell"><span class="cell-label">已实现盈亏</span><span class="cell-value" :class="pnlClass(form.realizedPnl)">{{ pnlText(form.realizedPnl) }}</span></div>
        <div class="readonly-cell"><span class="cell-label">成交后持仓</span><span class="cell-value">{{ form.quantityAfter }} 股</span></div>
      </div>

      <div class="section-divider">可编辑信息</div>

      <el-form :model="form" label-width="96px" class="edit-form">
        <el-form-item label="行为标签">
          <BehaviorTagPicker v-model="form.tagIds" :tags="behaviorTags" :direction="form.direction" />
        </el-form-item>
        <el-form-item label="交易计划">
          <PlanItemPicker :model-value="planValue" @update:model-value="v => Object.assign(form, v)" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.note" type="textarea" :rows="4" placeholder="补充说明" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="save">保存修改</el-button>
          <el-button @click="$router.back()">返回</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card v-else class="form-card">
      <template #header>
        <div class="card-header"><span class="card-title">新增交易</span></div>
      </template>
      <el-form :model="form" label-width="96px" class="add-form">
        <el-form-item label="标的代码"><el-input v-model="form.instrumentCode" placeholder="如 600519" @blur="searchName" /></el-form-item>
        <el-form-item label="方向">
          <el-radio-group v-model="form.direction">
            <el-radio-button value="BUY">买入</el-radio-button>
            <el-radio-button value="SELL">卖出</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="成交时间"><el-date-picker v-model="form.tradeTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" /></el-form-item>
        <el-form-item label="价格"><el-input-number v-model="form.price" :min="0.0001" :precision="4" :step="priceStep(form.price)" /></el-form-item>
        <el-form-item label="数量"><el-input-number v-model="form.quantity" :min="1" :step="100" /></el-form-item>
        <el-form-item label="手续费">
          <el-input-number v-model="form.fee" :min="0" :precision="2" @change="feeManuallySet = true" />
          <span class="stale-tag" style="margin-left:8px">佣金自动计算（0.1354‰，最低5元），可手动改</span>
        </el-form-item>
        <el-form-item label="行为标签">
          <BehaviorTagPicker v-model="form.tagIds" :tags="behaviorTags" :direction="form.direction" />
        </el-form-item>
        <el-form-item label="交易计划">
          <PlanItemPicker :model-value="planValue" @update:model-value="v => Object.assign(form, v)" />
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.note" type="textarea" :rows="3" /></el-form-item>
        <el-form-item>
          <el-button type="primary" @click="save">保存</el-button>
          <el-button @click="$router.back()">返回</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>
<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '@/api'
import { calcTotalFee, priceStep } from '@/utils/commission'
import BehaviorTagPicker from '@/components/BehaviorTagPicker.vue'
import PlanItemPicker from '@/components/PlanItemPicker.vue'

const route = useRoute(), router = useRouter()
const id = computed(() => route.params.id ? Number(route.params.id) : 0)
const form = ref<any>({
  instrumentCode: '', direction: 'BUY', tradeTime: new Date().toISOString().slice(0, 19),
  price: 0, quantity: 100, fee: 5, note: '',
  tagIds: [], hasStopLoss: false, hasTarget: false, hasPositionPlan: false, attachmentIds: []
})
const feeManuallySet = ref(false)
const behaviorTags = ref<any[]>([])
const planValue = computed(() => ({
  hasStopLoss: !!form.value.hasStopLoss,
  hasTarget: !!form.value.hasTarget,
  hasPositionPlan: !!form.value.hasPositionPlan
}))

function money(v: any, scale = 2) {
  if (v == null) return '-'
  return Number(v).toFixed(scale)
}
function formatTime(v?: string) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 16)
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

watch(() => [form.value.price, form.value.quantity, form.value.direction], () => {
  if (!feeManuallySet.value) {
    form.value.fee = calcTotalFee(form.value.price, form.value.quantity, form.value.direction)
  }
})

async function searchName() {
  if (form.value.instrumentCode?.length === 6) {
    try { await api.instruments.detail(form.value.instrumentCode) } catch (e) { /* 忽略，保存时自动建档 */ }
  }
}
async function save() {
  if (!form.value.hasStopLoss && !form.value.hasTarget && !form.value.hasPositionPlan) {
    try {
      await ElMessageBox.confirm('三项交易计划都未勾选，确认确实没有交易计划吗？', '交易计划确认', {
        type: 'warning', confirmButtonText: '确实没有', cancelButtonText: '返回勾选'
      })
    } catch (e) {
      return
    }
  }
  try {
    if (id.value) {
      await api.trades.update(id.value, {
        instrumentCode: form.value.instrumentCode,
        direction: form.value.direction,
        tradeTime: form.value.tradeTime,
        price: form.value.price,
        quantity: form.value.quantity,
        fee: form.value.fee,
        note: form.value.note,
        tagIds: form.value.tagIds,
        hasStopLoss: form.value.hasStopLoss,
        hasTarget: form.value.hasTarget,
        hasPositionPlan: form.value.hasPositionPlan
      })
      ElMessage.success('已更新')
    } else {
      await api.trades.create(form.value)
      ElMessage.success('已创建')
    }
    router.push('/trades')
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '保存失败')
  }
}
onMounted(async () => {
  const t: any = await api.behaviorTags.list()
  behaviorTags.value = t.data || []
  if (id.value) {
    const r: any = await api.trades.get(id.value)
    form.value = {
      ...r.data,
      tradeTime: r.data.tradeTime?.slice(0, 19),
      tagIds: (r.data.tags || []).map((t: any) => t.id)
    }
    feeManuallySet.value = true
  } else {
    const q = route.query
    if (q.code) form.value.instrumentCode = String(q.code)
    if (q.direction === 'BUY' || q.direction === 'SELL') form.value.direction = q.direction
    if (q.price && Number(q.price) > 0) form.value.price = Number(q.price)
    form.value.fee = calcTotalFee(form.value.price, form.value.quantity, form.value.direction)
  }
})
</script>
<style scoped>
.trade-form-page { max-width: 860px; margin: 0 auto; }
.form-card { border-radius: 10px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.card-title { font-size: 16px; font-weight: 600; }
.card-sub { font-size: 12px; color: #909399; margin-left: 10px; font-weight: 400; }

.symbol-head { margin-bottom: 18px; }
.symbol-name { font-size: 20px; font-weight: 600; color: #303133; }
.symbol-meta { font-size: 13px; color: #909399; margin-top: 5px; font-variant-numeric: tabular-nums; }

.readonly-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px 12px;
  background: linear-gradient(135deg, #f8f9fb 0%, #eef1f5 100%);
  border: 1px solid #e4e7ed; border-radius: 10px;
  padding: 18px; margin-bottom: 22px;
}
.readonly-cell { display: flex; flex-direction: column; gap: 5px; }
.cell-label { font-size: 12px; color: #909399; }
.cell-value { font-size: 15px; font-weight: 600; color: #303133; font-variant-numeric: tabular-nums; }
.cell-value.up { color: #f56c6c; }
.cell-value.down { color: #67c23a; }

.section-divider {
  display: flex; align-items: center; gap: 10px;
  font-size: 13px; font-weight: 600; color: #606266;
  margin-bottom: 18px;
}
.section-divider::after { content: ''; flex: 1; height: 1px; background: #ebeef5; }

.edit-form, .add-form { max-width: 760px; }

@media (max-width: 768px) {
  .readonly-grid { grid-template-columns: repeat(2, 1fr); }
  .card-sub { display: none; }
}
</style>
