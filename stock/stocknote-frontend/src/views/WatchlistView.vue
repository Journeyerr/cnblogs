<template>
  <el-card>
    <el-input v-model="code" placeholder="输入6位代码加入自选" style="max-width:320px">
      <template #append><el-button @click="add">添加</el-button></template>
    </el-input>
    <el-table :data="rows" style="margin-top:12px">
      <el-table-column prop="code" label="代码" />
      <el-table-column prop="name" label="名称" />
      <el-table-column label="最新价"><template #default="{ row }"><span :class="row.changePercent >= 0 ? 'up' : 'down'">{{ row.lastPrice ?? '-' }}</span></template></el-table-column>
      <el-table-column label="涨跌幅"><template #default="{ row }"><span :class="row.changePercent >= 0 ? 'up' : 'down'">{{ row.changePercent ?? '-' }}%</span></template></el-table-column>
      <el-table-column label="操作"><template #default="{ row }"><el-button link type="danger" @click="remove(row.id)">删除</el-button></template></el-table-column>
    </el-table>
  </el-card>
</template>
<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '@/api'
const code = ref(''), rows = ref<any[]>([])
async function load() { rows.value = (await api.watchlist.list() as any).data }
async function add() {
  try {
    await api.watchlist.add(code.value)
    ElMessage.success('已添加')
    code.value = ''
    load()
  } catch (e: any) { ElMessage.error(e.response?.data?.message || '添加失败') }
}
async function remove(id: number) { await api.watchlist.remove(id); load() }
onMounted(load)
</script>
