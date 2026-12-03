<template>
  <el-card>
    <h3>用户管理</h3>
    <p class="stale-tag">每个账号只能看到自己的交易、持仓、复盘、自选和数据统计。</p>
    <el-table :data="users" size="small" style="margin-bottom:12px">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" />
      <el-table-column label="创建时间">
        <template #default="{ row }">{{ (row.createdAt || '').replace('T', ' ').slice(0, 19) }}</template>
      </el-table-column>
    </el-table>
    <el-form inline :model="newUser" @submit.prevent>
      <el-form-item label="用户名"><el-input v-model="newUser.username" placeholder="至少3字符" style="width:160px" /></el-form-item>
      <el-form-item label="密码"><el-input v-model="newUser.password" type="password" placeholder="至少6位" style="width:160px" /></el-form-item>
      <el-form-item><el-button type="primary" @click="createUser">添加用户</el-button></el-form-item>
    </el-form>
    <el-divider />
    <h3>数据导出</h3>
    <p class="stale-tag">导出的是当前账号的数据。</p>
    <el-button @click="download('trades')">导出交易 CSV</el-button>
    <el-button @click="download('reviews')">导出复盘 CSV</el-button>
    <el-divider />
    <h3>备份说明</h3>
    <p>数据库备份见部署目录下的 <code>backup-mysql.sh</code>，建议每日 cron 执行并异地保存。</p>
    <p>附件目录由 Nginx 静态映射 <code>/uploads/</code>，请一并备份该目录。</p>
    <el-divider />
    <el-button type="danger" @click="logout">退出登录</el-button>
  </el-card>
</template>
<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { useRouter } from 'vue-router'

const auth = useAuthStore(), router = useRouter()
const users = ref<any[]>([])
const newUser = ref<any>({ username: '', password: '' })

async function loadUsers() {
  const r: any = await api.users.list()
  users.value = r.data || []
}
async function createUser() {
  try {
    await api.users.create(newUser.value)
    ElMessage.success('用户已创建')
    newUser.value = { username: '', password: '' }
    await loadUsers()
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '创建失败')
  }
}
async function download(type: string) {
  const r: any = type === 'trades' ? await api.exportTrades({}) : await api.exportReviews({})
  const url = URL.createObjectURL(new Blob([r], { type: 'text/csv;charset=utf-8' }))
  const a = document.createElement('a')
  a.href = url
  a.download = type + '.csv'
  a.click()
  URL.revokeObjectURL(url)
}
async function logout() {
  await api.logout()
  auth.logout()
  router.push('/login')
}
onMounted(() => loadUsers())
</script>
