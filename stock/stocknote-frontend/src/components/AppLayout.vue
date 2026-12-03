<template>
  <el-container style="min-height:100vh">
    <el-aside v-if="!isMobile" width="210px" class="aside">
      <div class="logo">StockNote</div>
      <el-menu :router="true" :default-active="route.path" background-color="#001529" text-color="#bfcbd9" active-text-color="#409eff">
        <el-menu-item index="/dashboard"><span>仪表盘</span></el-menu-item>
        <el-menu-item index="/positions"><span>当前持仓</span></el-menu-item>
        <el-menu-item index="/trades"><span>交易记录</span></el-menu-item>
        <el-menu-item index="/trading-style"><span>交易风格</span></el-menu-item>
        <el-menu-item index="/reviews"><span>复盘</span></el-menu-item>
        <el-menu-item index="/settings"><span>设置与导出</span></el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-main class="app-main"><router-view /></el-main>
      <el-footer v-if="isMobile" class="tabbar">
        <el-button text @click="$router.push('/dashboard')">首页</el-button>
        <el-button text @click="$router.push('/positions')">持仓</el-button>
        <el-button text @click="$router.push('/trades')">交易</el-button>
        <el-button text @click="$router.push('/trading-style')">风格</el-button>
        <el-button text @click="$router.push('/reviews')">复盘</el-button>
        <el-button text @click="$router.push('/settings')">我的</el-button>
      </el-footer>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'
const route = useRoute()
const isMobile = window.innerWidth <= 768
</script>

<style scoped>
.aside { background: #001529; }
.logo { height: 56px; line-height: 56px; color: #fff; text-align: center; font-size: 18px; font-weight: 600; }
.tabbar { display: flex; justify-content: space-around; border-top: 1px solid #e4e7ed; background: #fff; padding: 6px 0; }
</style>
