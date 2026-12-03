<template><div ref="el" style="width:100%;height:300px"></div></template>
<script setup lang="ts">
import * as echarts from 'echarts'
import { onMounted, onBeforeUnmount, ref, watch } from 'vue'

const props = defineProps<{ option: any }>()
const el = ref<HTMLElement>()
let chart: any = null
let observer: ResizeObserver | null = null

onMounted(() => {
  chart = echarts.init(el.value!)
  chart.setOption(props.option)
  observer = new ResizeObserver(() => chart?.resize())
  observer.observe(el.value!)
})
watch(() => props.option, o => chart?.setOption(o, true))
onBeforeUnmount(() => {
  observer?.disconnect()
  chart?.dispose()
})
</script>
