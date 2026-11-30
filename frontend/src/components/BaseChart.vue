<template>
  <div v-loading="loading" class="chart-wrap" :style="{ height }">
    <div ref="chartEl" class="chart-canvas"></div>
    <div v-if="empty" class="chart-empty">
      <el-icon :size="22"><DataLine /></el-icon>
      <span>{{ emptyText }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import type { EChartsOption } from 'echarts'
import { DataLine } from '@element-plus/icons-vue'

const props = withDefaults(
  defineProps<{
    option: EChartsOption
    height?: string
    loading?: boolean
    empty?: boolean
    emptyText?: string
  }>(),
  {
    height: '300px',
    loading: false,
    empty: false,
    emptyText: '暂无数据'
  }
)

const chartEl = ref<HTMLDivElement>()
let chart: echarts.ECharts | null = null
let observer: ResizeObserver | null = null

function render(): void {
  if (!chartEl.value || props.empty) return
  const width = chartEl.value.clientWidth
  if (width === 0) return
  if (!chart) {
    chart = echarts.init(chartEl.value)
  }
  chart.setOption(props.option, true)
  chart.resize()
}

function handleResize(): void {
  chart?.resize()
}

onMounted(() => {
  nextTick(render)
  if (chartEl.value) {
    observer = new ResizeObserver(() => {
      if (!chart) {
        render()
      } else {
        chart.resize()
      }
    })
    observer.observe(chartEl.value)
  }
  window.addEventListener('resize', handleResize)
})

watch(
  () => props.option,
  () => nextTick(render),
  { deep: true }
)

watch(
  () => props.empty,
  (empty) => {
    if (!empty) nextTick(render)
  }
)

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  observer?.disconnect()
  observer = null
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.chart-wrap {
  position: relative;
  width: 100%;
  min-height: 120px;
}

.chart-canvas {
  width: 100%;
  height: 100%;
}

.chart-empty {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: var(--ink-400);
  font-size: 13px;
  background:
    linear-gradient(180deg, rgba(18, 181, 165, 0.05), transparent 70%),
    repeating-linear-gradient(0deg, transparent, transparent 39px, rgba(15, 37, 64, 0.035) 40px);
  border-radius: 12px;
}
</style>
