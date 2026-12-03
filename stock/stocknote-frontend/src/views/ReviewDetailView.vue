<template>
  <div class="review-detail-page">
    <el-card v-loading="loading" class="detail-card">
      <template v-if="review">
        <div class="detail-head">
          <div>
            <h2 class="detail-title">{{ review.title }}</h2>
            <div class="detail-date">{{ review.reviewDate }} · 交易复盘</div>
          </div>
          <div class="head-actions">
            <el-button size="small" @click="$router.push(`/reviews/${id}/edit`)">编辑</el-button>
            <el-button size="small" @click="$router.push('/reviews')">返回列表</el-button>
          </div>
        </div>

        <div class="score-grid">
          <div class="score-card">
            <div class="score-label">情绪评分</div>
            <el-rate :model-value="review.emotionScore || 0" disabled />
          </div>
          <div class="score-card">
            <div class="score-label">执行评分</div>
            <el-rate :model-value="review.executionScore || 0" disabled />
          </div>
        </div>

        <div class="section">
          <div class="section-title">复盘正文</div>
          <div class="content-box">{{ review.content || '无正文' }}</div>
        </div>

        <div class="section">
          <div class="section-title">改进计划</div>
          <div class="content-box">{{ review.improvement || '暂无改进计划' }}</div>
        </div>

        <div v-if="review.tradeIds && review.tradeIds.length" class="section">
          <div class="section-title">关联交易</div>
          <div class="trade-list">
            <div v-for="t in relatedTrades" :key="t.id" class="trade-row">
              <el-tag :type="t.direction === 'BUY' ? 'danger' : 'success'" effect="plain" size="small">
                {{ t.direction === 'BUY' ? '买入' : '卖出' }}
              </el-tag>
              <span class="trade-name">{{ t.instrumentName || t.instrumentCode }}</span>
              <span class="trade-num">¥{{ Number(t.price || 0).toFixed(2) }} × {{ t.quantity }}</span>
              <span class="trade-time">{{ formatTime(t.tradeTime) }}</span>
            </div>
          </div>
        </div>

        <div v-if="review.imageUrls && review.imageUrls.length" class="section">
          <div class="section-title">图片</div>
          <div class="image-list">
            <el-image v-for="(url, i) in review.imageUrls" :key="i" :src="url"
                      :preview-src-list="review.imageUrls" fit="cover" class="review-image" />
          </div>
        </div>

        <div v-if="review.aiSummary || review.aiTradeComment" class="section ai-section">
          <div class="section-title ai-title">AI 复盘总结 <span class="ai-badge">DeepSeek</span></div>
          <div v-if="review.aiSummary" class="ai-summary-box">{{ review.aiSummary }}</div>
          <div v-if="review.aiTradeRating || review.aiTradeComment" class="ai-trade-box">
            <div class="ai-trade-head">
              <span class="ai-trade-label">交易评价</span>
              <el-rate v-if="review.aiTradeRating" :model-value="review.aiTradeRating" disabled />
              <span v-if="review.aiTradeRating" class="ai-score">{{ review.aiTradeRating }}/5</span>
            </div>
            <div v-if="review.aiTradeComment" class="ai-trade-comment">{{ review.aiTradeComment }}</div>
          </div>
        </div>
      </template>
      <el-empty v-else-if="!loading" description="复盘不存在或已删除" />
    </el-card>
  </div>
</template>
<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/api'

const route = useRoute()
const id = computed(() => Number(route.params.id))
const loading = ref(false)
const review = ref<any>(null)
const allTrades = ref<any[]>([])

const relatedTrades = computed(() => {
  const ids = new Set(review.value?.tradeIds || [])
  return allTrades.value.filter(t => ids.has(t.id))
})

function formatTime(v?: string) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 16)
}

onMounted(async () => {
  loading.value = true
  try {
    const r: any = await api.reviews.get(id.value)
    review.value = r.data
    const t: any = await api.trades.page({ page: 1, size: 100 })
    allTrades.value = t.data.records || []
  } finally {
    loading.value = false
  }
})
</script>
<style scoped>
.review-detail-page { max-width: 860px; margin: 0 auto; }
.detail-card { border-radius: 10px; }
.detail-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; margin-bottom: 20px; }
.detail-title { margin: 0; font-size: 20px; color: #303133; }
.detail-date { font-size: 13px; color: #909399; margin-top: 6px; }
.head-actions { display: flex; gap: 8px; }
.score-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; margin-bottom: 20px; }
.score-card { background: #f8f9fb; border-radius: 8px; padding: 12px 16px; }
.score-label { font-size: 12px; color: #909399; margin-bottom: 6px; }
.section { margin-bottom: 22px; }
.section-title {
  font-size: 13px; font-weight: 600; color: #606266;
  margin-bottom: 10px; padding-left: 8px; border-left: 3px solid #409eff;
}
.content-box {
  background: #fafafa; border-radius: 6px; padding: 12px 14px;
  font-size: 14px; color: #606266; line-height: 1.7; white-space: pre-wrap;
}
.ai-title { border-left-color: #764ba2; }
.ai-badge {
  font-size: 11px; font-weight: 400; color: #fff;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 10px; padding: 1px 8px; margin-left: 8px;
}
.ai-summary-box {
  background: linear-gradient(135deg, #f5f7ff 0%, #fdf5ff 100%);
  border: 1px solid #e8e0ff; border-radius: 8px; padding: 14px 16px;
  font-size: 14px; color: #4a4a6a; line-height: 1.8; white-space: pre-wrap;
}
.ai-section { margin-bottom: 0; }
.ai-trade-box {
  margin-top: 12px; background: #fff; border: 1px solid #e8e0ff;
  border-radius: 8px; padding: 12px 16px;
}
.ai-trade-head { display: flex; align-items: center; gap: 10px; }
.ai-trade-label { font-size: 13px; font-weight: 600; color: #764ba2; }
.ai-score { font-size: 13px; font-weight: 600; color: #764ba2; }
.ai-trade-comment {
  margin-top: 8px; font-size: 14px; color: #4a4a6a; line-height: 1.7; white-space: pre-wrap;
}
.trade-row { display: flex; align-items: center; gap: 10px; padding: 8px 4px; border-bottom: 1px solid #f0f2f5; }
.trade-name { flex: 1; font-size: 14px; color: #303133; }
.trade-num { font-size: 13px; color: #606266; font-variant-numeric: tabular-nums; }
.trade-time { font-size: 12px; color: #909399; }
.image-list { display: flex; flex-wrap: wrap; gap: 10px; }
.review-image { width: 140px; height: 140px; border-radius: 6px; }
@media (max-width: 768px) {
  .score-grid { grid-template-columns: 1fr; }
  .detail-head { flex-direction: column; }
}
</style>
