<template>
  <div class="behavior-tags">
    <div v-for="g in groups" :key="g.key" class="tag-group">
      <div class="group-title">
        {{ g.label }}
        <span v-if="g.required" class="required">必选</span>
        <span class="group-count">{{ countOf(g.key) }}/2</span>
      </div>
      <div class="tag-list">
        <el-tag v-for="t in tagsOf(g.key)" :key="t.id" size="small"
                :type="selected.includes(t.id) ? 'primary' : 'info'"
                :effect="selected.includes(t.id) ? 'dark' : 'plain'"
                class="tag-option" @click="toggle(t)">
          {{ t.name }}
        </el-tag>
        <span v-if="!tagsOf(g.key).length" class="tag-empty">无可用标签</span>
      </div>
    </div>
    <div class="tag-summary">已选 {{ selected.length }} 个标签</div>
  </div>
</template>
<script setup lang="ts">
import { computed, watch } from 'vue'
import { ElMessage } from 'element-plus'

const props = defineProps<{
  modelValue: number[]
  tags: any[]
  direction: string
}>()
const emit = defineEmits<{ 'update:modelValue': [value: number[]] }>()

const groups = computed(() => {
  const list = [
    { key: 'DECISION', label: '决策依据', required: true },
    { key: 'EXECUTION', label: '执行质量', required: true },
    { key: 'EMOTION', label: '情绪状态', required: true }
  ]
  if (props.direction === 'SELL') list.push({ key: 'SELL_REASON', label: '卖出原因', required: true })
  return list
})
const selected = computed(() => props.modelValue || [])
const usable = computed(() => (props.tags || []).filter(t =>
  t.direction === 'BOTH' || t.direction === props.direction))

function tagsOf(group: string) {
  return usable.value.filter(t => t.tagGroup === group)
}
function countOf(group: string) {
  const ids = new Set(tagsOf(group).map(t => t.id))
  return selected.value.filter(id => ids.has(id)).length
}

function toggle(t: any) {
  const ids = [...selected.value]
  const i = ids.indexOf(t.id)
  if (i >= 0) {
    ids.splice(i, 1)
  } else {
    if (countOf(t.tagGroup) >= 2) {
      ElMessage.warning('同一分类最多选择 2 个标签')
      return
    }
    ids.push(t.id)
  }
  emit('update:modelValue', ids)
}

watch(() => props.direction, () => {
  const valid = new Set(usable.value.map(t => t.id))
  const kept = selected.value.filter(id => valid.has(id))
  if (kept.length !== selected.value.length) emit('update:modelValue', kept)
})
</script>
<style scoped>
.behavior-tags { display: flex; flex-direction: column; gap: 14px; }
.tag-group { background: #fafbfc; border: 1px solid #ebeef5; border-radius: 8px; padding: 10px 12px; }
.group-title { font-size: 13px; font-weight: 600; color: #606266; margin-bottom: 8px; }
.required { font-size: 11px; color: #f56c6c; margin-left: 6px; font-weight: 400; }
.group-count { font-size: 11px; color: #c0c4cc; margin-left: 8px; font-weight: 400; }
.tag-list { display: flex; flex-wrap: wrap; gap: 8px; }
.tag-option { cursor: pointer; user-select: none; }
.tag-empty { font-size: 12px; color: #c0c4cc; }
.tag-summary { font-size: 13px; color: #909399; text-align: right; }
</style>
