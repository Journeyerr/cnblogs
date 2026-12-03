<template>
  <div class="review-form-page">
    <el-card class="form-card">
      <template #header>
        <div class="card-header">
          <div>
            <span class="card-title">{{ id ? '编辑复盘' : '新增复盘' }}</span>
            <span class="card-sub">记录交易决策的得与失</span>
          </div>
        </div>
      </template>

      <el-form :model="form" label-width="96px" class="review-form">
        <div class="section-title">基础信息</div>
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="一句话总结这次复盘" />
        </el-form-item>

        <div class="section-title">复盘内容</div>
        <el-form-item label="正文">
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="记录交易过程、判断依据与结果" />
        </el-form-item>
        <el-form-item label="改进计划">
          <el-input v-model="form.improvement" type="textarea" :rows="3" placeholder="下次如何做得更好" />
        </el-form-item>

        <div class="section-title">关联与评分</div>
        <el-form-item label="关联交易">
          <el-select v-model="form.tradeIds" multiple filterable collapse-tags collapse-tags-tooltip
                     placeholder="可多选" style="width:100%">
            <el-option v-for="t in trades" :key="t.id" :label="tradeLabel(t)" :value="t.id" />
          </el-select>
        </el-form-item>
        <div class="score-grid">
          <el-form-item label="情绪评分">
            <div class="score-cell">
              <el-rate v-model="form.emotionScore" :max="5" />
              <span class="score-hint">{{ scoreText(form.emotionScore) }}</span>
            </div>
          </el-form-item>
          <el-form-item label="执行评分">
            <div class="score-cell">
              <el-rate v-model="form.executionScore" :max="5" />
              <span class="score-hint">{{ scoreText(form.executionScore) }}</span>
            </div>
          </el-form-item>
        </div>
        <el-form-item label="图片">
          <ImageUploader v-model="form.attachmentIds" biz-type="REVIEW" :biz-id="id || 0" :existing-files="existingFiles" />
        </el-form-item>
        <el-form-item class="form-actions">
          <el-button type="primary" @click="save">保存</el-button>
          <el-button @click="$router.back()">返回</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>
<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { api } from '@/api'
import ImageUploader from '@/components/ImageUploader.vue'

const route = useRoute(), router = useRouter()
const id = computed(() => route.params.id ? Number(route.params.id) : 0)
const form = ref<any>({
  reviewDate: new Date().toISOString().slice(0, 10), tradeIds: [], title: '',
  content: '', improvement: '', emotionScore: 3, executionScore: 3,
  attachmentIds: []
})
const trades = ref<any[]>([])
const existingFiles = ref<any[]>([])

function tradeLabel(t: any) {
  const time = String(t.tradeTime || '').replace('T', ' ').slice(0, 16)
  const name = t.instrumentName || t.instrumentCode || '-'
  const direction = t.direction === 'BUY' ? '买入' : '卖出'
  return `${time} - ${name} - ${direction}`
}
function scoreText(score: number) {
  return ['未评分', '很差', '较差', '一般', '较好', '很好'][score] || ''
}
async function save() {
  const payload = { ...form.value, reviewDate: new Date().toISOString().slice(0, 10) }
  try {
    if (id.value) await api.reviews.update(id.value, payload)
    else await api.reviews.create(payload)
    ElMessage.success('已保存')
    router.push('/reviews')
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '保存失败')
  }
}
onMounted(async () => {
  const all = (await api.trades.page({ page: 1, size: 100 }) as any).data.records
  const cutoff = new Date()
  cutoff.setDate(cutoff.getDate() - 5)
  cutoff.setHours(0, 0, 0, 0)
  trades.value = all.filter((t: any) => t.tradeTime && new Date(t.tradeTime.replace(' ', 'T')) >= cutoff)
  if (id.value) {
    const r: any = await api.reviews.get(id.value)
    form.value = { ...form.value, ...r.data }
    const files: any = await api.attachments.list('REVIEW', id.value)
    existingFiles.value = files.data || []
  }
})
</script>
<style scoped>
.review-form-page { max-width: 860px; margin: 0 auto; }
.form-card { border-radius: 10px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.card-title { font-size: 16px; font-weight: 600; }
.card-sub { font-size: 12px; color: #909399; margin-left: 10px; font-weight: 400; }

.review-form { max-width: 780px; }
.section-title {
  display: flex; align-items: center; gap: 10px;
  font-size: 13px; font-weight: 600; color: #606266;
  margin: 6px 0 18px;
}
.section-title::after { content: ''; flex: 1; height: 1px; background: #ebeef5; }
.score-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 0 16px; }
.score-cell { display: flex; align-items: center; gap: 10px; }
.score-hint { font-size: 12px; color: #909399; }
.tag-picker {
  display: flex; flex-wrap: wrap; gap: 8px;
  max-height: 170px; overflow-y: auto; padding: 2px;
}
.tag-option { cursor: pointer; user-select: none; transition: transform .15s, box-shadow .15s; }
.tag-option:hover { transform: translateY(-1px); box-shadow: 0 2px 6px rgba(0,0,0,.08); }
.tag-empty { font-size: 13px; color: #c0c4cc; }
.form-actions { margin-top: 8px; }

@media (max-width: 768px) {
  .score-grid { grid-template-columns: 1fr; }
  .card-sub { display: none; }
}
</style>
