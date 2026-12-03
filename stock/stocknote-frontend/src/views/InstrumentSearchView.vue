<template>
  <el-card>
    <el-input v-model="q" placeholder="输入代码或名称" style="max-width:420px" @keyup.enter="search">
      <template #append><el-button @click="search">搜索</el-button></template>
    </el-input>
    <el-table :data="rows" style="margin-top:12px">
      <el-table-column prop="code" label="代码" />
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="market" label="市场" />
      <el-table-column prop="type" label="类型" />
      <el-table-column label="最新价">
        <template #default="{ row }">
          <span :class="row.changePercent >= 0 ? 'up' : 'down'">{{ row.lastPrice ?? '-' }}</span>
          <span v-if="row.stale" class="stale-tag"> 缓存</span>
        </template>
      </el-table-column>
      <el-table-column label="涨跌幅">
        <template #default="{ row }"><span :class="row.changePercent >= 0 ? 'up' : 'down'">{{ row.changePercent ?? '-' }}%</span></template>
      </el-table-column>
      <el-table-column label="操作">
        <template #default="{ row }"><el-button link @click="$router.push(`/instruments/${row.code}`)">详情</el-button></template>
      </el-table-column>
    </el-table>
  </el-card>
</template>
<script setup lang="ts">
import { ref } from 'vue'
import { api } from '@/api'
const q = ref(''), rows = ref<any[]>([])
async function search() {
  if (!q.value) return
  const r: any = await api.instruments.search(q.value)
  rows.value = r.data
}
</script>
