<template>
  <div class="map-page" :class="{ 'is-amap': mapMode === 'amap' }">
    <!-- 页面最底部的地球：只露四分之一，主要交代中国版图，不接交互 -->
    <div class="bg-globe" aria-hidden="true"><HoloGlobe /></div>

    <!-- 左：标题 + 地图 -->
    <div class="stage-col">
      <header class="stage-head">
        <div class="sh-text">
          <span class="kicker mono">ORIGIN ATLAS · 产地溯源</span>
          <h1 class="font-display">从化香米产地地图</h1>
          <p v-if="loadErr" class="sh-err">基地档案暂时取不到，请稍后刷新</p>
          <p v-else>{{ bases.length }} 处基地 · 沿流溪河铺开</p>
        </div>
        <div class="sh-tools">
          <div class="view-switch" role="tablist" aria-label="地图视图">
            <button type="button" role="tab" :aria-selected="mapMode === 'holo'"
              :class="{ on: mapMode === 'holo' }" @click="switchMode('holo')">
              <span class="vs-dot" aria-hidden="true"></span>全息投影
            </button>
            <button type="button" role="tab" :aria-selected="mapMode === 'amap'"
              :class="{ on: mapMode === 'amap' }" @click="switchMode('amap')">
              <span class="vs-dot" aria-hidden="true"></span>高德地图
            </button>
          </div>
        </div>
      </header>

      <div class="map-area">
        <!-- 两套图叠在同一块里：切的时候一个淡出、一个淡入，中间不做硬跳 -->
        <ConghuaMap ref="mapRef" :class="{ 'is-off': mapMode !== 'holo' }"
          :bases="bases" :active-key="activeKey" @pick="pickBase" />
        <transition name="view-fade">
          <AmapView v-if="mapMode === 'amap'" ref="amapRef"
            :bases="bases" :active-key="activeKey" @pick="pickBase" />
        </transition>

        <div class="compass" aria-hidden="true"><span class="cp-n">北</span><i class="cp-needle"></i></div>
        <div class="map-legend" aria-hidden="true">
          <span class="lg-t">图例</span>
          <span><i class="lg-dot"></i>基地</span>
          <span><i class="lg-line"></i>流溪河</span>
        </div>
        <p class="map-hint mono">
          {{ mapMode === 'amap' ? '拖动查看 · 点光点看产区' : '点光点查看产区' }}
        </p>

        <!-- 基地签廊：各处基地沿一道弧线排在地图下沿，中间最高、两侧顺势落下；
             点签即选中，光束落在当前那一处，不必打开抽屉也知道每处基地叫什么 -->
        <nav v-if="bases.length" ref="arcEl" class="site-arc" aria-label="基地签廊">
          <span class="arc-line" aria-hidden="true"></span>
          <button v-for="(b, i) in bases" :key="b.id ?? b.name" type="button" class="arc-tag"
            :class="{ on: activeKey === baseKey(b) }" :style="arcPos(i)"
            :aria-pressed="activeKey === baseKey(b)" :title="b.name"
            @mouseenter="preview(b)" @focus="preview(b)" @click="pickBase(b)">
            <b class="mono">{{ String(i + 1).padStart(2, '0') }}</b>
            <span>{{ b.name }}</span>
          </button>
        </nav>
      </div>
    </div>

    <MapDetailCard :bases="bases" :active="active" :active-key="activeKey" :card-open="cardOpen"
      @toggle-card="cardOpen = !cardOpen" @zoom="openZoom" @zoom-leave="zoomShot = null"
      @open-full="openFull" @image-error="onImageError" @locate="focusOnGlobe"
      @next="nextBase" @open-amap="openAmap" @pick="pickBase" />

    <MapImagePreview :bases="bases" :zoom-shot="zoomShot" :full-shot="fullShot"
      @close-full="fullShot = null" />
    <!-- 窄屏底部两个入口 -->
    <div class="mobile-bar">
      <button type="button" @click="cardOpen = true">产区详情</button>
    </div>

    <!-- 窄屏卡片是浮层，点遮罩收起 -->
    <div v-if="isNarrow && cardOpen" class="sheet-mask" @click="cardOpen = false"></div>
  </div>
</template>

<script setup>
import { computed, defineAsyncComponent, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { baseList } from '../api'
/* 背景地球（Three.js）/高德（v-if 切换时才渲染）/抽屉与大图预览（非首屏）异步加载，拆出地图主包 */
const HoloGlobe = defineAsyncComponent(() => import('../components/HoloGlobe.vue'))
import ConghuaMap from '../components/ConghuaMap.vue'
const AmapView = defineAsyncComponent(() => import('../components/AmapView.vue'))
import MapDetailCard from '../components/MapDetailCard.vue'
const MapImagePreview = defineAsyncComponent(() => import('../components/MapImagePreview.vue'))

const bases = ref([])
const loadErr = ref(false)
const activeKey = ref('')
const mapRef = ref(null)
const amapRef = ref(null)

/* 上次看的是哪种图，下次进来还是那种 */
const mapMode = ref(localStorage.getItem('map-mode') === 'amap' ? 'amap' : 'holo')
/* 窄屏默认收起：卡片在手机上是一层浮起来的浮层 */
const isNarrow = ref(window.matchMedia('(max-width: 980px)').matches)
const cardOpen = ref(!isNarrow.value)

const baseKey = (b) => String(b.id ?? b.name)
const active = computed(() => bases.value.find((b) => baseKey(b) === activeKey.value) || null)

/* 悬停看图：在图片左侧弹一张大图，不要被卡片的 overflow 剪掉，所以用 fixed 层 */
const zoomShot = ref(null)
const openZoom = (event, item) => {
  if (!item || isNarrow.value || !window.matchMedia('(hover: hover)').matches) return
  const box = event.currentTarget.getBoundingClientRect()
  const w = Math.min(420, Math.round(window.innerWidth * 0.32))
  const h = Math.round((w * 9) / 16)
  let top = box.top + box.height / 2 - h / 2
  top = Math.max(12, Math.min(top, window.innerHeight - h - 12))
  zoomShot.value = {
    src: item.image || '/images/origin-field.webp',
    name: item.name,
    item,
    w,
    top,
    right: window.innerWidth - box.left + 16
  }
}

/* 点图放大：铺满一屏 */
const fullShot = ref(null)
const onImageError = (event) => {
  const img = event.currentTarget
  if (img.dataset.fallbackApplied) return
  img.dataset.fallbackApplied = 'true'
  img.src = '/images/origin-field.webp'
}
const openFull = (item) => {
  if (!item) return
  zoomShot.value = null
  fullShot.value = { src: item.image || '/images/origin-field.webp', name: item.name, item }
}

const switchMode = (mode) => {
  mapMode.value = mode
  localStorage.setItem('map-mode', mode)
}

const pickBase = (b) => {
  activeKey.value = baseKey(b)
  cardOpen.value = true
}

/* 签廊定位：第 i 张签离中线多远，按抛物线落下多少（半径很大，所以只是一道浅弧）。
   间距跟着签廊实际宽度走：基地多了或窗口窄了，签牌自动收窄、靠拢，两端不再被遮罩吃掉 */
const ARC_R = 3600
const ARC_TAG_MAX = 110
const ARC_TAG_MIN = 76
const arcEl = ref(null)
const arcW = ref(900)
const arcCount = computed(() => Math.max(bases.value.length, 1))
/* 一排签的总宽不超过签廊宽（留 12px 余量），单张最宽 110、最窄 76，再窄才靠两行换行排布 */
const arcStep = computed(() => Math.min(116, Math.max((arcW.value - 12) / arcCount.value, ARC_TAG_MIN)))
const arcTagW = computed(() => Math.max(ARC_TAG_MIN, Math.min(ARC_TAG_MAX, arcStep.value - 6)))
const arcPos = (i) => {
  const n = arcCount.value
  const x = (i - (n - 1) / 2) * arcStep.value
  return {
    width: `${arcTagW.value}px`,
    transform: `translate(calc(-50% + ${x}px), ${Math.round((x * x) / (2 * ARC_R))}px)`,
  }
}
let arcRo = null
const watchArc = () => {
  if (!arcEl.value) return
  arcW.value = arcEl.value.clientWidth || arcW.value
  if (!arcRo && window.ResizeObserver) {
    arcRo = new ResizeObserver(() => {
      if (arcEl.value) arcW.value = arcEl.value.clientWidth || arcW.value
    })
  }
  arcRo?.observe(arcEl.value)
}

/* 抽屉里划过就预览：地图光点与右侧卡片同步换 */
const preview = (b) => {
  activeKey.value = baseKey(b)
}


const nextBase = () => {
  if (!bases.value.length) return
  const i = bases.value.findIndex((b) => baseKey(b) === activeKey.value)
  const next = bases.value[(i + 1) % bases.value.length]
  pickBase(next)
  focusOnGlobe()
}

const focusOnGlobe = () => {
  const b = active.value
  if (!b) return
  cardOpen.value = true
  if (mapMode.value === 'amap') amapRef.value?.focusActive()
  else mapRef.value?.focusOn(Number(b.longitude), Number(b.latitude))
}

/* 单点直连高德：不切视图也能看真实位置 */
const openAmap = (b) => {
  if (!b) return
  const pos = `${Number(b.longitude).toFixed(6)},${Number(b.latitude).toFixed(6)}`
  const url = `https://uri.amap.com/marker?position=${pos}&name=${encodeURIComponent(b.name || '产地')}`
    + '&src=conghua-rice&coordinate=gaode&callnative=0'
  window.open(url, '_blank', 'noopener')
}

/* 大图 → 抽屉 → 窄屏详情卡，按层级从上往下关 */
const onKey = (e) => {
  if (e.key !== 'Escape') return
  if (fullShot.value) fullShot.value = null
  else if (isNarrow.value && cardOpen.value) cardOpen.value = false
}

const mq = window.matchMedia('(max-width: 980px)')
/* 跨过 980px 这一档时，详情卡跟着切回该档的默认开合：宽屏展开、窄屏收起 */
const onMq = (e) => {
  isNarrow.value = e.matches
  cardOpen.value = !e.matches
}

onMounted(async () => {
  mq.addEventListener('change', onMq)
  window.addEventListener('keydown', onKey)
  try {
    bases.value = await baseList()
    loadErr.value = false
    if (bases.value.length) activeKey.value = baseKey(bases.value[0])
  } catch {
    bases.value = []
    loadErr.value = true
  }
  /* 签廊是 bases 有了之后才渲染的，等它落位再量宽度 */
  await nextTick()
  watchArc()
})

onBeforeUnmount(() => {
  mq.removeEventListener('change', onMq)
  window.removeEventListener('keydown', onKey)
  arcRo?.disconnect()
  arcRo = null
})
</script>

<style scoped>
/* ============ 整页深色；主体恰好一屏，页脚在折叠线之下（往下滑可见） ============ */
.map-page {
  position: relative;
  z-index: 2;
  /* 主体 = 视口 − 导航(56) − 内容顶距(14)；定高不靠 flex 抢，页脚才会被挤到折叠线下面 */
  flex: none;
  height: calc(100vh - 70px);
  /* 兜底：视口矮到连标题带签廊都排不开时才允许长出滚动条（620 高的窗口仍是一屏） */
  min-height: 520px;
  display: flex;
  gap: 14px;
  margin: 0 -28px;
  padding: 6px 22px 12px;
  overflow: hidden;
  color: #dff6ff;
  background:
    radial-gradient(ellipse 90% 55% at 50% -8%, rgba(58,182,206, .12), transparent 60%),
    radial-gradient(ellipse 110% 75% at 50% 112%, rgba(30,90,120, .14), transparent 56%),
    linear-gradient(180deg, #07131d 0%, #050d14 52%, #050d14 100%);
}
/* 深色只在本页盒内铺一层（fixed 会被本页的 overflow:hidden 裁掉，铺不到页脚那一段） */
.map-page::before {
  content: ""; position: absolute; inset: 0; z-index: -1; background: #050d14;
}
/* 这一页不再是「锁死一屏」的工具页：外壳恢复滚动，页脚照常显示在主体下面 */
:global(body:has(.map-page) .content) {
  display: flex; flex-direction: column;
  min-height: 0; padding-bottom: 0;
}
/* 整幅深色挂在外壳上：外壳占满文档全高全宽，主体两侧与页脚上方都不会露出纸色底 */
:global(body:has(.map-page) .consumer) { background: #050d14; }
/* 保险：这一页任何出血元素都不许撑出横向滚动条（浅色滚动条轨道会在页面底部留一条浅色带） */
:global(body:has(.map-page)) { background: #050d14; overflow-x: hidden; }

/* ---------- 页面最底部的地球：只露约四分之一，退到左下角，不与从化抢画面 ---------- */
.bg-globe {
  position: absolute;
  left: -7%;
  top: 12%;
  width: 52%;
  aspect-ratio: 1 / 1;
  z-index: 1;
  pointer-events: none;
  opacity: .95;
  transition: opacity .24s ease;
  /* 两层遮罩相交：球缘一圈自然收边，向右再收一道，让中国版图整个留在球面里 */
  -webkit-mask-image:
    radial-gradient(ellipse 50% 50% at 50% 50%, #000 56%, rgba(0, 0, 0, .55) 80%, transparent 100%),
    linear-gradient(100deg, #000 0%, #000 70%, rgba(0, 0, 0, .35) 87%, transparent 100%);
  -webkit-mask-composite: source-in;
  mask-image:
    radial-gradient(ellipse 50% 50% at 50% 50%, #000 56%, rgba(0, 0, 0, .55) 80%, transparent 100%),
    linear-gradient(100deg, #000 0%, #000 70%, rgba(0, 0, 0, .35) 87%, transparent 100%);
  mask-composite: intersect;
}
/* 高德底图是不透明实图，地球只会在地图左侧露出一条亮边，像渲染出错；切到高德就把球收掉 */
.map-page.is-amap .bg-globe { opacity: 0; }

/* ---------- 左列 ---------- */
.stage-col {
  position: relative;
  z-index: 3;
  flex: 1 1 auto;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stage-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 14px 20px;
  flex-wrap: wrap;
}
.sh-text { min-width: 0; }
.sh-text .kicker {
  font-family: var(--mono);
  font-size: 8.5px; letter-spacing: .26em;
  color: rgba(110,220,245, .85);
}
.sh-text h1 {
  margin: 4px 0 2px;
  font-family: "Songti SC", "STSong", "SimSun", "Noto Serif SC", serif;
  font-weight: 600;
  font-size: clamp(20px, 1.9vw, 26px);
  letter-spacing: .04em;
  color: #dff6ff;
  line-height: 1.2;
}
.sh-text p {
  margin: 0;
  color: #b9dcea;
  font-family: var(--serif); font-size: 11.5px; letter-spacing: .02em;
}
.sh-text p.sh-err { color: #f0a58c; }

.sh-tools { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }

.view-switch {
  display: flex; gap: 2px; padding: 2px;
  border: 1px solid rgba(58,182,206, .35);
  border-radius: 2px;
  background: rgba(5,17,25, .72);
}
.view-switch button {
  display: inline-flex; align-items: center; gap: 6px;
  height: 26px; padding: 0 11px;
  border: 0; border-radius: 1px;
  background: transparent;
  color: #b9dcea;
  font-family: var(--serif); font-size: 11.5px; letter-spacing: .08em;
  cursor: pointer;
  transition: color var(--dur-fast), background var(--dur-fast);
}
.view-switch .vs-dot { width: 4px; height: 4px; border-radius: 50%; background: currentColor; opacity: .45; }
.view-switch button:hover { color: #fffdf7; }
.view-switch button.on {
  color: #eaf8ff;
  background: linear-gradient(180deg, rgba(58,200,230, .18), rgba(58,200,230, .05));
  box-shadow: inset 0 0 0 1px rgba(158,248,255, .32);
}
.view-switch button.on .vs-dot { opacity: 1; box-shadow: 0 0 8px rgba(158,248,255, .9); }

.all-btn {
  display: inline-flex; align-items: center; gap: 6px;
  height: 30px; padding: 0 12px;
  border: 1px solid rgba(110,220,245, .34);
  border-radius: 2px;
  background: linear-gradient(180deg, rgba(58,200,230, .12), rgba(58,200,230, .03));
  color: #dff6ff;
  font-family: var(--serif); font-size: 11.5px; letter-spacing: .1em;
  cursor: pointer;
  transition: border-color var(--dur-fast), background var(--dur-fast);
}
.all-btn b { font-family: var(--mono); font-weight: 400; font-size: 11px; color: rgba(190,240,255, .8); }
.all-btn:hover { border-color: rgba(158,248,255, .68); background: rgba(58,200,230, .18); }

/* ---------- 地图区 ---------- */
.map-area {
  position: relative;
  flex: 1 1 auto;
  min-height: 0;
  border-radius: 3px;
}
/* 从化主体底下垫一层柔暗底：地球只在地图外缘透出来，不再从区界里穿过去 */
.map-area::before {
  content: "";
  position: absolute;
  inset: -8% -4%;
  pointer-events: none;
  background: radial-gradient(ellipse 52% 68% at 72% 46%,
    rgba(5,13,20, .97) 0%,
    rgba(5,13,20, .94) 38%,
    rgba(5,13,20, .72) 62%,
    rgba(5,13,20, .3) 82%,
    rgba(5,13,20, 0) 96%);
}
/* 两套地图都铺满这块区域；不用 grid，避免高度被内容反过来撑大 */
.map-area :deep(.holo),
.map-area :deep(.amap-wrap) {
  position: absolute;
  inset: 0;
  height: auto;
  min-height: 0;
}
/* 全息图退场：淡出 + 轻微缩一点，别让两套图硬切 */
.map-area :deep(.holo) {
  transition: opacity .4s var(--ease-out), transform .4s var(--ease-out), filter .4s var(--ease-out);
}
.map-area :deep(.holo.is-off) {
  opacity: 0;
  transform: scale(.986);
  filter: blur(1.5px);
  pointer-events: none;
}
/* 高德图进场 */
.view-fade-enter-active, .view-fade-leave-active {
  transition: opacity .36s ease, transform .4s var(--ease-out);
}
.view-fade-enter-from, .view-fade-leave-to {
  opacity: 0;
  transform: scale(1.012);
}

.map-hint {
  /* 抬到签廊上面：签牌两端最低会落到签廊底部，提示放在同一水平线上必然压住 01 / 07 */
  position: absolute; right: 10px; bottom: 104px;
  margin: 0;
  color: rgba(190,225,240, .72);
  font-size: 9px; letter-spacing: .16em;
  pointer-events: none;
}

/* ---------- 基地签廊（压在地图下沿，不占地图高度） ---------- */
.site-arc {
  /* 两端签牌顺着弧线落下，底边要留出安全区，否则会贴到主体边缘被切掉 */
  position: absolute; left: 50%; bottom: 8px; z-index: 4; transform: translateX(-50%);
  width: min(1040px, 96%); height: 106px;
  pointer-events: none;
  /* 遮罩只收最外侧 3%：签牌都排在容器内，再宽的淡出会把首尾两张洗成灰影 */
  -webkit-mask-image: linear-gradient(90deg, transparent, #000 3%, #000 97%, transparent);
  mask-image: linear-gradient(90deg, transparent, #000 3%, #000 97%, transparent);
}
.arc-line {
  position: absolute; left: 50%; top: 26px;
  width: 2000px; height: 2000px; margin-left: -1000px;
  border-radius: 50%;
  border-top: 1px solid rgba(158,248,255, .34);
  -webkit-mask-image: linear-gradient(90deg, transparent, #000 20%, #000 80%, transparent);
  mask-image: linear-gradient(90deg, transparent, #000 20%, #000 80%, transparent);
  pointer-events: none;
}
.arc-tag {
  position: absolute; left: 50%; top: 26px; box-sizing: border-box;
  display: flex; flex-direction: column; align-items: center; gap: 1px;
  /* 宽度由 arcPos 按签廊实际宽度给（76–110），这里只是脚本没量到时的兜底 */
  width: 110px; min-height: 54px; padding: 6px 7px 7px;
  border: 1px solid rgba(158,248,255, .22); border-top: 0; border-radius: 0 0 3px 3px;
  background: linear-gradient(180deg, rgba(8,26,38, .96), rgba(5,17,25, .88));
  color: rgba(223,246,255, .92); text-align: center; cursor: pointer; pointer-events: auto;
  transition: transform .2s var(--ease-out), color .18s ease, border-color .18s ease, background-color .18s ease;
}
.arc-tag b { color: rgba(158,248,255, .6); font-size: 8.5px; font-weight: 400; letter-spacing: .2em; }
/* 基地名最多两行：宁可换行也不把名字截成「从化生态丝苗…」 */
.arc-tag span {
  display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2;
  max-width: 100%; overflow: hidden;
  font-family: var(--serif); font-size: 11.5px; line-height: 1.35;
  text-overflow: ellipsis; word-break: break-word; white-space: normal;
}
/* 落在当前基地上的一束光 */
.arc-tag::before { content: ""; position: absolute; left: 50%; bottom: 100%; width: 54px; height: 46px; margin-left: -27px;
  background: radial-gradient(ellipse 50% 100% at 50% 100%, rgba(158,248,255, .3), transparent 72%); opacity: 0; transition: opacity .3s ease; pointer-events: none; }
.arc-tag:hover { color: #fff; border-color: rgba(158,248,255, .5); }
.arc-tag.on { color: #fff; border-color: rgba(158,248,255, .7); background: linear-gradient(180deg, rgba(8,26,38, .96), rgba(4,10,16, .82)); }
.arc-tag.on b { color: #9ef8ff; }
.arc-tag.on::before { opacity: 1; }
.arc-tag:focus-visible { outline: 2px solid #9ef8ff; outline-offset: 2px; }

/* ---------- 窄屏 ---------- */
.mobile-bar { display: none; }
.sheet-mask { display: none; }

@media (max-width: 980px) {
  .map-page {
    flex-direction: column;
    gap: 8px;
    margin: 0 -18px;
    padding: 4px 14px 10px;
    /* 窄屏是上下堆叠的，固定一屏高会把地图压扁：改为至少一屏，内容多了就往下长 */
    height: auto;
    min-height: calc(100vh - 70px);
  }
  .bg-globe { left: -46%; top: 34%; width: 92%; opacity: .26; }
  .stage-head { align-items: flex-start; }
  .sh-text h1 { font-size: 20px; }
  /* 窄屏排不开一排签：光点与「全部产区」抽屉已经够用 */
  .site-arc { display: none; }
  .map-area { min-height: 320px; }
  .sheet-mask {
    display: block;
    position: fixed; inset: 0; z-index: 302;
    background: rgba(4,10,16, .55);
  }

  .mobile-bar {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
    margin-top: auto;
  }
  .mobile-bar button {
    min-height: 40px;
    border: 1px solid rgba(110,220,245, .3);
    border-radius: 2px;
    background: rgba(58,200,230, .1);
    color: #dff6ff;
    font-family: var(--serif); font-size: 12.5px; letter-spacing: .1em;
    cursor: pointer;
  }
  .mobile-bar button:last-child { border-color: rgba(58,182,206, .4); background: rgba(5,17,25, .85); color: #dff6ff; }

  .map-hint { display: none; }
}

@media (prefers-reduced-motion: reduce) {
  .arc-tag, .arc-tag::before { transition: none; }
  .map-area :deep(.holo), .view-fade-enter-active, .view-fade-leave-active { transition: opacity .2s linear; }
  .map-area :deep(.holo.is-off), .view-fade-enter-from, .view-fade-leave-to { transform: none; filter: none; }
}

/* ===== 重设计层（已回冷青全息，见文件末尾覆盖） ===== */
.map-page{background:radial-gradient(ellipse 90% 55% at 50% -8%,rgba(58,182,206,.12),transparent 60%),radial-gradient(ellipse 110% 75% at 50% 112%,rgba(30,90,120,.14),transparent 56%),linear-gradient(180deg,#07131d,#050d14 52%,#050d14);color:#dff6ff}
.stage-head{border-bottom:3px double rgba(110,220,245,.4);padding-bottom:10px}
.sh-text .kicker{color:#6edcf5;font-size:9.5px}
.sh-text h1{font-family:var(--display);color:#eaf8ff;letter-spacing:.08em}
.sh-text p{color:rgba(223,246,255,.78)}
.view-switch{border-color:rgba(110,220,245,.4);border-radius:3px;background:rgba(5,13,20,.72)}
.view-switch button{min-height:44px;padding:0 16px;color:rgba(223,246,255,.82);border-radius:2px}
.view-switch button.on{color:#04202c;background:linear-gradient(180deg,#6edcf5,#2f9db8);box-shadow:inset 0 0 0 1.5px rgba(223,246,255,.65)}
.all-btn{min-height:44px;padding:0 18px;border-color:var(--cinnabar);border-radius:3px;background:var(--cinnabar);color:#eaf8ff;box-shadow:inset 0 0 0 1.5px rgba(223,246,255,.55)}
.all-btn b{color:#f6ded2}
.all-btn:hover{background:#8f2b19;border-color:#8f2b19}
.map-area::after{content:"";position:absolute;right:-70px;top:-70px;width:300px;height:300px;border-radius:50%;pointer-events:none;background:repeating-radial-gradient(circle,transparent 0 26px,rgba(110,220,245,.13) 26px 27px,transparent 27px 54px);opacity:.8}
.compass{position:absolute;right:14px;top:12px;z-index:5;width:58px;height:58px;border:1px solid rgba(110,220,245,.55);border-radius:50%;background:rgba(5,13,20,.55);pointer-events:none}
.compass::before,.compass::after{content:"";position:absolute;left:50%;top:50%;background:rgba(110,220,245,.35)}
.compass::before{width:1px;height:44px;transform:translate(-50%,-50%)}
.compass::after{width:44px;height:1px;transform:translate(-50%,-50%)}
.cp-n{position:absolute;left:50%;top:3px;transform:translateX(-50%);font-family:var(--callig);font-size:13px;color:#6edcf5;line-height:1}
.cp-needle{position:absolute;left:50%;top:50%;width:0;height:0;border-left:5px solid transparent;border-right:5px solid transparent;border-bottom:20px solid var(--cinnabar);transform:translate(-50%,-96%) rotate(14deg);transform-origin:50% 96%}
.map-legend{position:absolute;left:12px;bottom:118px;z-index:5;display:flex;align-items:center;gap:14px;padding:9px 14px;border:1px solid rgba(110,220,245,.45);border-radius:3px;background:rgba(5,13,20,.78);box-shadow:inset 0 0 0 3px rgba(5,13,20,.78),inset 0 0 0 4px rgba(110,220,245,.25);color:rgba(223,246,255,.92);font-family:var(--serif);font-size:11.5px;letter-spacing:.1em;pointer-events:none}
.lg-t{font-family:var(--callig);font-size:14px;color:#6edcf5}
.map-legend span{display:inline-flex;align-items:center;gap:6px}
.lg-dot{width:8px;height:8px;border-radius:50%;background:#6edcf5;box-shadow:0 0 8px rgba(110,220,245,.9)}
.lg-line{width:22px;height:2px;background:linear-gradient(90deg,transparent,#7fa3ad,transparent)}
.map-hint{color:rgba(223,246,255,.72);font-size:10px}
.arc-line{border-top-color:rgba(110,220,245,.5)}
.arc-tag{border-color:rgba(110,220,245,.4);border-radius:0 0 3px 3px;background:linear-gradient(180deg,rgba(8,26,38,.96),rgba(5,17,25,.88));color:rgba(223,246,255,.92);box-shadow:inset 0 0 0 3px rgba(5,17,25,.6),inset 0 0 0 4px rgba(110,220,245,.16)}
.arc-tag::after{content:"";position:absolute;left:50%;top:-5px;width:7px;height:7px;border-radius:50%;background:#6edcf5;transform:translateX(-50%)}
.arc-tag b{color:#6edcf5}
.arc-tag.on{border-color:var(--cinnabar);background:linear-gradient(180deg,rgba(74,32,20,.97),rgba(8,20,28,.92))}
.arc-tag.on b{display:inline-block;background:var(--cinnabar);color:#eaf8ff;padding:1px 6px;border-radius:2px;transform:rotate(-2deg)}
@media(max-width:980px){.compass{width:46px;height:46px}.map-legend{bottom:12px;left:8px;padding:7px 10px}.mobile-bar button{min-height:48px;border-radius:3px}}
@media(prefers-reduced-motion:reduce){.view-switch button,.all-btn{transition:none}}


/* ===== 3D 升级层（已回冷青，见文件末尾覆盖） ===== */
/* 页眉标题浮起：金字多层投影，像舆图题签压在夜色上 */
.sh-text h1{text-shadow:0 1px 0 rgba(110,220,245,.55),0 3px 10px rgba(0,0,0,.55),0 10px 26px rgba(0,0,0,.4)}
.sh-text .kicker{display:inline-flex;align-items:center;gap:8px}
.sh-text .kicker::before{content:"";width:7px;height:7px;border-radius:50%;background:#6edcf5;box-shadow:0 0 10px 2px rgba(110,220,245,.75);animation:field-lamp 2.6s ease-in-out infinite}
@keyframes field-lamp{0%,100%{opacity:.55;box-shadow:0 0 6px 1px rgba(110,220,245,.45)}50%{opacity:1;box-shadow:0 0 13px 3px rgba(110,220,245,.85)}}
/* 视图切换立体滑块：金色滑块在全息/高德间滑动 */
.view-switch{position:relative;isolation:isolate;box-shadow:inset 0 2px 6px rgba(0,0,0,.55),0 1px 0 rgba(110,220,245,.18)}
.view-switch::before{content:"";position:absolute;z-index:-1;top:2px;bottom:2px;left:2px;width:calc(50% - 3px);border-radius:2px;background:linear-gradient(180deg,#9ef8ff,#3ab6ce 55%,#25809c);box-shadow:0 3px 8px -2px rgba(0,0,0,.6),inset 0 1px 0 rgba(230,250,255,.85),inset 0 -2px 0 rgba(10,60,80,.45);transition:transform .42s cubic-bezier(.34,1.4,.4,1)}
.map-page.is-amap .view-switch::before{transform:translateX(calc(100% + 2px))}
.view-switch button.on{background:transparent;box-shadow:none}
.view-switch button:active{transform:translateY(1px)}
/* 全部产区按钮立体按压 */
.all-btn{box-shadow:0 3px 0 #6e2113,0 8px 16px -8px rgba(0,0,0,.65),inset 0 0 0 1.5px rgba(223,246,255,.55);transition:transform var(--dur-fast),box-shadow var(--dur-fast),background var(--dur-fast)}
.all-btn:hover{transform:translateY(-1px);box-shadow:0 4px 0 #6e2113,0 12px 20px -8px rgba(0,0,0,.65),inset 0 0 0 1.5px rgba(223,246,255,.55)}
.all-btn:active{transform:translateY(2px);box-shadow:0 1px 0 #6e2113,inset 0 0 0 1.5px rgba(223,246,255,.55)}
/* 罗盘针缓摆，像河风里微颤 */
.cp-needle{animation:needle-sway 5.5s ease-in-out infinite}
@keyframes needle-sway{0%,100%{transform:translate(-50%,-96%) rotate(9deg)}50%{transform:translate(-50%,-96%) rotate(19deg)}}
/* 图例：基地光点呼吸、流溪河水纹流动 */
.lg-dot{animation:field-lamp 2.6s ease-in-out infinite}
.lg-line{background:linear-gradient(90deg,transparent,#7fa3ad 30%,#cfe0e2 50%,#7fa3ad 70%,transparent);background-size:200% 100%;animation:river-flow 3.2s linear infinite}
@keyframes river-flow{from{background-position:200% 0}to{background-position:-100% 0}}
/* 签廊：每张签是田边一盏灯，稻穗竖纹底；选中时光点泛起水波涟漪 */
.arc-tag{background-image:repeating-linear-gradient(90deg,rgba(110,220,245,.05) 0 1px,transparent 1px 9px),linear-gradient(180deg,rgba(8,26,38,.96),rgba(5,17,25,.88));transition:color .18s ease,border-color .18s ease,filter .2s ease,box-shadow .25s ease}
.arc-tag:hover{filter:brightness(1.22);box-shadow:0 10px 22px -12px rgba(0,0,0,.8),inset 0 0 0 3px rgba(5,17,25,.6),inset 0 0 0 4px rgba(110,220,245,.3)}
.arc-tag::after{box-shadow:0 0 8px 1px rgba(110,220,245,.8)}
.arc-tag.on::after{background:#9ef8ff;animation:ripple 2.2s ease-out infinite}
@keyframes ripple{0%{box-shadow:0 0 0 0 rgba(110,220,245,.65),0 0 10px 2px rgba(110,220,245,.9)}70%{box-shadow:0 0 0 13px rgba(110,220,245,0),0 0 10px 2px rgba(110,220,245,.9)}100%{box-shadow:0 0 0 13px rgba(110,220,245,0),0 0 10px 2px rgba(110,220,245,.9)}}
.arc-tag.on{box-shadow:0 14px 28px -14px rgba(0,0,0,.85),inset 0 0 18px rgba(58,182,206,.14)}
.arc-line{filter:drop-shadow(0 0 5px rgba(110,220,245,.35))}
@media(prefers-reduced-motion:reduce){.sh-text .kicker::before,.lg-dot,.lg-line,.cp-needle,.arc-tag.on::after{animation:none}.view-switch::before,.all-btn{transition:none}.all-btn:hover,.all-btn:active,.view-switch button:active{transform:none}}


/* ===== 空隙+切换阴影修正 ===== */
.map-page { gap: 10px; padding: 6px 14px 10px 22px; }
.view-switch {
  box-shadow: none;
  border: 1px solid rgba(58,182,206, .45);
  background: rgba(5,13,20, .85);
  padding: 3px; gap: 3px;
}
.view-switch::before { content: none; }
.view-switch button {
  color: rgba(223,246,255, .85);
  background: transparent;
  box-shadow: none;
  transition: background .2s ease, color .2s ease;
}
.view-switch button:hover { color: #eaf8ff; background: rgba(58,182,206, .16); }
.view-switch button.on {
  background: #3ab6ce;
  color: #04202c;
  font-weight: 700;
  box-shadow: none;
}
.view-switch button.on:hover { background: #55c8e0; color: #04202c; }
.view-switch button:active { transform: none; }
.view-switch button.on .vs-dot { box-shadow: none; }
.all-btn {
  background: var(--cinnabar);
  border: 1px solid var(--cinnabar);
  color: #eaf8ff;
  box-shadow: 0 8px 18px -12px rgba(166, 51, 31, .8);
  transition: background .2s ease, box-shadow .2s ease;
}
.all-btn:hover {
  background: #b83d22;
  border-color: #b83d22;
  transform: none;
  box-shadow: 0 10px 20px -12px rgba(166, 51, 31, .85);
}
.all-btn:active { transform: none; box-shadow: 0 4px 10px -8px rgba(166, 51, 31, .8); }
@media (prefers-reduced-motion: reduce) {
  .view-switch button, .all-btn { transition: none; }
}

/* ===== 回冷青全息 + 阴影/边界清理（2026-12-30 用户要求原色） ===== */
/* 页眉：单线分隔，标题去多层投影 */
.stage-head { border-bottom: 1px solid rgba(110,220,245,.32); }
.sh-text h1 { text-shadow: none; color: #eaf8ff; }
.sh-text .kicker { color: #6edcf5; }
.sh-text .kicker::before { background: #6edcf5; box-shadow: 0 0 6px 1px rgba(110,220,245,.6); animation: none; }
.sh-text p { color: rgba(223,246,255,.8); }
/* 视图切换：纯色实底，无滑块/渐变/inset 阴影 */
.view-switch {
  box-shadow: none;
  border: 1px solid rgba(110,220,245,.45);
  background: rgba(5,17,25,.88);
}
.view-switch::before { content: none; }
.view-switch button { color: rgba(223,246,255,.85); background: transparent; box-shadow: none; }
.view-switch button:hover { color: #eaf8ff; background: rgba(58,182,206,.18); }
.view-switch button.on { background: #3ab6ce; color: #04202c; font-weight: 700; box-shadow: none; }
.view-switch button.on:hover { background: #55c8e0; color: #04202c; }
.view-switch button.on .vs-dot { box-shadow: none; }
/* 全部产区：朱砂纯色实底，一道柔影 */
.all-btn {
  background: var(--cinnabar); border: 1px solid var(--cinnabar); color: #fff4ec;
  box-shadow: 0 8px 18px -12px rgba(166,51,31,.8);
}
.all-btn:hover { background: #b83d22; border-color: #b83d22; box-shadow: 0 10px 20px -12px rgba(166,51,31,.85); }
.all-btn:active { box-shadow: 0 4px 10px -8px rgba(166,51,31,.8); }
/* 罗盘/图例：单层细边，无内描边环 */
.compass { border: 1px solid rgba(110,220,245,.5); background: rgba(5,17,25,.72); box-shadow: none; }
.cp-n { color: #6edcf5; }
.map-legend {
  border: 1px solid rgba(110,220,245,.45);
  background: rgba(5,17,25,.88);
  box-shadow: 0 10px 24px -16px rgba(0,0,0,.85);
  color: rgba(223,246,255,.92);
}
.lg-t { color: #6edcf5; }
.lg-dot { background: #9ef8ff; box-shadow: 0 0 6px rgba(158,248,255,.8); animation: none; }
.map-hint { color: rgba(223,246,255,.75); }
.map-area::after { opacity: .3; }
/* 签牌：统一细线单层边，纯色底，一道柔影 */
.arc-line { border-top-color: rgba(110,220,245,.4); filter: none; }
.arc-tag {
  border: 1px solid rgba(110,220,245,.38);
  background: rgba(5,17,25,.92);
  background-image: none;
  color: rgba(223,246,255,.92);
  box-shadow: 0 10px 22px -16px rgba(0,0,0,.85);
}
.arc-tag b { color: #6edcf5; }
.arc-tag::after { background: #9ef8ff; box-shadow: 0 0 6px rgba(158,248,255,.8); }
.arc-tag::before { background: radial-gradient(ellipse 50% 100% at 50% 100%, rgba(110,220,245,.22), transparent 72%); }
.arc-tag:hover { filter: none; border-color: rgba(158,248,255,.65); box-shadow: 0 12px 24px -16px rgba(0,0,0,.9); }
.arc-tag.on { border-color: var(--cinnabar); background: rgba(46,18,14,.95); box-shadow: 0 12px 24px -16px rgba(0,0,0,.9); }
.arc-tag.on::after { background: #f0a58c; animation: none; box-shadow: 0 0 6px rgba(240,165,140,.8); }
.arc-tag:focus-visible { outline: 2px solid #9ef8ff; outline-offset: 2px; }
.mobile-bar button { border-color: rgba(110,220,245,.45); background: rgba(58,182,206,.14); color: #dff6ff; box-shadow: none; }
.mobile-bar button:last-child { border-color: rgba(110,220,245,.45); background: rgba(5,17,25,.9); color: #dff6ff; }
@media (prefers-reduced-motion: reduce) {
  .view-switch button, .all-btn, .arc-tag { transition: none; }
}

/* ===== 空隙+按钮阴影终修（2026-12-30 用户截图） ===== */
/* 地图页全幅铺满：内容容器 1240 居中在宽屏右侧留大黑空隙，这里出血到视口宽 */
.map-page {
  width: 100vw;
  margin-left: calc(50% - 50vw);
  margin-right: 0;
  padding: 6px 22px 12px;
}
/* 按钮纯色平涂：强制去掉一切渐变/滑块/内阴影/投影叠加 */
.view-switch { background: #07131d !important; box-shadow: none !important; }
.view-switch::before, .view-switch::after { content: none !important; }
.view-switch button {
  background: transparent !important;
  background-image: none !important;
  box-shadow: none !important;
}
.view-switch button.on { background: #3ab6ce !important; color: #04202c !important; }
.view-switch button.on:hover { background: #55c8e0 !important; }
.all-btn {
  background: #a6331f !important;
  background-image: none !important;
  box-shadow: none !important;
}
.all-btn:hover { background: #b83d22 !important; box-shadow: none !important; }
.all-btn:active { box-shadow: none !important; }

/* ===== 空隙修正二：解除容器限宽代替 100vw 出血（出血会顶出滚动条宽） ===== */
:global(body:has(.map-page) .content) {
  max-width: none;
  padding-left: 0;
  padding-right: 0;
}
.map-page {
  width: auto;
  margin-left: 0;
  margin-right: 0;
  padding: 6px 22px 12px;
}

/* 地图页全部按钮去阴影去渐变 */
.map-page button {
  box-shadow: none !important;
  background-image: none !important;
  text-shadow: none !important;
  filter: none !important;
}
.map-page button::before, .map-page button::after { box-shadow: none !important; }

/* 按钮暗带根源：.map-area::before 柔暗垫 inset:-8% 向上溢出盖住页眉按钮。
   垫层收回地图区内，页眉提层到垫层之上。 */
.map-area::before { inset: 0; }
.stage-head { position: relative; z-index: 6; }
</style>
