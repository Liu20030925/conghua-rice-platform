<template>
  <!-- 从化区全息图：ECharts 的 geo + effectScatter。
       区界、涟漪、缩放拖拽、点击命中都由它承担；科幻感靠外面这几层光效叠出来。 -->
  <div class="holo" :class="{ 'is-ready': ready }">
    <div ref="box" class="holo-chart"></div>

    <!-- 扫描光带 -->
    <span class="holo-scan" aria-hidden="true"></span>
    <!-- 投影底座 -->
    <span class="holo-base" aria-hidden="true"></span>

    <!-- 四角刻度 -->
    <svg class="holo-ticks" viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">
      <path d="M1 5V1h5" />
      <path d="M94 1h5v4" />
      <path d="M1 95v4h5" />
      <path d="M94 99h5v-4" />
    </svg>

    <span class="holo-hud mono" aria-hidden="true">
      <b>CONGHUA</b> · 23°32′N 113°35′E · {{ sites.length }} SITES
    </span>

    <p v-if="!ready" class="holo-loading mono">正在投影…</p>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import echarts from '../utils/echarts'

const props = defineProps({
  bases: { type: Array, default: () => [] },
  activeKey: { type: [String, Number], default: '' }
})
const emit = defineEmits(['pick'])

const box = ref(null)
const ready = ref(false)

let chart = null
let ro = null

const clean = () => props.bases.filter(
  (b) => Number.isFinite(Number(b.longitude)) && Number.isFinite(Number(b.latitude))
)

const siteData = () => clean().map((b) => ({
  name: b.name,
  value: [Number(b.longitude), Number(b.latitude)],
  base: b
}))

const sites = ref([])
/* 系统开了“减少动态效果”：不再用波纹，改静态光点，图不动 */
const noMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const dotType = noMotion ? 'scatter' : 'effectScatter'
/* 区界的真实包络，交给 geo.boundingCoords，避免被周边碎形撑大后贴边 */
let bounds = null

const activeData = () => {
  const hit = sites.value.find((s) => String(s.base.id ?? s.base.name) === String(props.activeKey))
  return hit ? [hit] : []
}

/* 宽屏时分给左边地球一块，窄屏没有那个位置，区图就回正居中 */
const isNarrow = () => window.matchMedia('(max-width: 980px)').matches
const layoutOf = () => (isNarrow()
  ? { layoutCenter: ['50%', '48%'], layoutSize: '76%' }
  : { layoutCenter: ['70%', '47%'], layoutSize: '76%' })

const option = () => ({
  animation: !noMotion,
  animationDuration: 900,
  animationEasing: 'cubicOut',
  tooltip: {
    trigger: 'item',
    backgroundColor: 'rgba(5, 17, 25, .92)',
    borderColor: 'rgba(120, 230, 250, .45)',
    borderWidth: 1,
    padding: [8, 11],
    textStyle: { color: '#dff6ff', fontSize: 12 },
    extraCssText: 'box-shadow: 0 0 24px rgba(60,200,230,.25); border-radius: 2px;',
    formatter: (p) => {
      const b = p.data && p.data.base
      if (!b) return ''
      return `<b style="color:#ffe9c6">${b.name}</b><br/><span style="color:#8fc8dc">${b.address || '广州市从化区'}</span>`
    }
  },
  geo: {
    map: 'conghua',
    /* 这页只看不拖：交互只留“点光点看详情” */
    roam: false,
    ...(bounds ? { boundingCoords: bounds } : {}),
    ...layoutOf(),
    itemStyle: {
      areaColor: {
        type: 'linear', x: 0, y: 0, x2: 0.55, y2: 1,
        colorStops: [
          { offset: 0, color: 'rgba(58, 182, 206, .66)' },
          { offset: 0.55, color: 'rgba(30, 120, 148, .56)' },
          { offset: 1, color: 'rgba(14, 64, 88, .5)' }
        ]
      },
      borderColor: 'rgba(158, 248, 255, .95)',
      borderWidth: 1.6,
      shadowColor: 'rgba(80, 226, 255, .85)',
      shadowBlur: 20
    },
    emphasis: {
      disabled: false,
      itemStyle: { areaColor: 'rgba(124, 240, 255, .28)' },
      label: { show: false }
    },
    select: { disabled: true },
    label: { show: false }
  },
  series: [
    {
      type: dotType,
      coordinateSystem: 'geo',
      zlevel: 2,
      rippleEffect: { brushType: 'stroke', scale: 3.6, period: 4.2, number: 2 },
      symbolSize: 9,
      itemStyle: {
        color: '#ffe6b8',
        shadowBlur: 14,
        shadowColor: 'rgba(255, 190, 110, .95)',
        borderColor: 'rgba(255, 216, 158, .55)',
        borderWidth: 1.4
      },
      label: {
        show: true,
        position: 'top',
        distance: 7,
        formatter: (p) => String(p.dataIndex + 1).padStart(2, '0'),
        color: 'rgba(255, 232, 196, .78)',
        fontFamily: 'monospace',
        fontSize: 10
      },
      emphasis: { scale: 1.4 },
      /* 基地挨得近时编号会叠在一起：先按四向错开，还叠的再上下推开 */
      labelLayout: { hideOverlap: true, moveOverlap: 'shiftY' },
      data: sites.value.map((pt, i) => ({
        ...pt,
        /* 七处挨得近，编号按四向轮流错开，避免叠在一起 */
        label: { position: ['top', 'right', 'bottom', 'left'][i % 4] }
      }))
    },
    {
      type: dotType,
      coordinateSystem: 'geo',
      zlevel: 3,
      silent: true,
      rippleEffect: { brushType: 'stroke', scale: 5.4, period: 2.6, number: 3 },
      symbolSize: 17,
      itemStyle: {
        color: '#fffaf0',
        shadowBlur: 26,
        shadowColor: 'rgba(255, 206, 120, 1)'
      },
      /* 选中那处挂一枚名牌，省得回右侧卡片找名字 */
      label: {
        show: true,
        position: 'bottom',
        distance: 14,
        formatter: (p) => (p.data && p.data.name) || '',
        color: '#ffeccd',
        fontSize: 11,
        fontFamily: 'inherit',
        backgroundColor: 'rgba(5, 16, 24, .84)',
        borderColor: 'rgba(255, 206, 140, .42)',
        borderWidth: 1,
        borderRadius: 2,
        padding: [4, 8]
      },
      data: activeData()
    }
  ]
})

const bind = () => {
  chart.on('click', (p) => {
    const b = p.data && p.data.base
    if (b) emit('pick', b)
  })
}

onMounted(async () => {
  try {
    const geo = await fetch('/geo/conghua.json').then((r) => r.json())
    echarts.registerMap('conghua', geo)

    let lonMin = Infinity; let lonMax = -Infinity
    let latMin = Infinity; let latMax = -Infinity
    for (const f of geo.features || []) {
      const g = f.geometry
      if (!g) continue
      const polys = g.type === 'Polygon' ? [g.coordinates] : (g.coordinates || [])
      for (const poly of polys) {
        for (const ring of poly) {
          for (const [lon, lat] of ring) {
            if (lon < lonMin) lonMin = lon
            if (lon > lonMax) lonMax = lon
            if (lat < latMin) latMin = lat
            if (lat > latMax) latMax = lat
          }
        }
      }
    }
    if (Number.isFinite(lonMin)) {
      /* 四周各留 4% 的呼吸，别贴着画布边 */
      const padLon = (lonMax - lonMin) * 0.05
      const padLat = (latMax - latMin) * 0.05
      bounds = [[lonMin - padLon, latMax + padLat], [lonMax + padLon, latMin - padLat]]
    }

    sites.value = siteData()

    await nextTick()
    chart = echarts.init(box.value, null, { renderer: 'canvas' })
    chart.setOption(option())
    bind()
    if (import.meta.env.DEV) box.value.__chart = chart

    /* 切到高德时这块是 display:none，尺寸变成 0；此时 resize 会让 ECharts 内部报错 */
    let narrowNow = isNarrow()
    ro = new ResizeObserver(() => {
      const el2 = box.value
      if (!chart || !el2) return
      if (el2.clientWidth === 0 || el2.clientHeight === 0) return
      const now = isNarrow()
      if (now !== narrowNow) {
        narrowNow = now
        chart.setOption({ geo: layoutOf() })
      }
      chart.resize()
    })
    ro.observe(box.value)

    ready.value = true
  } catch (e) {
    // eslint-disable-next-line no-console -- 取不到区界要留痕，页面不至于空白
    console.warn('[holo] 区界加载失败', e)
    ready.value = true
  }
})

watch(() => props.activeKey, () => {
  if (!chart) return
  chart.setOption({ series: [{}, { data: activeData() }] })
})

watch(() => props.bases.length, () => {
  if (!chart) return
  sites.value = siteData()
  chart.setOption({ series: [{ data: sites.value }, { data: activeData() }] })
})

/* 不能拖拽了，“在图上定位”改成让那颗点闪一下，位置本来就在图中央 */
const focusOn = () => {
  if (!chart) return
  chart.setOption({ series: [{}, { symbolSize: 26 }] })
  window.setTimeout(() => {
    if (chart) chart.setOption({ series: [{}, { symbolSize: 17 }] })
  }, 520)
}

defineExpose({ focusOn })

onBeforeUnmount(() => {
  ro?.disconnect()
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.holo {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 380px;
  opacity: 0;
  transition: opacity .9s var(--ease-out);
}
.holo.is-ready { opacity: 1; }
.holo-chart { position: absolute; inset: 0; }

/* 底纹：极淡的点阵，舞台的空处不至于是一块死黑 */
.holo::before {
  content: ""; position: absolute; inset: 0;
  z-index: 0;
  pointer-events: none;
  background-image: radial-gradient(rgba(110, 210, 235, .16) 1px, transparent 1px);
  background-size: 26px 26px;
  -webkit-mask-image: radial-gradient(ellipse 76% 76% at 50% 48%, #000 30%, transparent 82%);
  mask-image: radial-gradient(ellipse 76% 76% at 50% 48%, #000 30%, transparent 82%);
  opacity: .5;
}
.holo-chart :deep(canvas) { outline: none; }

/* 扫描带：一条很淡的横向光，慢慢自上而下扫过 */
.holo-scan {
  position: absolute; left: 4%; right: 4%; top: 0;
  height: 46%;
  z-index: 2;
  pointer-events: none;
  background: linear-gradient(180deg,
    rgba(120, 236, 255, 0) 0%,
    rgba(120, 236, 255, .05) 62%,
    rgba(150, 246, 255, .14) 88%,
    rgba(120, 236, 255, 0) 100%);
  mask-image: linear-gradient(90deg, transparent, #000 12%, #000 88%, transparent);
  animation: holo-scan 7.5s cubic-bezier(.45, 0, .55, 1) infinite;
}
@keyframes holo-scan {
  0% { transform: translateY(-46%); opacity: 0; }
  12% { opacity: 1; }
  88% { opacity: 1; }
  100% { transform: translateY(220%); opacity: 0; }
}

/* 底座：地面上那圈投出来的光 */
.holo-base {
  position: absolute; left: 12%; right: 12%; bottom: 1%;
  height: 22%;
  z-index: 1;
  pointer-events: none;
  border-radius: 50%;
  background: radial-gradient(ellipse at center,
    rgba(72, 214, 232, .22) 0%,
    rgba(40, 140, 170, .08) 45%,
    rgba(10, 30, 42, 0) 72%);
  filter: blur(8px);
}

.holo-ticks {
  position: absolute; inset: 0;
  z-index: 2;
  width: 100%; height: 100%;
  pointer-events: none;
}
.holo-ticks path {
  fill: none;
  stroke: rgba(130, 226, 244, .4);
  stroke-width: 1;
  vector-effect: non-scaling-stroke;
}

.holo-hud {
  position: absolute; left: 10px; bottom: 6px;
  display: none;
  z-index: 3;
  color: rgba(150, 226, 240, .48);
  font-size: 9px; letter-spacing: .16em;
  pointer-events: none;
}
.holo-hud b { color: rgba(198, 248, 255, .85); font-weight: 400; letter-spacing: .22em; }

.holo-loading {
  position: absolute; inset: 0;
  display: grid; place-items: center;
  margin: 0;
  color: rgba(150, 226, 240, .5);
  font-size: 10px; letter-spacing: .22em;
}

@media (max-width: 980px) {
  .holo { min-height: 320px; }
  .holo-scan { animation: none; opacity: .35; transform: translateY(60%); }
}

@media (prefers-reduced-motion: reduce) {
  .holo-scan { animation: none; opacity: .3; transform: translateY(70%); }
}
</style>
