<template>
  <div>
    <el-card class="ceil-card">
      <h2>{{ detail.name || detail.code }} <small>{{ detail.code }} · {{ detail.market }}</small></h2>
      <div>
        最新价：<span :class="detail.changePercent >= 0 ? 'up' : 'down'">{{ detail.lastPrice ?? '-' }}</span>
        涨跌幅：{{ detail.changePercent ?? '-' }}%
        <span v-if="detail.stale" class="stale-tag">行情缓存/暂不可用</span>
      </div>
    </el-card>
    <el-card><h3>日 K 与均线</h3><EChart :option="option" /></el-card>
  </div>
</template>
<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/api'
import EChart from '@/components/EChart.vue'

const code = useRoute().params.code as string
const detail = ref<any>({}), klines = ref<any[]>([])

const option = computed(() => {
  const dates = klines.value.map(p => p.date)
  const line = (key: string) => ({ type: 'line', data: klines.value.map(p => p[key]), smooth: true, showSymbol: false })
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['K线', 'MA5', 'MA10', 'MA20'] },
    xAxis: { type: 'category', data: dates },
    yAxis: { type: 'value', scale: true },
    series: [
      { name: 'K线', type: 'candlestick', data: klines.value.map(p => [p.open, p.close, p.low, p.high]) },
      { name: 'MA5', ...line('ma5') },
      { name: 'MA10', ...line('ma10') },
      { name: 'MA20', ...line('ma20') }
    ]
  }
})
onMounted(async () => {
  detail.value = (await api.instruments.detail(code) as any).data
  klines.value = (await api.instruments.klines(code) as any).data.points
})
</script>
