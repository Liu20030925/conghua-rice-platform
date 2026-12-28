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
          <button class="all-btn" type="button" @click="drawerOpen = true">
            全部产区 <b>{{ bases.length }}</b>
          </button>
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

    <!-- 右：详情卡（独立一列，压不到地图） -->
    <aside class="side" :class="{ 'is-closed': !cardOpen }">
      <button class="side-rail" type="button" :aria-expanded="cardOpen" aria-controls="origin-detail"
        :aria-label="cardOpen ? '收起详情' : '展开详情'" @click="cardOpen = !cardOpen">
        <span class="rail-caret" aria-hidden="true">{{ cardOpen ? '›' : '‹' }}</span>
        <span class="rail-text">{{ cardOpen ? '收起' : '产区详情' }}</span>
      </button>

      <div id="origin-detail" class="side-card" :class="{ 'is-empty': !active }" aria-live="polite">
        <span class="sc-glow" aria-hidden="true"></span>
        <template v-if="active">
          <div class="sc-head">
            <span class="sc-index mono">{{ idxLabel }}</span>
            <span class="sc-live mono"><i aria-hidden="true"></i>在产</span>
          </div>
          <figure v-if="active.image" class="sc-shot" role="button" tabindex="0"
            @mouseenter="openZoom($event, active)" @mouseleave="zoomShot = null"
            @click="openFull(active)" @keydown.enter.prevent="openFull(active)">
            <img :key="active.image" :src="active.image" :alt="active.name" width="640" height="360" loading="lazy" @error="onImageError">
            <figcaption class="mono">{{ idxLabel }}</figcaption>
            <span class="sc-zoom-hint mono" aria-hidden="true">放大 ⌗</span>
          </figure>
          <h2 class="sc-name font-display">{{ active.name }}</h2>
          <p class="sc-addr">📍 {{ active.address || '广州市从化区' }}</p>
          <p class="sc-desc">{{ active.description || '这一处基地的资料还在补充。' }}</p>

          <dl class="sc-meta mono">
            <div><dt>经度</dt><dd>{{ fmtCoord(active.longitude, 'E') }}</dd></div>
            <div><dt>纬度</dt><dd>{{ fmtCoord(active.latitude, 'N') }}</dd></div>
            <div><dt>水系</dt><dd>流溪河</dd></div>
          </dl>

          <div class="sc-tags">
            <span>丝苗米</span><span>晚造</span><span>生态种植</span>
          </div>

          <div class="sc-actions">
            <button class="sc-locate" type="button" @click="focusOnGlobe">
              <span aria-hidden="true">⌖</span> 在图上定位
            </button>
            <button class="sc-switch" type="button" aria-label="下一处基地" @click="nextBase">下一处 →</button>
          </div>
          <button class="sc-amap" type="button" @click="openAmap(active)">在高德地图打开 ↗</button>

          <div class="sc-more">
            <p class="mono">同区其他 / OTHER SITES</p>
            <ul>
              <li v-for="b in others" :key="baseKey(b)">
                <button type="button" @click="pickBase(b)">
                  <b class="mono">{{ String(indexOf(b) + 1).padStart(2, '0') }}</b>
                  <span>{{ b.name }}</span>
                  <em class="mono">→</em>
                </button>
              </li>
            </ul>
          </div>
          <p class="sc-foot mono">数据自平台基地档案 · 点图上光点可切换</p>
        </template>

        <template v-else>
          <span class="sc-index mono">SITE —</span>
          <h2 class="sc-name font-display">点一颗光点</h2>
          <p class="sc-desc">图上每颗光点都是一处种植基地，点它这里会换成那处的地址、水系与种植方式。</p>
          <div class="sc-tags"><span>丝苗米</span><span>北回归线</span><span>流溪河</span></div>
        </template>
      </div>
    </aside>

    <!-- 全部产区：从右侧弹开。挂到 body 上，才不会被困在 content 的层叠上下文里被导航压住 -->
    <Teleport to="body">
      <div v-if="drawerOpen" class="drawer-mask" @click="drawerOpen = false"></div>
    </Teleport>
    <Teleport to="body">
    <aside class="drawer" :class="{ open: drawerOpen }" :aria-hidden="!drawerOpen" aria-label="全部产区">
      <header class="drawer-head">
        <div>
          <span class="kicker mono">ALL SITES</span>
          <h2 class="font-display">全部产区</h2>
        </div>
        <button class="drawer-close" type="button" aria-label="关闭" @click="drawerOpen = false">✕</button>
      </header>
      <!-- 悬停即预览：图、名、地址、说明都在这儿，不用点开另一处 -->
      <div class="dpreview" :class="{ 'is-empty': !active }">
        <template v-if="active">
          <figure class="dp-shot" role="button" tabindex="0"
            @mouseenter="openZoom($event, active)" @mouseleave="zoomShot = null"
            @click="openFull(active)" @keydown.enter.prevent="openFull(active)">
            <img :key="active.image" :src="active.image || '/images/origin-field.jpg'"
              :alt="active.name" width="640" height="360" loading="lazy" @error="onImageError">
            <span class="dp-badge mono">SITE {{ String(bases.findIndex((b) => baseKey(b) === activeKey) + 1).padStart(2, '0') }}</span>
          </figure>
          <h3 class="font-display">{{ active.name }}</h3>
          <p class="dp-addr">📍 {{ active.address || '广州市从化区' }}</p>
          <p class="dp-desc">{{ active.description || '这一处基地的资料还在补充。' }}</p>
          <div class="dp-tags"><span>丝苗米</span><span>晚造</span><span>生态种植</span></div>
        </template>
        <p v-else class="dp-hint mono">把指针移到下面的产区上，这里会显示它的图和说明</p>
      </div>

      <ul class="drawer-list">
        <li v-for="(b, i) in bases" :key="b.id ?? b.name" :style="{ '--i': i }">
          <button type="button" class="dl-row" :class="{ on: activeKey === baseKey(b) }"
            @mouseenter="preview(b)" @focus="preview(b)" @click="selectFromDrawer(b)">
            <b class="mono">{{ String(i + 1).padStart(2, '0') }}</b>
            <span class="dl-text">
              <em>{{ b.name }}</em>
              <i>{{ b.address || '广州市从化区' }}</i>
            </span>
            <span class="dl-go" aria-hidden="true">→</span>
          </button>
        </li>
      </ul>
      <p class="drawer-foot mono">{{ bases.length }} SITES · 沿流溪河 · 北回归线穿境</p>
    </aside>
    <!-- 抽屉左沿的拉手：独立定位，不跟着抽屉滑动，点完它原地不动 -->
    <transition name="grip">
      <button v-if="drawerOpen" class="drawer-grip" type="button"
        aria-label="收起全部产区" title="收起全部产区" @click="drawerOpen = false">
        <span aria-hidden="true">›</span><em>收起</em>
      </button>
    </transition>
    </Teleport>

    <!-- 悬停大图：跟着鼠标所在那张图的垂直中线弹在它左侧，看清细节 -->
    <Teleport to="body">
      <transition name="zoom">
        <div v-if="zoomShot" class="zoom-pop" role="presentation"
          :style="{ width: zoomShot.w + 'px', top: zoomShot.top + 'px', right: zoomShot.right + 'px' }">
          <img :src="zoomShot.src" :alt="zoomShot.name">
          <div class="zp-cap">
            <b class="mono">放大预览</b>
            <span>{{ zoomShot.name }}</span>
          </div>
        </div>
      </transition>
    </Teleport>

    <!-- 点图放大：铺满一屏看原图，点任意处退出 -->
    <Teleport to="body">
      <transition name="lb">
        <div v-if="fullShot" class="lightbox" role="dialog" aria-modal="true" aria-label="图片大图" @click="fullShot = null">
          <figure class="lb-frame" @click.stop>
            <img :src="fullShot.src" :alt="fullShot.name">
            <figcaption>
              <b class="mono">SITE {{ String(bases.findIndex((b) => baseKey(b) === baseKey(fullShot.item)) + 1).padStart(2, '0') }}</b>
              <span>{{ fullShot.name }}</span>
            </figcaption>
          </figure>
          <button class="lb-close" type="button" aria-label="关闭大图" @click.stop="fullShot = null">✕</button>
          <p class="lb-hint mono">点任意处退出</p>
        </div>
      </transition>
    </Teleport>

    <!-- 窄屏底部两个入口 -->
    <div class="mobile-bar">
      <button type="button" @click="cardOpen = true">产区详情</button>
      <button type="button" @click="drawerOpen = true">全部产区 · {{ bases.length }}</button>
    </div>

    <!-- 窄屏卡片是浮层，点遮罩收起 -->
    <div v-if="isNarrow && cardOpen" class="sheet-mask" @click="cardOpen = false"></div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { baseList } from '../api'
import HoloGlobe from '../components/HoloGlobe.vue'
import ConghuaMap from '../components/ConghuaMap.vue'
import AmapView from '../components/AmapView.vue'

const bases = ref([])
const loadErr = ref(false)
const activeKey = ref('')
const mapRef = ref(null)
const amapRef = ref(null)

/* 上次看的是哪种图，下次进来还是那种 */
const mapMode = ref(localStorage.getItem('map-mode') === 'amap' ? 'amap' : 'holo')
const drawerOpen = ref(false)
/* 窄屏默认收起：卡片在手机上是一层浮起来的浮层 */
const isNarrow = ref(window.matchMedia('(max-width: 980px)').matches)
const cardOpen = ref(!isNarrow.value)

const baseKey = (b) => String(b.id ?? b.name)
const active = computed(() => bases.value.find((b) => baseKey(b) === activeKey.value) || null)
const others = computed(() => bases.value.filter((b) => baseKey(b) !== activeKey.value).slice(0, 6))
const indexOf = (b) => bases.value.findIndex((x) => baseKey(x) === baseKey(b))
const idxLabel = computed(() => {
  const i = bases.value.findIndex((b) => baseKey(b) === activeKey.value)
  return `SITE ${String(i + 1).padStart(2, '0')} / ${String(bases.value.length).padStart(2, '0')}`
})

const fmtCoord = (v, dir) => {
  const n = Number(v)
  if (!Number.isFinite(n)) return '—'
  const d = Math.floor(Math.abs(n))
  const m = Math.round((Math.abs(n) - d) * 60)
  return `${d}°${String(m).padStart(2, '0')}′${dir}`
}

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
    src: item.image || '/images/origin-field.jpg',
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
  img.src = '/images/origin-field.jpg'
}
const openFull = (item) => {
  if (!item) return
  zoomShot.value = null
  fullShot.value = { src: item.image || '/images/origin-field.jpg', name: item.name, item }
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

const selectFromDrawer = (b) => {
  pickBase(b)
  drawerOpen.value = false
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
  else if (drawerOpen.value) drawerOpen.value = false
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
  color: rgba(226, 238, 246, .9);
  background: radial-gradient(90% 60% at 44% 0%, #0b1a26 0%, #060c14 52%, #03060a 100%);
}
/* 深色只在本页盒内铺一层（fixed 会被本页的 overflow:hidden 裁掉，铺不到页脚那一段） */
.map-page::before {
  content: ""; position: absolute; inset: 0; z-index: -1; background: #03060a;
}
/* 这一页不再是「锁死一屏」的工具页：外壳恢复滚动，页脚照常显示在主体下面 */
:global(body:has(.map-page) .content) {
  display: flex; flex-direction: column;
  min-height: 0; padding-bottom: 0;
}
/* 整幅深色挂在外壳上：外壳占满文档全高全宽，主体两侧与页脚上方都不会露出纸色底 */
:global(body:has(.map-page) .consumer) { background: #03060a; }
/* 保险：这一页任何出血元素都不许撑出横向滚动条（浅色滚动条轨道会在页面底部留一条浅色带） */
:global(body:has(.map-page)) { background: #03060a; overflow-x: hidden; }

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
  color: rgba(140, 205, 235, .62);
}
.sh-text h1 {
  margin: 4px 0 2px;
  font-family: "Songti SC", "STSong", "SimSun", "Noto Serif SC", serif;
  font-weight: 600;
  font-size: clamp(20px, 1.9vw, 26px);
  letter-spacing: .04em;
  color: #f4f9fc;
  line-height: 1.2;
}
.sh-text p {
  margin: 0;
  color: rgba(190, 214, 230, .5);
  font-family: var(--serif); font-size: 11.5px; letter-spacing: .02em;
}
.sh-text p.sh-err { color: rgba(255, 150, 120, .85); }

.sh-tools { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }

.view-switch {
  display: flex; gap: 2px; padding: 2px;
  border: 1px solid rgba(120, 210, 235, .2);
  border-radius: 2px;
  background: rgba(6, 16, 24, .66);
}
.view-switch button {
  display: inline-flex; align-items: center; gap: 6px;
  height: 26px; padding: 0 11px;
  border: 0; border-radius: 1px;
  background: transparent;
  color: rgba(190, 222, 236, .6);
  font-family: var(--serif); font-size: 11.5px; letter-spacing: .08em;
  cursor: pointer;
  transition: color var(--dur-fast), background var(--dur-fast);
}
.view-switch .vs-dot { width: 4px; height: 4px; border-radius: 50%; background: currentColor; opacity: .45; }
.view-switch button:hover { color: rgba(230, 244, 250, .9); }
.view-switch button.on {
  color: #ffe9c6;
  background: linear-gradient(180deg, rgba(255, 186, 96, .18), rgba(255, 186, 96, .05));
  box-shadow: inset 0 0 0 1px rgba(255, 206, 140, .32);
}
.view-switch button.on .vs-dot { opacity: 1; box-shadow: 0 0 8px rgba(255, 206, 140, .9); }

.all-btn {
  display: inline-flex; align-items: center; gap: 6px;
  height: 30px; padding: 0 12px;
  border: 1px solid rgba(255, 198, 124, .34);
  border-radius: 2px;
  background: linear-gradient(180deg, rgba(255, 186, 96, .12), rgba(255, 186, 96, .03));
  color: #ffe6c0;
  font-family: var(--serif); font-size: 11.5px; letter-spacing: .1em;
  cursor: pointer;
  transition: border-color var(--dur-fast), background var(--dur-fast);
}
.all-btn b { font-family: var(--mono); font-weight: 400; font-size: 11px; color: rgba(255, 226, 186, .8); }
.all-btn:hover { border-color: rgba(255, 214, 152, .68); background: rgba(255, 186, 96, .18); }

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
    rgba(3, 8, 13, .97) 0%,
    rgba(3, 8, 13, .94) 38%,
    rgba(3, 8, 13, .72) 62%,
    rgba(3, 8, 13, .3) 82%,
    rgba(3, 8, 13, 0) 96%);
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
  color: rgba(150, 226, 240, .34);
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
  border-top: 1px solid rgba(255, 214, 152, .34);
  -webkit-mask-image: linear-gradient(90deg, transparent, #000 20%, #000 80%, transparent);
  mask-image: linear-gradient(90deg, transparent, #000 20%, #000 80%, transparent);
  pointer-events: none;
}
.arc-tag {
  position: absolute; left: 50%; top: 26px; box-sizing: border-box;
  display: flex; flex-direction: column; align-items: center; gap: 1px;
  /* 宽度由 arcPos 按签廊实际宽度给（76–110），这里只是脚本没量到时的兜底 */
  width: 110px; min-height: 54px; padding: 6px 7px 7px;
  border: 1px solid rgba(255, 214, 152, .22); border-top: 0; border-radius: 0 0 3px 3px;
  background: linear-gradient(180deg, rgba(6, 14, 22, .92), rgba(6, 12, 20, .7));
  color: rgba(226, 238, 246, .78); text-align: center; cursor: pointer; pointer-events: auto;
  transition: transform .2s var(--ease-out), color .18s ease, border-color .18s ease, background-color .18s ease;
}
.arc-tag b { color: rgba(255, 214, 152, .6); font-size: 8.5px; font-weight: 400; letter-spacing: .2em; }
/* 基地名最多两行：宁可换行也不把名字截成「从化生态丝苗…」 */
.arc-tag span {
  display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2;
  max-width: 100%; overflow: hidden;
  font-family: var(--serif); font-size: 11.5px; line-height: 1.35;
  text-overflow: ellipsis; word-break: break-word; white-space: normal;
}
/* 落在当前基地上的一束光 */
.arc-tag::before { content: ""; position: absolute; left: 50%; bottom: 100%; width: 54px; height: 46px; margin-left: -27px;
  background: radial-gradient(ellipse 50% 100% at 50% 100%, rgba(255, 214, 152, .3), transparent 72%); opacity: 0; transition: opacity .3s ease; pointer-events: none; }
.arc-tag:hover { color: #fff; border-color: rgba(255, 214, 152, .5); }
.arc-tag.on { color: #fff; border-color: rgba(255, 214, 152, .7); background: linear-gradient(180deg, rgba(38, 28, 14, .96), rgba(16, 14, 10, .82)); }
.arc-tag.on b { color: #ffd698; }
.arc-tag.on::before { opacity: 1; }
.arc-tag:focus-visible { outline: 2px solid #ffd698; outline-offset: 2px; }

/* ---------- 右列：详情卡 ---------- */
.side {
  position: relative;
  z-index: 4;
  flex: 0 0 auto;
  width: 300px;
  /* 不给最小高度：详情卡内容再长也只在卡片里滚，不把整页主体撑破、签廊被挤出屏幕 */
  min-height: 0;
  display: flex;
  align-items: stretch;
  transition: width .42s var(--ease-out);
}
.side.is-closed { width: 42px; }

.side-rail {
  flex: none;
  width: 42px;
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 9px;
  border: 1px solid rgba(255, 198, 124, .28);
  border-radius: 3px;
  background: linear-gradient(180deg, rgba(22, 36, 48, .9), rgba(8, 15, 22, .94));
  color: rgba(255, 226, 186, .78);
  cursor: pointer;
  transition: border-color var(--dur-fast), color var(--dur-fast), background var(--dur-fast);
}
.side-rail:hover { border-color: rgba(255, 214, 152, .62); color: #ffefd4; }
.side:not(.is-closed) .side-rail { border-right: 0; border-radius: 3px 0 0 3px; }
.rail-caret { font-size: 12px; line-height: 1; opacity: .8; }
.rail-text { writing-mode: vertical-rl; font-family: var(--serif); font-size: 11.5px; letter-spacing: .28em; text-indent: .28em; }

.side-card {
  position: relative;
  flex: 1 1 auto;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 16px 16px 14px;
  overflow-y: auto;
  overflow-x: hidden;
  border: 1px solid rgba(255, 198, 124, .3);
  border-left: 0;
  border-radius: 0 3px 3px 0;
  background: linear-gradient(168deg, rgba(20, 33, 44, .92), rgba(8, 14, 20, .95));
  box-shadow: inset 0 0 40px rgba(255, 176, 96, .06);
  transition: opacity .3s ease, transform .3s var(--ease-out);
  scrollbar-width: thin;
}
.side.is-closed .side-card {
  opacity: 0;
  transform: translateX(10px);
  pointer-events: none;
  border-width: 0;
  padding: 0;
  overflow: hidden;
}
.sc-glow {
  position: absolute; inset: 0;
  border-radius: inherit;
  pointer-events: none;
  box-shadow: inset 0 0 30px rgba(255, 178, 96, .12);
}

.sc-shot {
  position: relative;
  flex: 0 0 auto;
  aspect-ratio: 16 / 9;
  margin: 10px 0 0;
  overflow: hidden;
  border: 1px solid rgba(255, 198, 124, .2);
  border-radius: 2px;
  background: #071018;
}
.sc-shot img {
  display: block; width: 100%; height: 100%;
  aspect-ratio: 16 / 9; object-fit: cover;
  filter: grayscale(.28) sepia(.12) saturate(.9) brightness(.86);
  animation: shot-in var(--dur-scene, 260ms) var(--ease-out) both;
}
@keyframes shot-in { from { opacity: 0; transform: scale(1.04); } to { opacity: 1; transform: none; } }
.sc-shot figcaption {
  position: absolute; left: 8px; bottom: 6px;
  color: rgba(255, 236, 208, .8);
  font-size: 8px; letter-spacing: .16em;
  text-shadow: 0 1px 6px rgba(0, 0, 0, .9);
}

.sc-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.sc-index { color: rgba(255, 214, 152, .68); font-size: 8.5px; letter-spacing: .18em; }
.sc-live { display: inline-flex; align-items: center; gap: 5px; color: rgba(160, 236, 200, .86); font-size: 8.5px; letter-spacing: .14em; }
.sc-live i { width: 5px; height: 5px; border-radius: 50%; background: #6fe3b0; box-shadow: 0 0 7px #6fe3b0; animation: live-dot 2s ease-in-out infinite; }
@keyframes live-dot { 0%, 100% { opacity: .4; } 50% { opacity: 1; } }

.sc-name {
  margin: 10px 0 5px;
  font-weight: 400; font-size: 17px; line-height: 1.4; letter-spacing: .02em;
  color: #fff6e6;
}
.sc-addr { margin: 0 0 8px; color: rgba(255, 214, 152, .78); font-size: 11px; line-height: 1.6; }
.sc-desc {
  margin: 0;
  color: rgba(232, 240, 246, .62);
  font-family: var(--serif); font-size: 12px; line-height: 1.85;
  display: -webkit-box; -webkit-line-clamp: 5; line-clamp: 5; -webkit-box-orient: vertical;
  overflow: hidden;
}
.sc-meta { margin: 12px 0 0; padding: 8px 0 0; border-top: 1px solid rgba(255, 214, 152, .14); }
.sc-meta div { display: flex; justify-content: space-between; gap: 10px; padding: 3px 0; }
.sc-meta dt { color: rgba(190, 212, 226, .4); font-size: 8.5px; letter-spacing: .14em; }
.sc-meta dd { margin: 0; color: rgba(240, 248, 252, .76); font-size: 9.5px; letter-spacing: .05em; }

.sc-tags { display: flex; flex-wrap: wrap; gap: 5px; margin-top: 10px; }
.sc-tags span {
  padding: 2px 8px;
  border: 1px solid rgba(255, 198, 124, .22);
  border-radius: 999px;
  color: rgba(255, 226, 186, .68);
  font-size: 9px; letter-spacing: .06em;
}

.sc-actions { display: flex; gap: 6px; margin-top: 12px; }
.sc-locate {
  flex: 1;
  display: flex; align-items: center; justify-content: center; gap: 6px;
  min-height: 36px;
  border: 1px solid rgba(255, 198, 124, .4);
  border-radius: 2px;
  background: linear-gradient(180deg, rgba(255, 186, 96, .14), rgba(255, 186, 96, .03));
  color: rgba(255, 236, 208, .92);
  font-family: var(--serif); font-size: 11.5px; letter-spacing: .08em;
  cursor: pointer;
  transition: background var(--dur-base), border-color var(--dur-base);
}
.sc-locate:hover { background: rgba(255, 186, 96, .22); border-color: rgba(255, 214, 152, .68); }
.sc-switch {
  flex: none; min-height: 36px; padding: 0 11px;
  border: 1px solid rgba(150, 190, 215, .24);
  border-radius: 2px;
  background: transparent;
  color: rgba(206, 226, 238, .78);
  font-size: 11px; letter-spacing: .04em;
  cursor: pointer;
  transition: border-color var(--dur-fast), color var(--dur-fast);
}
.sc-switch:hover { border-color: rgba(180, 220, 245, .48); color: #eaf4fa; }
.sc-amap {
  margin-top: 6px;
  min-height: 26px;
  border: 0; background: transparent;
  color: rgba(150, 226, 240, .58);
  font-size: 10px; letter-spacing: .04em;
  cursor: pointer;
  transition: color var(--dur-fast);
}
.sc-amap:hover { color: #ffe9c8; }
.sc-more { margin-top: 14px; }
.sc-more > p {
  margin: 0 0 6px;
  color: rgba(255, 214, 152, .45);
  font-size: 8px; letter-spacing: .18em;
}
.sc-more ul { margin: 0; padding: 0; list-style: none; }
.sc-more li + li { border-top: 1px solid rgba(120, 200, 230, .08); }
.sc-more button {
  display: flex; align-items: baseline; gap: 8px;
  width: 100%; padding: 6px 2px;
  border: 0; background: transparent; text-align: left;
  color: rgba(226, 238, 246, .74);
  font-size: 11px; line-height: 1.5;
  cursor: pointer;
  transition: color var(--dur-fast), padding-left var(--dur-fast);
}
.sc-more button b { flex: none; width: 18px; color: rgba(255, 210, 150, .4); font-size: 8.5px; font-weight: 400; }
.sc-more button span { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sc-more button em { font-style: normal; color: rgba(255, 198, 124, .3); font-size: 10px; }
.sc-more button:hover { color: #ffe9c6; padding-left: 6px; }
.sc-more button:hover em { color: rgba(255, 214, 152, .8); }

.sc-foot {
  margin: auto 0 0;
  padding-top: 10px;
  border-top: 1px dashed rgba(120, 200, 230, .12);
  color: rgba(150, 196, 214, .32);
  font-size: 8.5px; letter-spacing: .1em; line-height: 1.7;
}

/* ---------- 悬停大图：卡片里的图看不清细节，指针一放就弹一张大的 ---------- */
.sc-zoom-hint {
  position: absolute; right: 8px; bottom: 6px;
  color: rgba(255, 236, 208, .5);
  font-size: 8px; letter-spacing: .12em;
  opacity: 0;
  transition: opacity var(--dur-fast);
}
.sc-shot:hover .sc-zoom-hint { opacity: 1; }

.zoom-pop {
  position: fixed;
  z-index: 320;
  padding: 5px;
  border: 1px solid rgba(255, 198, 124, .38);
  border-radius: 3px;
  background: linear-gradient(160deg, rgba(18, 30, 40, .97), rgba(6, 12, 18, .99));
  box-shadow: 0 30px 60px -28px #000, 0 0 40px rgba(255, 176, 96, .12);
  pointer-events: none;
  transform-origin: right center;
}
.zoom-pop img {
  display: block; width: 100%;
  aspect-ratio: 16 / 9; object-fit: cover;
  border-radius: 2px;
  filter: saturate(1.02) brightness(.98);
}
.zp-cap {
  display: flex; align-items: baseline; justify-content: space-between; gap: 12px;
  padding: 7px 3px 2px;
}
.zp-cap b { color: rgba(255, 214, 152, .55); font-size: 8px; letter-spacing: .18em; font-weight: 400; }
.zp-cap span { color: rgba(240, 248, 252, .84); font-size: 11px; letter-spacing: .02em; }

.zoom-enter-active, .zoom-leave-active {
  transition: opacity .16s ease, transform .22s var(--ease-out);
}
.zoom-enter-from, .zoom-leave-to { opacity: 0; transform: translateX(12px) scale(.96); }

/* 图片可点：指针变成放大镜 */
.sc-shot, .dp-shot { cursor: zoom-in; }
.sc-shot:focus-visible, .dp-shot:focus-visible { outline: 1px solid rgba(255, 214, 152, .7); outline-offset: 2px; }
/* 悬停大图不接鼠标（接了会在卡片与它之间来回闪），想看原图点卡片里的图 */

/* ---------- 点图放大：一屏看原图 ---------- */
.lightbox {
  position: fixed; inset: 0; z-index: 400;
  display: grid; place-items: center;
  padding: 5vh 4vw;
  background: rgba(2, 6, 10, .88);
  backdrop-filter: blur(7px);
  cursor: zoom-out;
}
.lb-frame {
  position: relative;
  margin: 0;
  max-width: min(1160px, 92vw);
  max-height: 86vh;
  padding: 6px;
  border: 1px solid rgba(255, 198, 124, .4);
  border-radius: 3px;
  background: linear-gradient(160deg, rgba(18, 30, 40, .98), rgba(6, 12, 18, 1));
  box-shadow: 0 44px 90px -42px #000, 0 0 64px rgba(255, 176, 96, .14);
  cursor: default;
}
.lb-frame img {
  display: block;
  max-width: 100%;
  max-height: calc(86vh - 62px);
  object-fit: contain;
  border-radius: 2px;
}
.lb-frame figcaption {
  display: flex; align-items: baseline; gap: 12px;
  padding: 10px 4px 4px;
}
.lb-frame figcaption b { color: rgba(255, 214, 152, .6); font-size: 8.5px; letter-spacing: .18em; font-weight: 400; }
.lb-frame figcaption span { color: rgba(244, 249, 252, .9); font-size: 13px; letter-spacing: .03em; }

.lb-close {
  position: absolute; right: 24px; top: 22px;
  width: 40px; height: 40px;
  display: grid; place-items: center;
  border: 1px solid rgba(255, 198, 124, .34);
  border-radius: 3px;
  background: rgba(10, 18, 26, .8);
  color: rgba(255, 236, 208, .8);
  font-size: 14px; line-height: 1;
  cursor: pointer;
  transition: border-color var(--dur-fast), color var(--dur-fast), background var(--dur-fast), transform var(--dur-fast);
}
.lb-close:hover { border-color: rgba(255, 214, 152, .78); color: #fff6e6; background: rgba(255, 186, 96, .16); transform: rotate(90deg); }
.lb-hint {
  position: absolute; left: 50%; bottom: 20px;
  transform: translateX(-50%);
  margin: 0;
  color: rgba(150, 196, 214, .38);
  font-size: 9px; letter-spacing: .2em;
}

.lb-enter-active, .lb-leave-active { transition: opacity .24s ease; }
.lb-enter-active .lb-frame, .lb-leave-active .lb-frame { transition: transform .34s var(--ease-out), opacity .24s ease; }
.lb-enter-from, .lb-leave-to { opacity: 0; }
.lb-enter-from .lb-frame, .lb-leave-to .lb-frame { transform: scale(.93); opacity: 0; }

/* ---------- 全部产区抽屉 ---------- */
.drawer-mask {
  position: fixed; inset: 0; z-index: 300;
  background: rgba(2, 6, 10, .54);
  backdrop-filter: blur(2px);
  animation: mask-in .24s ease both;
}
@keyframes mask-in { from { opacity: 0; } to { opacity: 1; } }

.drawer {
  position: fixed; top: 0; right: 0; bottom: 0; z-index: 301;
  width: min(360px, 88vw);
  display: flex; flex-direction: column;
  padding: 18px 18px 14px;
  background: linear-gradient(180deg, rgba(12, 24, 34, .98), rgba(6, 12, 18, .99));
  border-left: 1px solid rgba(255, 198, 124, .26);
  box-shadow: -30px 0 60px -30px #000;
  transform: translateX(104%);
  transition: transform .42s cubic-bezier(.22, 1, .3, 1);
}
.drawer.open { transform: none; }

/* 抽屉左沿的竖向拉手：与详情卡的侧边拉手同一套语言 */
.drawer-grip {
  position: fixed;
  right: calc(min(360px, 88vw) - 1px);
  top: 50%;
  z-index: 302;
  width: 20px; height: 96px;
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 7px;
  padding: 0;
  border: 1px solid rgba(255, 206, 140, .5);
  border-right: 0;
  border-radius: 4px 0 0 4px;
  background: linear-gradient(180deg, rgba(40, 62, 80, .99), rgba(13, 25, 35, 1));
  color: rgba(255, 232, 198, .94);
  font-size: 11px; line-height: 1;
  cursor: pointer;
  box-shadow:
    0 18px 34px -16px #000,
    0 0 22px rgba(255, 186, 96, .16),
    inset 0 1px 0 rgba(255, 226, 186, .22);
  transform: translateY(-50%) translateZ(0);
  backface-visibility: hidden;
  will-change: transform;
  transition: border-color var(--dur-fast), color var(--dur-fast), background var(--dur-fast), box-shadow var(--dur-fast);
}
/* 进：淡入 + 从竖直方向展开一点，像把带子抽出来；出：原地淡掉，绝不跟着抽屉滑 */
.grip-enter-active { transition: opacity .26s ease, transform .32s var(--ease-out); }
.grip-leave-active { transition: opacity .12s ease; }
.grip-enter-from { opacity: 0; transform: translateY(-50%) translateZ(0) scaleY(.86); }
.grip-leave-to { opacity: 0; }
.drawer-grip em { font-style: normal; writing-mode: vertical-rl; font-family: var(--serif); font-size: 10px; letter-spacing: .26em; text-indent: .26em; }
.drawer-grip:hover {
  border-color: rgba(255, 226, 172, .82);
  color: #fff8ea;
  background: linear-gradient(180deg, rgba(54, 82, 102, 1), rgba(18, 33, 45, 1));
  box-shadow: 0 18px 34px -16px #000, 0 0 26px rgba(255, 200, 120, .3), inset 0 1px 0 rgba(255, 236, 204, .3);
}
.drawer-grip:hover span { transform: translateX(-2px); }
.drawer-grip span { display: block; transition: transform var(--dur-base); }

.drawer-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; padding-bottom: 12px; border-bottom: 1px solid rgba(120, 200, 230, .14); }
.drawer-head .kicker { color: rgba(255, 214, 152, .6); font-size: 8.5px; letter-spacing: .22em; }
.drawer-head h2 { margin: 4px 0 0; font-weight: 400; font-size: 19px; letter-spacing: .04em; color: #f2f8fc; }
.drawer-close {
  width: 26px; height: 26px;
  border: 1px solid rgba(150, 190, 215, .24);
  border-radius: 2px;
  background: transparent; color: rgba(206, 226, 238, .7);
  font-size: 11px; cursor: pointer;
  transition: border-color var(--dur-fast), color var(--dur-fast);
}
.drawer-close:hover { border-color: rgba(255, 214, 152, .6); color: #ffe9c8; }

.dpreview {
  padding: 12px 0 14px;
  border-bottom: 1px solid rgba(120, 200, 230, .14);
}
.dp-shot {
  position: relative;
  flex: 0 0 auto;
  aspect-ratio: 16 / 9;
  margin: 0 0 10px;
  overflow: hidden;
  border: 1px solid rgba(255, 198, 124, .22);
  border-radius: 2px;
  background: #071018;
}
.dp-shot img {
  display: block; width: 100%; height: 100%;
  aspect-ratio: 16 / 9; object-fit: cover;
  filter: grayscale(.24) sepia(.1) saturate(.92) brightness(.9);
  animation: shot-in var(--dur-scene, 260ms) var(--ease-out) both;
}
.dp-badge {
  position: absolute; left: 8px; top: 7px;
  padding: 2px 6px;
  border: 1px solid rgba(255, 214, 152, .4);
  border-radius: 2px;
  background: rgba(6, 14, 20, .72);
  color: rgba(255, 236, 208, .85);
  font-size: 8px; letter-spacing: .14em;
}
.dpreview h3 {
  margin: 0 0 4px;
  font-weight: 400; font-size: 15px; line-height: 1.45; letter-spacing: .02em;
  color: #fff6e6;
}
.dp-addr { margin: 0 0 6px; color: rgba(255, 214, 152, .76); font-size: 10.5px; }
.dp-desc {
  margin: 0;
  color: rgba(232, 240, 246, .6);
  font-family: var(--serif); font-size: 11.5px; line-height: 1.8;
  display: -webkit-box; -webkit-line-clamp: 3; line-clamp: 3; -webkit-box-orient: vertical;
  overflow: hidden;
}
.dp-tags { display: flex; gap: 5px; margin-top: 8px; }
.dp-tags span {
  padding: 2px 7px;
  border: 1px solid rgba(255, 198, 124, .2);
  border-radius: 999px;
  color: rgba(255, 226, 186, .62);
  font-size: 8.5px; letter-spacing: .05em;
}
.dp-hint { margin: 6px 0 0; color: rgba(150, 196, 214, .4); font-size: 9.5px; letter-spacing: .1em; }

.drawer-list { flex: 1 1 auto; margin: 8px 0 0; padding: 0; list-style: none; overflow-y: auto; scrollbar-width: thin; }
.drawer-list li + li { border-top: 1px solid rgba(120, 200, 230, .1); }
.dl-row {
  display: flex; align-items: center; gap: 10px;
  width: 100%; min-height: 50px; padding: 8px 6px;
  border: 0; background: transparent; text-align: left;
  cursor: pointer;
  transition: background var(--dur-fast), padding-left var(--dur-fast);
}
.dl-row > b { flex: none; width: 22px; color: rgba(255, 210, 150, .5); font-size: 9.5px; letter-spacing: .1em; font-weight: 400; }
.dl-text { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; }
.dl-text em { font-style: normal; color: rgba(232, 240, 246, .88); font-size: 12.5px; line-height: 1.5; }
.dl-text i { font-style: normal; color: rgba(160, 196, 214, .5); font-size: 10px; }
.dl-go { color: rgba(255, 198, 124, .35); font-size: 12px; transition: transform var(--dur-fast), color var(--dur-fast); }
.dl-row:hover { background: rgba(255, 186, 96, .07); padding-left: 10px; }
.dl-row:hover .dl-go { color: rgba(255, 214, 152, .85); transform: translateX(2px); }
.dl-row.on { background: rgba(255, 186, 96, .1); }
.dl-row.on > b { color: #ffe9c6; }
.dl-row.on .dl-text em { color: #fff6e6; }
/* 抽屉一拉开，条目自上而下逐条落位 */
.drawer.open .dl-row { animation: dl-in .46s var(--ease-out) both; animation-delay: calc(var(--i, 0) * 42ms + 90ms); }
@keyframes dl-in {
  from { opacity: 0; transform: translateX(14px); }
  to { opacity: 1; transform: none; }
}
.drawer.open .dpreview { animation: dp-in .42s var(--ease-out) both; }
@keyframes dp-in { from { opacity: 0; transform: translateY(-6px); } to { opacity: 1; transform: none; } }

.drawer-foot { margin: 10px 0 0; color: rgba(150, 196, 214, .34); font-size: 8.5px; letter-spacing: .16em; text-align: center; }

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

  /* 卡片变成底部浮层，收起时不占位 */
  .side {
    position: fixed;
    left: 8px; right: 8px; bottom: 56px;
    width: auto;
    max-height: 62vh;
    z-index: 303;
    transform: none;
  }
  .side.is-closed { display: none; }
  .side-rail { display: none; }
  .side-card { border: 1px solid rgba(255, 198, 124, .3); border-radius: 4px; }

  .sheet-mask {
    display: block;
    position: fixed; inset: 0; z-index: 302;
    background: rgba(2, 6, 10, .5);
  }

  .mobile-bar {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
    margin-top: auto;
  }
  .mobile-bar button {
    min-height: 40px;
    border: 1px solid rgba(255, 198, 124, .3);
    border-radius: 2px;
    background: rgba(255, 186, 96, .1);
    color: #ffe6c0;
    font-family: var(--serif); font-size: 12.5px; letter-spacing: .1em;
    cursor: pointer;
  }
  .mobile-bar button:last-child { border-color: rgba(120, 210, 235, .24); background: rgba(8, 18, 26, .7); color: rgba(210, 234, 244, .85); }

  .map-hint { display: none; }
  .drawer { width: min(340px, 92vw); }
}

@media (prefers-reduced-motion: reduce) {
  .arc-tag, .arc-tag::before { transition: none; }
  .side, .side-card, .drawer { transition: none; }
  .map-area :deep(.holo), .view-fade-enter-active, .view-fade-leave-active { transition: opacity .2s linear; }
  .map-area :deep(.holo.is-off), .view-fade-enter-from, .view-fade-leave-to { transform: none; filter: none; }
  .sc-live i { animation: none; }
}
</style>
