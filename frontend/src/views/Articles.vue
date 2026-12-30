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

    <!-- 刊头栏线：期号感装饰行 -->
    <div class="issue-line" aria-hidden="true">
      <span class="il-seal">刊</span>
      <span class="il-name">田野刊物 · FIELD JOURNAL</span>
      <span class="il-rule"></span>
      <span class="il-no mono">从化香米 · 稻作长卷</span>
    </div>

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
      <router-link :to="`/article/${list[0].id}`" class="featured fx-card shape-scroll" v-tilt="{ max: 4, lift: 5 }"
        v-gather="{ dir: 'up', fx: 'zoom', delay: 80 }">
        <div class="f-cover">
          <img :src="list[0].coverImage || '/images/banner-dawn.webp'" :alt="list[0].title" loading="lazy" decoding="async" />
          <span class="f-badge" data-depth style="--depth:36px">本期头条</span>
        </div>
        <div class="f-body" data-depth style="--depth:22px">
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
        <router-link v-for="(a, i) in list.slice(1)" :key="a.id" :to="`/article/${a.id}`" class="card fx-card" v-tilt="{ max: 6, lift: 6 }"
          v-gather="{ dir: i % 2 ? 'right' : 'left', fx: 'fly', delay: 60 + i * 60 }">
          <div class="cover">
            <img :src="a.coverImage || '/images/banner-dawn.webp'" :alt="a.title" loading="lazy" decoding="async" />
            <span v-if="a.categoryName" class="cat-tag" data-depth style="--depth:32px">{{ a.categoryName }}</span>
          </div>
          <div class="body" data-depth style="--depth:20px">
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
        <EChart v-if="moreOpen && catRows.length" :option="catOption" height="252px" @chart-click="onSliceClick" />
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">按栏目浏览 <b>点击即筛选</b></p>
        <button type="button" class="sd-row" :class="{ on: !categoryId }" @click="pickFromDrawer(null)">
          <i class="sd-chip all" aria-hidden="true"></i>
          <b>ALL</b><span>全部栏目</span>
          <span class="sd-bar" aria-hidden="true"><i style="width:100%"></i></span>
          <em>{{ catTotal || total }} 篇</em>
        </button>
        <button v-for="(c, i) in catRows" :key="c.id" type="button" class="sd-row"
          :class="{ on: categoryId === c.id }" @click="pickFromDrawer(c.id)">
          <i class="sd-chip" :style="{ background: CAT_COLORS[i % CAT_COLORS.length] }" aria-hidden="true"></i>
          <b>{{ String(i + 1).padStart(2, '0') }}</b><span>{{ c.name }}</span>
          <span class="sd-bar" aria-hidden="true">
            <i :style="{ width: (catTotal ? Math.round(c.count / catTotal * 100) : 0) + '%', background: CAT_COLORS[i % CAT_COLORS.length] }"></i>
          </span>
          <em>{{ c.count }} 篇</em>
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
import { ref, computed, defineAsyncComponent, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { useRoute } from 'vue-router'
import { articlePage, categoryList } from '../api'
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'
import StageDrawer from '../components/StageDrawer.vue'
/* ECharts 只在侧栏打开时才需要：异步组件 + v-if=moreOpen 门控 */
const EChart = defineAsyncComponent(() => import('../components/EChart.vue'))

/* 侧栏：栏目分布（一次性拉全量在册文章按栏目计数，数据来自真实接口） */
const moreOpen = ref(false)
const catRows = ref([])
const catTotal = computed(() => catRows.value.reduce((s, c) => s + c.count, 0))
/* 稻田色系：与全站墨田长卷一致，同明度暖色 */
const CAT_COLORS = ['#c99a4a', '#7a9a6d', '#a6331f', '#4a6b6f', '#b07a3f', '#8a7a4a']
const catOption = computed(() => ({
  backgroundColor: 'transparent',
  color: CAT_COLORS,
  tooltip: {
    trigger: 'item',
    backgroundColor: 'rgba(253,250,241,.97)', borderColor: 'rgba(143,106,44,.45)', borderWidth: 1,
    textStyle: { color: '#211f19', fontSize: 12 },
    formatter: (p) => `${p.name} · ${p.value} 篇（${p.percent}%）`
  },
  title: {
    text: String(catTotal.value),
    subtext: '篇在册',
    left: 'center', top: '42%',
    textStyle: { color: '#211f19', fontSize: 30, fontWeight: 700, fontFamily: 'Georgia, serif' },
    subtextStyle: { color: '#6b5d43', fontSize: 11 },
    itemGap: 2
  },
  series: [{
    type: 'pie', radius: ['46%', '70%'], center: ['50%', '50%'],
    avoidLabelOverlap: true, padAngle: 1.5,
    itemStyle: { borderColor: '#fdfaf1', borderWidth: 2.5, borderRadius: 3 },
    label: { color: '#2a261f', fontSize: 12, lineHeight: 16, formatter: '{b}\n{c} 篇' },
    labelLine: { lineStyle: { color: 'rgba(143,106,44,.55)', width: 1 }, length: 12, length2: 10, smooth: true },
    emphasis: { scale: true, scaleSize: 5, label: { color: '#211f19', fontWeight: 700 } },
    data: catRows.value.map((c, i) => ({
      name: c.name, value: c.count,
      itemStyle: { color: CAT_COLORS[i % CAT_COLORS.length] }
    }))
  }]
}))
const onSliceClick = (params) => {
  const hit = catRows.value[params.dataIndex]
  if (hit) pickFromDrawer(hit.id)
}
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
  '品种特征': '/images/variety-simiao.webp',
  '产区环境': '/images/river-valley.webp',
  '选购方法': '/images/rice-package-label.webp',
  '烹饪方法': '/images/claypot-moody.webp',
  '品牌介绍': '/images/brand-packages.webp'
}
const FALLBACK_IMAGES = [
  '/images/banner-dawn.webp', '/images/ducks-field.webp', '/images/paddy-sunset.webp',
  '/images/steam-bowl.webp', '/images/quiz-basket.webp', '/images/origin-field.webp'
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
.rail-arrows { display: flex; gap: 6px; }
.rail-arrows button {
  width: 32px; height: 28px; border: 1px solid var(--line); background: var(--paper);
  color: var(--ink); cursor: pointer; border-radius: var(--radius-sm); font-size: 13px;
  transition: background var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast);
}
.rail-arrows button:hover { background: var(--green); border-color: var(--green-deep); color: var(--paper); }
.rail-progress { position: relative; height: 1px; margin-top: 8px; background: var(--line); }
.rail-progress span {
  position: absolute; inset: 0; transform-origin: 0 50%; transform: scaleX(0);
  background: var(--cinnabar); will-change: transform;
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
}

/* ===== 重设计：田野刊物 ===== */
.issue-line{display:flex;align-items:center;gap:12px;margin:2px 0 14px;color:var(--muted)}
.il-seal{flex:none;width:26px;height:26px;display:grid;place-items:center;background:var(--cinnabar);color:#faf6ea;font-family:var(--callig);font-size:15px;border-radius:3px;transform:rotate(-3deg);box-shadow:inset 0 0 0 1.5px #faf6ea,inset 0 0 0 3px var(--cinnabar)}
.il-name{font-family:var(--display);font-size:13px;letter-spacing:.34em;color:var(--ink);white-space:nowrap}
.il-rule{flex:1;height:5px;border-top:2px solid var(--ink);border-bottom:1px solid var(--ink)}
.il-no{font-size:10px;letter-spacing:.18em;white-space:nowrap}
.cat-strip{border-bottom:3px double var(--line-strong);padding-bottom:12px}
.cs-chip{min-height:44px;border-radius:3px;background:#faf6ea}
.cs-chip.on{background:var(--cinnabar);border-color:var(--cinnabar-deep);color:#faf6ea;box-shadow:inset 0 0 0 1.5px #faf6ea}
.cs-chip.on em{color:#f6ded2}
.rail-arrows button{width:44px;height:44px;border-radius:3px}
.featured{position:relative;border:1px solid var(--line-strong);border-radius:3px;background:#faf6ea;box-shadow:0 1px 0 var(--line),0 18px 34px -22px rgba(33,31,25,.45),inset 0 0 0 5px #faf6ea,inset 0 0 0 6px var(--line);transition:transform .35s var(--ease-out),opacity .35s var(--ease-out);animation:feat-unroll .8s var(--ease-out) both}
@keyframes feat-unroll{from{opacity:0;clip-path:inset(0 6% 0 0)}to{opacity:1;clip-path:inset(0 0 0 0)}}
.featured:hover{transform:translateY(-4px)}
.f-cover{border-right:3px double var(--line-strong)}
.f-badge{transform:rotate(-2deg);border-radius:2px;box-shadow:inset 0 0 0 1.5px #faf6ea;letter-spacing:.3em}
.f-cat{display:inline-block;align-self:flex-start;padding:3px 9px;border:1.5px solid var(--cinnabar);color:var(--cinnabar-deep);border-radius:2px;transform:rotate(-1.5deg);background:rgba(246,222,210,.5)}
.f-body h2{font-family:var(--display);font-size:clamp(22px,2.6vw,30px);line-height:1.45}
.f-digest{font-size:14.5px}
.grid{counter-reset:artcard}
.card{counter-increment:artcard;border-radius:3px;background:#faf6ea;box-shadow:0 1px 0 var(--line),0 14px 26px -20px rgba(33,31,25,.5),inset 0 0 0 4px #faf6ea,inset 0 0 0 5px var(--line-light)}
.card::before{content:counter(artcard,decimal-leading-zero);position:absolute;right:12px;top:8px;font-family:var(--mono);font-size:10px;letter-spacing:.14em;color:var(--gold-ink);z-index:2}
.card:hover{transform:translateY(-5px)}
.cover{border-right:3px double var(--line-strong)}
.cat-tag{background:var(--cinnabar);border-radius:2px;transform:rotate(-2deg);box-shadow:inset 0 0 0 1.5px #faf6ea;letter-spacing:.18em}
.body h3{font-family:var(--display);font-size:17px}
.pager :deep(.el-pagination.is-background .el-pager li),.pager :deep(.el-pagination.is-background .btn-prev),.pager :deep(.el-pagination.is-background .btn-next){min-width:44px;height:44px;line-height:44px;border-radius:3px}
@media(max-width:640px){.il-name{letter-spacing:.18em}.il-no{display:none}.f-body{padding:18px}.body{padding-right:30px}}
@media(prefers-reduced-motion:reduce){.featured{animation:none}.featured,.card,.f-cover img,.cover img{transition:none}.featured:hover,.card:hover{transform:none}}


/* ===== 栏目总览侧栏重做（纸本抽屉内） ===== */
.sd-sec { padding: 16px 2px 18px; border-bottom: 1px solid rgba(33, 31, 25, .12); }
.sd-sec > .sd-sec-t {
  color: #55401a; font-size: 11px; letter-spacing: .24em;
  margin-bottom: 12px;
}
.sd-sec > .sd-sec-t b { color: #6b5d43; letter-spacing: .04em; }
.sd-note { color: #443e30; font-size: 12.5px; line-height: 1.9; }
.sd-row {
  display: flex; align-items: center; gap: 10px;
  width: 100%; min-height: 48px;
  padding: 7px 12px;
  border: 1px solid transparent; border-radius: 4px;
  background: transparent; cursor: pointer; text-align: left;
  color: #2a261f; font-size: 13.5px;
  transition: transform .22s var(--ease-out), background .2s, border-color .2s, box-shadow .22s;
}
.sd-row + .sd-row { margin-top: 4px; }
.sd-row:hover {
  transform: translateY(-2px);
  background: rgba(255, 253, 246, .85);
  border-color: rgba(143, 106, 44, .35);
  box-shadow: 0 10px 18px -14px rgba(88, 64, 20, .55);
  padding-left: 12px;
}
.sd-row.on {
  background: linear-gradient(90deg, rgba(61, 81, 56, .14), rgba(208, 165, 95, .1));
  border-color: rgba(61, 81, 56, .45);
  color: #211f19; font-weight: 700;
  box-shadow: inset 3px 0 0 #3d5138;
}
.sd-chip {
  flex: none; width: 12px; height: 12px;
  border-radius: 3px;
  box-shadow: inset 0 0 0 1px rgba(33, 31, 25, .18);
  transform: rotate(-4deg);
}
.sd-chip.all { background: linear-gradient(135deg, #c99a4a, #7a9a6d); }
.sd-row > b { flex: none; width: 24px; color: #6b5d43; font-family: var(--mono); font-weight: 400; font-size: 10px; }
.sd-row.on > b { color: #a6331f; font-weight: 700; }
.sd-row > span:not(.sd-bar) { flex: none; min-width: 72px; }
.sd-bar {
  flex: 1; min-width: 40px; height: 5px;
  border-radius: 99px;
  background: rgba(33, 31, 25, .09);
  overflow: hidden;
}
.sd-bar i { display: block; height: 100%; border-radius: 99px; background: #c99a4a; }
.sd-row > em { flex: none; font-style: normal; color: #55401a; font-family: var(--mono); font-size: 11px; }
.sd-row:focus-visible { outline: 2px solid #a6331f; outline-offset: 2px; }
@media (prefers-reduced-motion: reduce) {
  .sd-row { transition: none; }
  .sd-row:hover { transform: none; }
}
</style>
