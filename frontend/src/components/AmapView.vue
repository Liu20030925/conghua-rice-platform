<template>
  <!-- 高德底图：给“想看真实地图”的人一个选择。
       Key 走 .env 的 VITE_AMAP_KEY；没有 Key 或加载失败时，退回一组直连高德的链接。 -->
  <div class="amap-wrap">
    <div v-if="error" class="amap-fallback">
      <p class="af-head mono">AMAP · 未能载入底图</p>
      <p class="af-note">{{ error }}</p>
      <ul class="af-list">
        <li v-for="(s, i) in sites" :key="s.key">
          <a :href="s.url" target="_blank" rel="noopener">
            <b class="mono">{{ String(i + 1).padStart(2, '0') }}</b>
            <span>{{ s.name }}</span>
            <em class="mono">在高德打开 ↗</em>
          </a>
        </li>
      </ul>
    </div>

    <div v-show="!error" ref="box" class="amap-box"></div>

    <p v-if="!ready && !error" class="amap-loading mono">正在接入高德底图…</p>

    <div v-if="ready && !error" class="amap-hud mono">
      <span>AMAP · 标准底图</span>
      <span>{{ sites.length }} SITES</span>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({
  bases: { type: Array, default: () => [] },
  activeKey: { type: [String, Number], default: '' }
})
const emit = defineEmits(['pick'])

const KEY = import.meta.env.VITE_AMAP_KEY || ''
const SCODE = import.meta.env.VITE_AMAP_JSCODE || ''

const box = ref(null)
const ready = ref(false)
const error = ref('')

let map = null
let markers = []
let amapPromise = null

const clean = () => props.bases.filter(
  (b) => Number.isFinite(Number(b.longitude)) && Number.isFinite(Number(b.latitude))
)

const uriOf = (b) => {
  const pos = `${Number(b.longitude).toFixed(6)},${Number(b.latitude).toFixed(6)}`
  return `https://uri.amap.com/marker?position=${pos}&name=${encodeURIComponent(b.name || '产地')}`
    + '&src=conghua-rice&coordinate=gaode&callnative=0'
}

const sites = ref([])
const syncSites = () => {
  sites.value = clean().map((b) => ({
    key: String(b.id ?? b.name),
    name: b.name,
    base: b,
    url: uriOf(b)
  }))
}

/* 只加载一次，切回来不重复注入 */
const loadAMap = () => {
  if (window.AMap) return Promise.resolve(window.AMap)
  if (amapPromise) return amapPromise
  if (!KEY) return Promise.reject(new Error('未配置 VITE_AMAP_KEY'))

  if (SCODE) window._AMapSecurityConfig = { securityJsCode: SCODE }

  const inject = new Promise((resolve, reject) => {
    const s = document.createElement('script')
    s.src = `https://webapi.amap.com/maps?v=2.0&key=${KEY}&plugin=AMap.Scale`
    s.async = true
    s.onload = () => (window.AMap ? resolve(window.AMap) : reject(new Error('高德脚本已加载但未就绪')))
    s.onerror = () => reject(new Error('高德脚本加载失败，检查网络或域名白名单'))
    document.head.appendChild(s)
  })
  /* 网络慢的时候别让“正在接入…”一直转：超时就换成直连链接 */
  const timeout = new Promise((_, reject) => {
    window.setTimeout(() => reject(new Error('高德底图加载超时，可先用下面的链接在高德里查看')), 12000)
  })
  amapPromise = Promise.race([inject, timeout])
  return amapPromise
}

/* 光点用 DOM 画，才能做出这种发光点 + 外圈脉冲 */
const dotHtml = (i, on) => `
  <span class="ampsite${on ? ' on' : ''}">
    <i class="ampsite-ring"></i>
    <i class="ampsite-core"></i>
    <b class="ampsite-num">${String(i + 1).padStart(2, '0')}</b>
  </span>
`

const paintMarkers = () => {
  if (!map || !window.AMap) return
  markers.forEach((m) => m.setMap(null))
  markers = []

  const list = clean()
  list.forEach((b, i) => {
    const on = String(b.id ?? b.name) === String(props.activeKey)
    const marker = new window.AMap.Marker({
      position: [Number(b.longitude), Number(b.latitude)],
      content: dotHtml(i, on),
      offset: new window.AMap.Pixel(-13, -13),
      zIndex: on ? 130 : 100,
      title: b.name
    })
    marker.on('click', () => emit('pick', b))
    marker.setMap(map)
    markers.push(marker)
  })
}

const focusActive = () => {
  if (!map) return
  const b = clean().find((x) => String(x.id ?? x.name) === String(props.activeKey))
  if (!b) return
  map.setZoomAndCenter(13, [Number(b.longitude), Number(b.latitude)])
}

onMounted(async () => {
  syncSites()
  try {
    const AMap = await loadAMap()
    await nextTick()
    /* 再等一帧，容器拿到真实高度后建图；否则 AMap 按 0×0 初始化，瓦片不出来 */
    await new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(r)))
    map = new AMap.Map(box.value, {
      zoom: 10,
      center: [113.62, 23.55],
      mapStyle: 'amap://styles/dark',
      features: ['bg', 'road', 'building'],
      showLabel: true,
      viewMode: '2D'
    })
    map.addControl(new AMap.Scale({ position: 'LB' }))
    paintMarkers()
    ready.value = true
    window.setTimeout(() => map && map.resize(), 260)
  } catch (e) {
    error.value = e.message || '高德底图不可用'
    ready.value = true
  }
})

/* 只换高亮；不自动挪图。原先选中项一变就 setZoomAndCenter，
   抽屉里划过一行图就跳一次，点一颗光点图也会重新对中 */
watch(() => props.activeKey, () => {
  paintMarkers()
})

watch(() => props.bases.length, () => {
  syncSites()
  paintMarkers()
})

defineExpose({ focusActive })

onBeforeUnmount(() => {
  markers.forEach((m) => m.setMap(null))
  markers = []
  map?.destroy()
  map = null
})
</script>

<style scoped>
.amap-wrap {
  position: relative;
  width: 100%; height: 100%;
  min-height: 320px;
  border-radius: 3px;
  overflow: hidden;
  border: 1px solid rgba(120, 210, 235, .22);
  box-shadow: inset 0 0 60px rgba(20, 80, 110, .35), 0 24px 48px -34px #000;
}
.amap-box {
  position: absolute; inset: 0;
  background: #06121a;
  /* 高德的暗色底偏闷，提一档亮度更像同一个人做的图 */
  filter: brightness(1.1) saturate(1.08) contrast(1.03);
}
.amap-loading {
  position: absolute; inset: 0;
  display: grid; place-items: center;
  margin: 0;
  color: rgba(160, 220, 240, .5);
  font-size: 10px; letter-spacing: .2em;
}
/* 左上角：左下角被高德的比例尺与版权条占着，放那儿会叠字 */
.amap-hud {
  position: absolute; left: 10px; top: 10px;
  padding: 3px 8px;
  border: 1px solid rgba(120, 210, 235, .2);
  border-radius: 2px;
  background: rgba(6, 16, 24, .62);
  display: flex; gap: 12px;
  color: rgba(150, 226, 240, .5);
  font-size: 9px; letter-spacing: .14em;
  pointer-events: none;
}

.amap-fallback { position: absolute; inset: 0; padding: 22px 20px; overflow: auto; }
.af-head { margin: 0; color: rgba(255, 210, 150, .8); font-size: 9.5px; letter-spacing: .2em; }
.af-note { margin: 10px 0 14px; color: rgba(200, 224, 236, .55); font-family: var(--serif); font-size: 12.5px; line-height: 1.8; }
.af-list { margin: 0; padding: 0; list-style: none; }
.af-list li + li { border-top: 1px solid rgba(120, 200, 230, .12); }
.af-list a {
  display: flex; align-items: baseline; gap: 12px;
  min-height: 40px; padding: 8px 0;
  color: rgba(226, 238, 246, .86); text-decoration: none;
  transition: color var(--dur-fast);
}
.af-list a:hover { color: #ffe9c8; }
.af-list b { color: rgba(255, 210, 150, .6); font-size: 10px; letter-spacing: .12em; }
.af-list span { flex: 1; font-size: 13px; }
.af-list em { font-style: normal; color: rgba(150, 226, 240, .6); font-size: 9.5px; letter-spacing: .1em; }
</style>

<!-- 光点是高德自己插进 DOM 的，作用域样式管不到，这里必须是全局 -->
<style>
.ampsite {
  position: relative;
  display: block;
  width: 26px; height: 26px;
  pointer-events: auto;
  cursor: pointer;
}
.ampsite-core {
  position: absolute; left: 50%; top: 50%;
  width: 10px; height: 10px;
  margin: -5px 0 0 -5px;
  border-radius: 50%;
  background: #ffe6b8;
  box-shadow: 0 0 12px rgba(255, 196, 120, .95), 0 0 26px rgba(255, 176, 96, .55);
  transition: transform .2s ease;
}
.ampsite-ring {
  position: absolute; left: 50%; top: 50%;
  width: 22px; height: 22px;
  margin: -11px 0 0 -11px;
  border-radius: 50%;
  border: 1px solid rgba(255, 214, 150, .85);
  animation: ampsite-pulse 2.6s ease-out infinite;
}
@keyframes ampsite-pulse {
  0% { transform: scale(.5); opacity: .9; }
  75% { transform: scale(1.9); opacity: 0; }
  100% { transform: scale(1.9); opacity: 0; }
}
.ampsite-num {
  position: absolute; left: 50%; top: -14px;
  transform: translateX(-50%);
  color: rgba(255, 232, 196, .8);
  font-family: var(--mono); font-size: 10px; font-weight: 400;
  letter-spacing: .1em;
  text-shadow: 0 0 8px rgba(0, 0, 0, .9);
  white-space: nowrap;
}
.ampsite.on .ampsite-core {
  transform: scale(1.4);
  background: #fffdf4;
  box-shadow: 0 0 16px rgba(255, 240, 210, 1), 0 0 34px rgba(255, 196, 120, .7);
}
.ampsite.on .ampsite-ring { border-color: rgba(255, 244, 220, 1); border-width: 2px; animation-duration: 1.8s; }
.ampsite.on .ampsite-num { color: #fff6e0; }

/* 高德的版权条与 logo 在暗底上太亮，压一档（这些节点由高德创建，只能全局命中） */
.amap-wrap .amap-copyright,
.amap-wrap .amap-logo {
  opacity: .3;
  filter: grayscale(1) brightness(.9);
}
.amap-wrap .amap-scale {
  background: rgba(6, 16, 24, .55);
  border-color: rgba(120, 210, 235, .25);
  color: rgba(180, 220, 235, .7);
}

@media (prefers-reduced-motion: reduce) {
  .ampsite-ring { animation: none; }
}
</style>
