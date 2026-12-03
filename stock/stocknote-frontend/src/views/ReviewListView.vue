<template>
  <div class="review-page">
    <el-card class="review-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">交易复盘 <span class="count-badge">{{ total }} 篇</span></span>
          <el-button type="primary" size="small" @click="$router.push('/reviews/new')">
            <span class="btn-plus">+</span> 新增复盘
          </el-button>
        </div>
      </template>

      <el-table :data="rows" stripe>
        <el-table-column label="日期" width="120">
          <template #default="{ row }"><span class="num">{{ row.reviewDate }}</span></template>
        </el-table-column>
        <el-table-column label="标题" min-width="180">
          <template #default="{ row }"><router-link :to="`/reviews/${row.id}`" class="review-title link">{{ row.title }}</router-link></template>
        </el-table-column>
        <el-table-column label="情绪评分" width="150">
          <template #default="{ row }"><el-rate :model-value="row.emotionScore || 0" disabled size="small" /></template>
        </el-table-column>
        <el-table-column label="执行评分" width="150">
          <template #default="{ row }"><el-rate :model-value="row.executionScore || 0" disabled size="small" /></template>
        </el-table-column>
        <el-table-column label="操作" width="130" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="$router.push(`/reviews/${row.id}/edit`)">编辑</el-button>
            <el-button link type="danger" size="small" @click="remove(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="mobile-list">
        <div v-for="r in rows" :key="r.id" class="review-item">
          <div class="item-head">
            <router-link :to="`/reviews/${r.id}`" class="review-title link">{{ r.title }}</router-link>
            <span class="item-date">{{ r.reviewDate }}</span>
          </div>
          <div class="item-scores">
            <div class="score-cell"><span class="score-label">情绪</span><el-rate :model-value="r.emotionScore || 0" disabled size="small" /></div>
            <div class="score-cell"><span class="score-label">执行</span><el-rate :model-value="r.executionScore || 0" disabled size="small" /></div>
          </div>
          <div class="item-actions">
            <el-button size="small" plain @click="$router.push(`/reviews/${r.id}/edit`)">编辑</el-button>
            <el-button size="small" type="danger" plain @click="remove(r.id)">删除</el-button>
          </div>
        </div>
      </div>

      <div class="pagination-wrap">
        <el-pagination layout="prev,pager,next" :total="total" :page-size="query.size" :current-page="query.page" @current-change="load" />
      </div>
      <el-empty v-if="!rows.length" description="暂无复盘记录，点击右上角开始记录" />
    </el-card>
  </div>
</template>
<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '@/api'

const query = ref<any>({ page: 1, size: 20 })
const rows = ref<any[]>([]), total = ref(0)

async function load(page = 1) {
  query.value.page = page
  const r: any = await api.reviews.page(query.value)
  rows.value = r.data.records
  total.value = r.data.total
}
async function remove(id: number) {
  await ElMessageBox.confirm('确认删除这篇复盘？')
  await api.reviews.remove(id)
  ElMessage.success('已删除')
  load()
}
onMounted(() => load())
</script>
<style scoped>
.review-card { border-radius: 10px; }
.review-card :deep(.el-table) { font-size: 14px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.card-title { font-size: 16px; font-weight: 600; }
.count-badge { font-size: 12px; color: #909399; font-weight: 400; margin-left: 6px; }
.btn-plus { font-size: 17px; font-weight: 700; line-height: 0; }
.review-title { font-weight: 600; color: #303133; }
.review-title.link { text-decoration: none; cursor: pointer; }
.review-title.link:hover { color: #409eff; }
.num { font-variant-numeric: tabular-nums; }
.pagination-wrap { display: flex; justify-content: center; padding: 16px 0 4px; }

.mobile-list { display: none; }
.review-item {
  background: #fff; border: 1px solid #ebeef5; border-radius: 10px;
  padding: 14px; margin-bottom: 12px;
}
.item-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 10px; }
.item-date { font-size: 12px; color: #909399; font-variant-numeric: tabular-nums; }
.item-scores {
  display: flex; gap: 16px; padding: 12px 0;
  border-top: 1px solid #f0f2f5; border-bottom: 1px solid #f0f2f5; margin-top: 12px;
}
.score-cell { display: flex; align-items: center; gap: 6px; }
.score-label { font-size: 12px; color: #909399; }
.item-actions { display: flex; gap: 8px; margin-top: 12px; }
.item-actions .el-button { flex: 1; margin: 0; }

@media (max-width: 768px) {
  .review-card :deep(.el-table) { display: none; }
  .mobile-list { display: block; }
}
</style>
