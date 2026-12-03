<template>
  <div class="login-wrap">
    <el-card class="login-card">
      <h2>StockNote 登录</h2>
      <el-form @submit.prevent="submit">
        <el-form-item label="账号"><el-input v-model="username" autocomplete="username" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="password" type="password" autocomplete="current-password" show-password @keyup.enter="submit" /></el-form-item>
        <el-alert v-if="error" :title="error" type="error" show-icon class="mb" />
        <el-button type="primary" style="width:100%" :loading="loading" @click="submit">登录</el-button>
      </el-form>
    </el-card>
  </div>
</template>
<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '@/api'
import { useAuthStore } from '@/stores/auth'

const username = ref(''), password = ref(''), error = ref(''), loading = ref(false)
const router = useRouter(), auth = useAuthStore()

async function submit() {
  loading.value = true
  error.value = ''
  try {
    const r: any = await api.login(username.value, password.value)
    auth.setTokens(r.data.accessToken, r.data.refreshToken)
    router.push('/dashboard')
  } catch (e: any) {
    error.value = e.response?.data?.message || '登录失败'
  } finally {
    loading.value = false
  }
}
</script>
<style scoped>
.login-wrap { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: linear-gradient(135deg, #1d3b5c, #409EFF); }
.login-card { width: 360px; max-width: 92vw; }
.mb { margin-bottom: 12px; }
</style>
