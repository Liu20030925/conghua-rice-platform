<template>
  <div ref="el" :style="{ height, width: '100%' }"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import echarts from '../utils/echarts'
/* 词云扩展随 EChart 一起异步加载，避免静态 import 把 echarts 拉进页面主包（原在 PersonalLearningDrawer） */
import 'echarts-wordcloud'

const props = defineProps({
  option: { type: Object, required: true },
  height: { type: String, default: '300px' }
})

const emit = defineEmits(['chart-click'])
const el = ref(null)
let chart = null
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)')

const withMotionContract = (option) => ({
  ...option,
  animation: reducedMotion.matches ? false : option.animation !== false,
  animationDuration: reducedMotion.matches ? 0 : Math.min(option.animationDuration ?? 260, 260),
  animationDurationUpdate: reducedMotion.matches ? 0 : Math.min(option.animationDurationUpdate ?? 200, 200),
  animationEasing: 'cubicOut',
  animationEasingUpdate: 'cubicOut'
})

const resize = () => { chart && chart.resize() }

onMounted(() => {
  chart = echarts.init(el.value)
  chart.setOption(withMotionContract(props.option), true)
  chart.on('click', (params) => emit('chart-click', params))
  window.addEventListener('resize', resize)
})

watch(() => props.option, (v) => { chart && chart.setOption(withMotionContract(v), true) }, { deep: true })

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  chart && chart.dispose()
})
</script>
