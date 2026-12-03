<template>
  <div class="plan-picker">
    <el-checkbox v-model="local.hasStopLoss" @change="onChange">有明确止损位</el-checkbox>
    <el-checkbox v-model="local.hasTarget" @change="onChange">有目标位</el-checkbox>
    <el-checkbox v-model="local.hasPositionPlan" @change="onChange">有仓位计划</el-checkbox>
    <div v-if="none" class="plan-warning">三项均未勾选</div>
  </div>
</template>
<script setup lang="ts">
import { ref, computed, watch } from 'vue'

const props = defineProps<{
  modelValue: any
}>()
const emit = defineEmits<{ 'update:modelValue': [value: any] }>()

const local = ref({ hasStopLoss: false, hasTarget: false, hasPositionPlan: false })
watch(() => props.modelValue, (v) => {
  local.value = {
    hasStopLoss: !!v?.hasStopLoss,
    hasTarget: !!v?.hasTarget,
    hasPositionPlan: !!v?.hasPositionPlan
  }
}, { immediate: true, deep: true })

const none = computed(() => !local.value.hasStopLoss && !local.value.hasTarget && !local.value.hasPositionPlan)

function onChange() {
  emit('update:modelValue', { ...local.value })
}
</script>
<style scoped>
.plan-picker { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 16px; }
.plan-picker :deep(.el-checkbox) { margin-right: 0; }
.plan-warning { font-size: 12px; color: #e6a23c; flex-basis: 100%; }
</style>
