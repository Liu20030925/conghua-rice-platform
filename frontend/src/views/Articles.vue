<template>
  <div class="page-container articles-page paper-page">
    <ChapterRail no="01" title="识田" />

    <!-- 书眉：一行说完，计数与搜索收在右端 -->
    <PageBar kicker="CONG HUA RICE · 稻米百科" title="稻米百科" mark="米" v-reveal>
      <template #desc>品种、种植、烹饪、选购——每一篇，都值得认真读完</template>
      <template #tools>
        <span v-if="total" class="pb-count mono">共 {{ total }} 篇</span>
        <el-input v-model="keyword" placeholder="搜索文章标题…" clearable class="pb-search"
          @keyup.enter="search" @clear="search">
          <!-- eslint-disable-next-line vue/no-v-html -- 静态图标常量，无用户输入 -->
          <template #prefix><span class="s-icon" v-html="icons.search"></span></template>
        </el-input>
        <button type="button" class="st-btn gold" @click="moreOpen = true">栏目总览 ▸</button>
      </template>
    </PageBar>

    <!-- 栏目卷：一行可拖动的栏目索引，选中即筛；配图缩进圆点里，不再用大图卡占掉半屏 -->
    <div v-if="categories.length" class="cat-strip" v-gather="{ dir: 'up', fx: 'fly', delay: 40 }">
      <span class="cs-label mono">栏目 / {{ currentCatName }}</span>
      <div ref="trackEl" class="cs-track" tabindex="0" aria-label="栏目横向列表"
        @keydown.left.prevent="railStep(-1)" @keydown.right.prevent="railStep(1)"
        @pointerdown="onDragStart" @pointermove="onDragMove" @pointerup="onDragEnd" @pointercancel="onDragEnd"
        @click.capture="onTrackClick" @scroll="onRailScroll">
        <button type="button" class="cs-chip all" :class="{ on: !categoryId }" @click="pickCat(null)">
          <i class="cs-dot" aria-hidden="true"></i>
          <b class="font-display">全部</b>
        </button>
        <button v-for="(c, i) in categories" :key="c.id" type="button" class="cs-chip"
          :class="{ on: categoryId === c.id }" :style="{ '--thumb': `url(${catImage(i)})` }"
          @click="pickCat(c.id)">
          <i class="cs-dot" aria-hidden="true"></i>
          <b class="font-display">{{ c.name }}</b>
          <em class="mono">{{ String(i + 1).padStart(2, '0') }}</em>
        </button>
      </div>
      <div class="rail-arrows">
        <button type="button" aria-label="向前翻一栏" @click="railStep(-1)">←</button>
        <button type="button" aria-label="向后翻一栏" @click="railStep(1)">→</button>
      </div>
      <div class="rail-progress" aria-hidden="true"><span ref="railBarEl"></span></div>
    </div>

    <!-- 头条特写：首篇全宽 -->
    <template v-if="list.length">
      <router-link :to="`/article/${list[0].id}`" class="featured fx-card shape-scroll"
        v-gather="{ dir: 'up', fx: 'zoom', delay: 80 }">
        <div class="f-cover">
          <img :src="list[0].coverImage || '/images/banner-dawn.jpg'" :alt="list[0].title" loading="lazy" />
          <span class="f-badge">本期头条</span>
        </div>
        <div class="f-body">
          <span class="f-cat">{{ list[0].categoryName }}</span>
          <h2 class="font-display">{{ list[0].title }}</h2>
          <p class="f-digest">{{ list[0].summary || '从田间到餐桌，一篇讲透。' }}</p>
          <div class="f-meta">
            <span>{{ fmt(list[0].createTime) }}</span>
            <span class="views">{{ list[0].viewCount ?? 0 }} 次阅读</span>
            <span class="f-go">阅读全文 →</span>
          </div>
        </div>
      </router-link>

      <div class="grid">
        <router-link v-for="(a, i) in list.slice(1)" :key="a.id" :to="`/article/${a.id}`" class="card fx-card"
          v-gather="{ dir: i % 2 ? 'right' : 'left', fx: 'fly', delay: 60 + i * 60 }">
          <div class="cover">
            <img :src="a.coverImage || '/images/banner-dawn.jpg'" :alt="a.title" loading="lazy" />
            <span v-if="a.categoryName" class="cat-tag">{{ a.categoryName }}</span>
          </div>
          <div class="body">
            <h3 class="font-display">{{ a.title }}</h3>
            <p class="digest">{{ a.summary || '从田间到餐桌，一篇讲透。' }}</p>
            <div class="meta">
              <span>{{ fmt(a.createTime) }}</span>
              <span class="views">{{ a.viewCount ?? 0 }} 次阅读</span>
            </div>
          </div>
          <span class="go" aria-hidden="true">→</span>
        </router-link>
      </div>
    </template>
    <el-empty v-else-if="!loading" description="没有找到相关文章" />

    <div class="pager">
      <el-pagination background layout="prev, pager, next" :total="total"
        :page-size="pageSize" v-model:current-page="pageNum" @current-change="load" />
    </div>

    <!-- 覆盖式侧栏：栏目分布（ECharts 环图）+ 按栏目筛选，不挤压正文 -->
    <StageDrawer v-model="moreOpen" title="栏目总览" kicker="ARCHIVE INDEX · 栏目索引" theme="paper-drawer" handle="栏目总览">
      <section class="sd-sec">
        <p class="sd-sec-t">栏目分布 <b>{{ catRows.length ? `按 ${catTotal} 篇在册统计` : '统计加载中…' }}</b></p>
        <EChart v-if="catRows.length" :option="catOption" height="236px" />
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">按栏目浏览 <b>点击即筛选</b></p>
        <button type="button" class="sd-row" :class="{ on: !categoryId }" @click="pickFromDrawer(null)">
          <b>ALL</b><span>全部栏目</span><em>{{ catTotal || total }} 篇</em>
        </button>
        <button v-for="(c, i) in catRows" :key="c.id" type="button" class="sd-row"
          :class="{ on: categoryId === c.id }" @click="pickFromDrawer(c.id)">
          <b>{{ String(i + 1).padStart(2, '0') }}</b><span>{{ c.name }}</span><em>{{ c.count }} 篇</em>
        </button>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">怎么读这座档案</p>
        <p class="sd-note">五个栏目各管一件事：品种特征讲“是什么米”，产区环境讲“长在哪”，选购方法讲“怎么挑”，烹饪方法讲“怎么煮”，品牌介绍讲“谁来种、怎么卖”。读完一篇，可以从文末的相关链接顺着往下走。</p>
      </section>
    </StageDrawer>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { useRoute } from 'vue-router'
import { articlePage, categoryList } from '../api'
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'
import StageDrawer from '../components/StageDrawer.vue'
import EChart from '../components/EChart.vue'

/* 侧栏：栏目分布（一次性拉全量在册文章按栏目计数，数据来自真实接口） */
const moreOpen = ref(false)
const catRows = ref([])
const catTotal = computed(() => catRows.value.reduce((s, c) => s + c.count, 0))
const catOption = computed(() => ({
  backgroundColor: 'transparent',
  tooltip: { trigger: 'item', backgroundColor: 'rgba(20,16,10,.96)', borderColor: 'rgba(241,215,168,.35)', textStyle: { color: '#f1d7a8', fontSize: 12 } },
  series: [{
    type: 'pie', radius: ['52%', '78%'], center: ['50%', '50%'],
    avoidLabelOverlap: true, padAngle: 1.5,
    itemStyle: { borderColor: '#0b0906', borderWidth: 2 },
    label: { color: 'rgba(238,246,251,.7)', fontSize: 11, formatter: '{b}\n{c} 篇' },
    labelLine: { lineStyle: { color: 'rgba(241,215,168,.35)' }, length: 10, length2: 8 },
    emphasis: { scale: true, scaleSize: 6, label: { color: '#fff' } },
    data: catRows.value.map((c) => ({ name: c.name, value: c.count }))
  }]
}))
const pickFromDrawer = (id) => { pickCat(id); moreOpen.value = false }
const loadCatStats = async () => {
  try {
    const res = await articlePage({ pageNum: 1, pageSize: 100 })
    const map = new Map()
    for (const a of res.records || []) {
      const name = a.categoryName || '未分类'
      const id = a.categoryId ?? name
      const hit = map.get(id)
      if (hit) hit.count++
      else map.set(id, { id: a.categoryId ?? null, name, count: 1 })
    }
    /* 以栏目表的顺序排列，不在栏目表里的归到末尾 */
    const order = new Map(categories.value.map((c, i) => [c.id, i]))
    catRows.value = [...map.values()].sort((a, b) => (order.get(a.id) ?? 99) - (order.get(b.id) ?? 99))
  } catch { /* 统计取不到不影响浏览 */ }
}

const route = useRoute()

const svg = () =>
  `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg>`
const icons = { search: svg() }

const categories = ref([])
const categoryId = ref(null)
const keyword = ref('')
const list = ref([])
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const loading = ref(true)
const revealed = ref(false)

const trackEl = ref(null)
const railBarEl = ref(null)
const currentCatName = computed(() => {
  if (!categoryId.value) return '全部'
  return categories.value.find(c => c.id === categoryId.value)?.name || '全部'
})

/* 栏目配图：已知栏目用固定图，未知栏目按序取备用图，不臆造内容 */
const CAT_IMAGES = {
  '品种特征': '/images/variety-simiao.jpg',
  '产区环境': '/images/river-valley.jpg',
  '选购方法': '/images/rice-package-label.jpg',
  '烹饪方法': '/images/claypot-moody.jpg',
  '品牌介绍': '/images/brand-packages.jpg'
}
const FALLBACK_IMAGES = [
  '/images/banner-dawn.jpg', '/images/ducks-field.jpg', '/images/paddy-sunset.jpg',
  '/images/steam-bowl.jpg', '/images/quiz-basket.jpg', '/images/origin-field.jpg'
]
const catImage = (index) => {
  const name = categories.value[index]?.name
  return CAT_IMAGES[name] || FALLBACK_IMAGES[index % FALLBACK_IMAGES.length]
}

/* 横向长卷：拖拽 / 按钮翻页 / 键盘左右，滚动进度条 */
let dragging = false
let dragged = false
let startX = 0
let startLeft = 0
let railTick = false

const onDragStart = (event) => {
  if (event.pointerType !== 'mouse' || !trackEl.value) return
  dragging = true
  dragged = false
  startX = event.clientX
  startLeft = trackEl.value.scrollLeft
  trackEl.value.classList.add('dragging')
  trackEl.value.setPointerCapture?.(event.pointerId)
}
const onDragMove = (event) => {
  if (!dragging || !trackEl.value) return
  const dx = event.clientX - startX
  if (Math.abs(dx) > 4) dragged = true
  trackEl.value.scrollLeft = startLeft - dx
}
const onDragEnd = (event) => {
  if (!dragging) return
  dragging = false
  trackEl.value?.classList.remove('dragging')
  if (event.pointerId != null) trackEl.value?.releasePointerCapture?.(event.pointerId)
  /* 拖完的那一下 click 要拦掉，但旗标不能留到下一次点击 */
  setTimeout(() => { dragged = false }, 0)
}
const onTrackClick = (event) => {
  if (!dragged) return
  dragged = false
  event.preventDefault()
  event.stopPropagation()
}
const railStep = (dir) => {
  const el = trackEl.value
  if (!el) return
  const card = el.querySelector('.rail-card')
  const step = (card?.offsetWidth || 232) + 14
  el.scrollBy({ left: dir * step, behavior: 'smooth' })
}
const updateRailBar = () => {
  railTick = false
  const el = trackEl.value
  if (!el || !railBarEl.value) return
  const max = el.scrollWidth - el.clientWidth
  railBarEl.value.style.transform = `scaleX(${max > 0 ? el.scrollLeft / max : 0})`
}
const onRailScroll = () => {
  if (railTick) return
  railTick = true
  requestAnimationFrame(updateRailBar)
}

const load = async () => {
  loading.value = true
  try {
    const res = await articlePage({
      pageNum: pageNum.value,
      pageSize,
      categoryId: categoryId.value ?? undefined,
      keyword: keyword.value || undefined
    })
    list.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
    requestAnimationFrame(() => { revealed.value = true })
  }
}

const pickCat = (id) => { categoryId.value = id; pageNum.value = 1; load() }
const search = () => { pageNum.value = 1; load() }
const fmt = (t) => (t || '').replace('T', ' ').slice(0, 10)

let io
const onRailResize = () => updateRailBar()
onMounted(async () => {
  /* 支持从知识星图等页面带分类参数直达 */
  const qc = Number(route.query.categoryId)
  if (qc) categoryId.value = qc
  try { categories.value = await categoryList() } catch { /* ignore */ }
  load()
  loadCatStats()
  io = new IntersectionObserver((es) => es.forEach(e => { if (e.isIntersecting) revealed.value = true }),
    { threshold: .05 })
  io.observe(document.querySelector('.grid') || document.body)
  nextTick(() => updateRailBar())
  window.addEventListener('resize', onRailResize, { passive: true })
})
onBeforeUnmount(() => {
  io?.disconnect()
  window.removeEventListener('resize', onRailResize)
})
</script>

<style scoped>
/* ============ 刊头：浓墨横幅 + 山脊 + 书法标题 + 朱砂印 ============ */
.art-hero {
  position: relative;
  display: flex; align-items: flex-end; justify-content: space-between; gap: 24px;
  background:
    radial-gradient(38rem 18rem at 84% 130%, rgba(250, 246, 234, .14), transparent 66%),
    linear-gradient(158deg, #24221a, #17160f 74%);
  border: 1px solid rgba(250, 246, 234, .2);
  border-radius: 2px;
  box-shadow: 0 24px 46px -32px rgba(23, 22, 16, .9);
  padding: 20px 24px 16px; color: var(--paper-warm);
  margin-bottom: 12px;
  overflow: hidden;
  animation: head-rise .26s var(--ease-out) both;
}
/* 底部山脊剪影 */
.art-hero::before {
  content: ""; position: absolute; left: 0; right: 0; bottom: -1px; height: 30px;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='900' height='62' viewBox='0 0 900 62' preserveAspectRatio='none'%3E%3Cpath d='M0 62 L0 40 C 60 26, 120 44, 196 30 C 268 18, 330 40, 400 30 C 470 20, 540 42, 610 28 C 690 16, 760 40, 830 30 C 860 26, 884 34, 900 30 L900 62 Z' fill='rgba(250,246,234,0.045)'/%3E%3C/svg%3E");
  background-size: 100% 100%;
  pointer-events: none;
}
/* 右上淡墨大字 */
.art-hero::after {
  content: "米"; position: absolute; right: 88px; top: -22px;
  font-family: var(--callig); font-size: 88px; line-height: 1;
  color: rgba(250, 246, 234, .045); pointer-events: none;
}
@keyframes head-rise { from { opacity: 0; transform: translateY(18px); } to { opacity: 1; transform: translateY(0); } }
.ah-text { position: relative; z-index: 1; }
.ah-text .kicker { color: var(--cinnabar-soft); font-family: var(--mono); font-size: 10.5px; font-weight: 600; letter-spacing: .32em; }
.ah-text h1 {
  font-family: var(--callig); font-weight: 400;
  font-size: clamp(26px, 3vw, 38px); line-height: 1.1;
  margin: 7px 0 5px; color: var(--paper-warm); letter-spacing: .08em;
}
.ah-sub { color: rgba(250, 246, 234, .68); font-size: 12px; margin: 0; }
.ah-seal {
  position: relative; z-index: 1;
  flex: none; width: 48px; height: 48px;
  display: flex; align-items: center; justify-content: center;
  background: var(--paper-warm); color: var(--cinnabar-deep);
  border: 2px solid var(--cinnabar);
  border-radius: 2px;
  font-family: var(--serif); font-weight: 900;
  font-size: 17px; letter-spacing: 4px;
  writing-mode: vertical-rl;
  transform: rotate(4deg);
  box-shadow: inset 0 0 0 2px var(--paper-warm), inset 0 0 0 4px rgba(166, 51, 31, .55);
}

/* ============ 工具条：方角分类铅块 + 等宽计数 ============ */
.toolbar {
  display: flex; align-items: center; justify-content: space-between; gap: 16px;
  flex-wrap: wrap; margin-bottom: 18px;
}
.cat-chips { display: flex; gap: 8px; flex-wrap: wrap; align-items: center; }
.chip {
  border: 1px solid var(--line); background: var(--paper); cursor: pointer;
  padding: 6px 14px; border-radius: var(--radius-sm); font-size: 13px; color: var(--ink);
  font-family: var(--sans); box-shadow: none;
  transition: background var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast);
}
.chip:hover { background: var(--green-soft); border-color: var(--green); }
.chip.on { background: var(--green); color: var(--paper); border-color: var(--green-deep); }
.chip.on:hover { background: var(--green-deep); }
.count-chip {
  font-family: var(--mono); font-size: 11px; letter-spacing: .08em; color: var(--muted);
  background: transparent; border: 1.5px dashed var(--line-strong);
  border-radius: var(--radius-sm); padding: 5px 10px; align-self: center;
}
.cat-current { font-size: 10px; letter-spacing: .16em; color: var(--muted); }

/* ============ 栏目长卷：横向滚动 + 拖拽翻卷 ============ */
.cat-rail { margin-bottom: 14px; }

/* ── 栏目索引条：一行 chip，可拖、可点、可键盘翻 ── */
.cat-strip {
  position: relative;
  display: flex; align-items: center; gap: 12px;
  padding-bottom: 10px; margin-bottom: 18px;
  border-bottom: 1px solid var(--line);
}
.cs-label { flex: none; color: var(--muted); font-size: 9.5px; letter-spacing: .18em; white-space: nowrap; }
.cs-track {
  flex: 1 1 auto; min-width: 0;
  display: flex; align-items: center; gap: 7px;
  overflow-x: auto; overflow-y: hidden;
  padding: 2px 1px;
  scrollbar-width: none; cursor: grab; scroll-behavior: smooth;
}
.cs-track::-webkit-scrollbar { display: none; }
.cs-track.dragging { cursor: grabbing; user-select: none; }
.cs-track:focus-visible { outline: 1.5px dashed var(--line-strong); outline-offset: 3px; }
.cs-chip {
  flex: none;
  display: inline-flex; align-items: center; gap: 7px;
  height: 34px; padding: 0 12px 0 5px;
  border: 1px solid var(--line); border-radius: 999px;
  background: var(--paper); color: var(--ink);
  cursor: pointer;
  transition: border-color var(--dur-fast), background var(--dur-fast), color var(--dur-fast);
}
.cs-chip b { font-weight: 400; font-size: 13px; line-height: 1; letter-spacing: .02em; white-space: nowrap; }
.cs-chip em { font-style: normal; font-size: 8.5px; letter-spacing: .1em; color: var(--muted); }
.cs-dot {
  flex: none; width: 22px; height: 22px; border-radius: 50%;
  background: var(--thumb) center / cover no-repeat, var(--paper-deep);
  filter: grayscale(.35) saturate(.85);
  transition: filter var(--dur-fast);
}
.cs-chip.all .cs-dot {
  background: var(--cinnabar);
  border-radius: 4px; transform: rotate(45deg) scale(.56);
}
.cs-chip:hover { border-color: var(--green); background: var(--green-soft); }
.cs-chip:hover .cs-dot { filter: none; }
.cs-chip.on { border-color: var(--cinnabar); box-shadow: inset 0 0 0 1px var(--cinnabar); }
.cs-chip.on .cs-dot { filter: none; }
.cs-strip .rail-arrows { flex: none; }
.cat-strip .rail-progress { position: absolute; left: 0; right: 0; bottom: -1px; height: 1px; background: transparent; }
.pb-count { color: var(--muted); font-size: 10px; letter-spacing: .12em; }
.pb-search { width: clamp(180px, 22vw, 260px); }
@media (max-width: 900px) { .pb-search { width: 100%; flex: 1 1 100%; } }
/* 深墨书眉里的搜索框：墨面描边，不浮白块 */
.pb-search :deep(.el-input__wrapper) {
  background: rgba(250, 246, 234, .1);
  box-shadow: inset 0 0 0 1px rgba(250, 246, 234, .36);
  border-radius: 2px;
}
.pb-search :deep(.el-input__wrapper:hover) { box-shadow: inset 0 0 0 1px rgba(250, 246, 234, .45); }
.pb-search :deep(.el-input__wrapper.is-focus) { box-shadow: inset 0 0 0 1px rgba(250, 246, 234, .62); }
.pb-search :deep(.el-input__inner) { color: #f2ecdd; }
.pb-search :deep(.el-input__inner::placeholder) { color: rgba(250, 246, 234, .45); }
.pb-search :deep(.s-icon) { color: rgba(250, 246, 234, .6); display: inline-flex; }
.pb-search :deep(.el-input__clear) { color: rgba(250, 246, 234, .55); }
.rail-top { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-bottom: 10px; }
.rail-label { color: var(--muted); font-size: 9.5px; letter-spacing: .18em; }
.rail-arrows { display: flex; gap: 6px; }
.rail-arrows button {
  width: 32px; height: 28px; border: 1px solid var(--line); background: var(--paper);
  color: var(--ink); cursor: pointer; border-radius: var(--radius-sm); font-size: 13px;
  transition: background var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast);
}
.rail-arrows button:hover { background: var(--green); border-color: var(--green-deep); color: var(--paper); }
.rail-track {
  display: flex; gap: 14px;
  overflow-x: auto; overflow-y: hidden;
  scroll-snap-type: x proximity;
  overscroll-behavior-x: contain;
  padding: 2px 2px 12px;
  scrollbar-width: none;
  cursor: grab;
}
.rail-track::-webkit-scrollbar { display: none; }
.rail-track.dragging { cursor: grabbing; user-select: none; }
.rail-track:focus-visible { outline: 1.5px dashed var(--line-strong); outline-offset: 2px; }
.rail-card {
  flex: 0 0 184px; scroll-snap-align: start;
  display: flex; flex-direction: column; gap: 8px;
  padding: 0; border: 1px solid var(--line); background: var(--paper);
  border-radius: var(--radius-sm); text-align: left; cursor: pointer;
  transition: border-color var(--dur-fast), transform var(--dur-base) var(--ease-out), box-shadow var(--dur-base);
}
.rail-card:hover { border-color: var(--green); transform: translateY(-3px); box-shadow: var(--shadow-soft); }
.rail-card.on { border-color: var(--cinnabar); box-shadow: inset 0 0 0 1px var(--cinnabar); }
.rail-plate {
  position: relative; display: block; aspect-ratio: 184 / 82;
  overflow: hidden; background: var(--paper-deep); border-bottom: 1px solid var(--line);
}
.rail-plate img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .18s var(--ease-out); -webkit-user-drag: none; user-select: none; }
.rail-card:hover .rail-plate img { transform: scale(1.06); }
.rail-plate i {
  position: absolute; left: 8px; top: 8px; padding: 2px 6px;
  background: rgba(23, 22, 16, .78); color: rgba(250, 246, 234, .9);
  font-size: 8.5px; font-style: normal; letter-spacing: .14em;
}
.rail-plate.plate-all { display: grid; place-items: center; background: linear-gradient(150deg, #26241b, #15140e 72%); }
.plate-all b { color: var(--paper-warm); font-size: 24px; letter-spacing: .18em; font-weight: 400; }
.rail-name { padding: 0 11px; color: var(--ink); font-size: 12.5px; letter-spacing: .04em; }
.rail-card.on .rail-name { color: var(--cinnabar-deep); }
.rail-sub { padding: 0 11px 10px; color: var(--muted); font-size: 8px; letter-spacing: .16em; }
.rail-progress { position: relative; height: 1px; margin-top: 8px; background: var(--line); }
.rail-progress span {
  position: absolute; inset: 0; transform-origin: 0 50%; transform: scaleX(0);
  background: var(--cinnabar); will-change: transform;
}

.search { width: 240px; }.search :deep(.el-input__wrapper) {
  border-radius: var(--radius-sm);
  background: var(--paper);
  box-shadow: 0 0 0 1.5px var(--ink) inset;
}
.s-icon { display: inline-flex; color: var(--muted); }

/* ============ 头条特写：画卷形大卡 ============ */
.featured {
  display: grid; grid-template-columns: 1.15fr 1fr; gap: 0;
  background: var(--paper);
  border: 1px solid var(--line); border-radius: var(--radius-md);
  margin-bottom: 20px; text-decoration: none;
  box-shadow: var(--shadow-soft);
}
.featured:hover { transform: translateY(-3px); box-shadow: var(--shadow-hover); border-color: rgba(43, 41, 36, .3); }
.f-cover { position: relative; overflow: hidden; height: 288px; border-right: 1px solid var(--line); }
.f-cover img { width: 100%; height: 100%; object-fit: cover; display: block; filter: saturate(.85); transition: transform .18s var(--ease-out); }
.featured:hover .f-cover img { transform: scale(1.06) translateX(-7px); }
.f-badge {
  position: absolute; left: 0; top: 16px;
  background: var(--cinnabar); color: var(--paper);
  border: none; border-left: none;
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
  font-family: var(--sans); font-size: 11px; font-weight: 600;
  padding: 5px 12px; letter-spacing: .2em;
}
.f-body { padding: 22px 26px; color: var(--ink); display: flex; flex-direction: column; }
.f-cat { font-family: var(--mono); font-size: 10.5px; font-weight: 600; color: var(--gold-ink); letter-spacing: .22em; margin-bottom: 8px; }
.f-body h2 { font-size: clamp(19px, 2.2vw, 25px); margin: 0 0 10px; color: var(--ink); line-height: 1.4; letter-spacing: .01em; }
.f-digest { color: var(--muted); font-family: var(--serif); font-size: 14px; line-height: 1.9; margin: 0; flex: 1; }
.f-meta {
  display: flex; gap: 16px; margin-top: 20px; padding-top: 12px;
  border-top: 1px solid var(--line-strong);
  font-family: var(--mono); font-size: 11.5px; letter-spacing: .06em; color: var(--muted);
}
.f-meta .views { color: var(--gold-ink); }
.f-go { margin-left: auto; color: var(--green-deep); font-weight: 600; transition: transform .25s; }
.featured:hover .f-go { transform: translateX(5px); }

/* ============ 双列卡片：淡墨线卡片阵列（5fr/4fr 交错错位） ============ */
.grid { display: grid; grid-template-columns: 5fr 4fr; gap: 20px; align-items: start; }
/* 第二列阶梯错位（≤800px 塌单列后由媒体查询清零） */
.card:nth-child(even) { margin-top: 48px; }
.card {
  position: relative; display: flex; gap: 16px;
  min-height: 150px; box-sizing: border-box;
  background: var(--paper); border: 1px solid var(--line); border-radius: var(--radius-md);
  text-decoration: none; box-shadow: var(--shadow-soft);
  transition: transform .28s var(--ease-out), box-shadow .28s var(--ease-out), border-color .28s var(--ease-out);
}
.card:hover { transform: translateY(-3px); box-shadow: var(--shadow-hover); border-color: rgba(43, 41, 36, .3); }
.rv { opacity: 0; transform: translateY(14px); }
.rv.rv-in { opacity: 1; transform: none; }
.cover { position: relative; width: 172px; align-self: stretch; flex-shrink: 0; overflow: hidden; border-right: 1px solid var(--line); }
.cover img { width: 100%; height: 100%; object-fit: cover; display: block; filter: saturate(.85); transition: transform .5s; }
.card:hover .cover img { transform: scale(1.08) translateX(-5px); }
.cat-tag {
  position: absolute; left: 0; top: 8px;
  background: var(--green); color: var(--paper);
  border: none; border-left: none;
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
  font-family: var(--sans); font-size: 10.5px; font-weight: 600;
  padding: 3px 9px; letter-spacing: .1em;
}
.body { flex: 1; padding: 14px 40px 14px 0; min-width: 0; display: flex; flex-direction: column; }
.body h3 {
  margin: 0 0 8px; font-size: 16px; color: var(--ink); line-height: 1.4; letter-spacing: -.01em; transition: color .2s;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.card:hover .body h3 { color: var(--green-deep); }
.digest {
  margin: 0; font-size: 13px; color: var(--muted); line-height: 1.7; flex: 1;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.meta {
  margin-top: 8px; padding-top: 7px; border-top: 1px solid var(--line);
  display: flex; justify-content: space-between;
  font-family: var(--mono); font-size: 11px; letter-spacing: .05em; color: var(--muted);
}
.views { color: var(--gold-ink); }
.go {
  position: absolute; right: 14px; top: 50%; transform: translate(-6px, -50%); opacity: 0;
  color: var(--green-deep); font-size: 18px; transition: color var(--dur-micro), transform var(--dur-micro);
}
.card:hover .go { opacity: 1; transform: translate(0, -50%); }

.pager { display: flex; justify-content: center; margin-top: 30px; }
.pager :deep(.el-pagination.is-background .btn-prev),
.pager :deep(.el-pagination.is-background .btn-next) {
  border-radius: var(--radius-sm); background: var(--paper);
}
.pager :deep(.el-pagination.is-background .el-pager li) {
  border-radius: var(--radius-sm);
  background: var(--paper); color: var(--ink);
  border: 1.5px solid var(--line-strong);
}
.pager :deep(.el-pagination.is-background .el-pager li:not(.is-disabled).is-active) {
  background: var(--green); color: var(--paper);
  border-color: var(--ink); font-weight: 700;
}

@media (max-width: 800px) {
  .grid { grid-template-columns: 1fr; }
  .card:nth-child(even) { margin-top: 0; }
}
@media (max-width: 760px) {
  .cover { width: 130px; }
  .featured { grid-template-columns: 1fr; }
  .f-cover { min-height: 180px; border-right: none; border-bottom: 1px solid var(--line); }
  .art-hero { flex-direction: row; }
  .rail-card { flex: 0 0 200px; }
  .rail-plate { aspect-ratio: 200 / 96; }
  .search { width: 100%; }
}
</style>
