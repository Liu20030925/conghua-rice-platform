<template>
  <div class="home ink-scroll">
    <Teleport to="body">
      <IntroScene v-if="showIntro" @done="onIntroDone" />
    </Teleport>
    <aside ref="railEl" class="chapter-rail mono" :class="{ 'on-ink': railOnInk }" aria-label="章节导航">
      <span class="rail-mark">卷</span>
      <nav>
        <a v-for="chapter in chapters" :key="chapter.id" :href="`#${chapter.id}`"
          :class="{ active: activeChapter === chapter.id, ink: railInkItems[chapter.id] }"
          @click.prevent="scrollToChapter(chapter.id)">
          <b>{{ chapter.no }}</b><span>{{ chapter.label }}</span>
        </a>
      </nav>
      <span class="rail-coordinate">23.4°N</span>
    </aside>

    <!-- ================= 卷首 ================= -->
    <HomeHero :paused="showIntro" @replay="replayIntro" @enter="scrollToArticles" />

    <div class="signal-strip" tabindex="0" aria-label="平台主题：一粒米的来处，一方水土的答案，从田间到餐桌，北回归线23.4度，晚造新米，稻作周期120天">
      <div class="ticker-track">
        <span v-for="n in 2" :key="n" class="ticker-segment mono">
          一粒米的来处 <i>◆</i> 一方水土的答案 <i>◆</i> 从田间到餐桌 <i>◆</i> 北回归线 23.4°N <i>◆</i> 晚造新米登场 <i>◆</i> 稻作周期 120 天 <i>◆</i>&nbsp;
        </span>
      </div>
    </div>

    <!-- ================= 01 风土 ================= -->
    <HomeTerroir />

    <!-- ================= 02 生长（浓墨一段） ================= -->
    <HomeGrowth />

    <!-- ================= 03 农时（节气长卷） =================
         与其余四卷同一骨架：左章节栏 + 右正文。
         长卷改成横向走的一行节气，一屏读完，不再靠滚动推进。 -->
    <section id="chronicle" class="chronicle" aria-labelledby="chronicle-title">
      <div class="section-shell">
        <div class="chapter-grid">
          <header class="chapter-head" v-gather="{ dir: 'up', fx: 'fly' }">
            <span class="chapter-index mono">03</span>
            <span class="chapter-label mono">GROWING CALENDAR / 农时</span>
            <span class="chapter-note">二十四节气，是这片田的另一本日历。</span>
            <span class="chapter-vert font-callig" aria-hidden="true">卷随日行</span>

            <!-- 卷脊：四季起止，把这一卷的时间轴先立在左栏 -->
            <aside class="chapter-spine" aria-label="四季起止">
              <p class="spine-kicker mono">四时起止 / QUARTERS</p>
              <ul class="spine-list">
                <li><b class="mono">02.04</b><span>春 · 立春至谷雨</span></li>
                <li><b class="mono">05.06</b><span>夏 · 立夏至大暑</span></li>
                <li><b class="mono">08.08</b><span>秋 · 立秋至霜降</span></li>
                <li><b class="mono">11.07</b><span>冬 · 立冬至大寒</span></li>
              </ul>
              <p class="spine-foot mono">日期取常年值，实际交节以天文台发布为准。</p>
              <span class="spine-seal font-callig" aria-hidden="true">日行</span>
            </aside>
          </header>

          <ScrollChronicle />
        </div>
      </div>
    </section>

    <!-- ================= 04 出发 ================= -->
    <HomeExplore />

    <!-- ================= 05 档案（浓墨一段） ================= -->
    <HomeStories />

    <!-- ================= 卷尾 ================= -->
    <section class="closing" aria-labelledby="closing-title">
      <span class="closing-mark" aria-hidden="true">＊</span>
      <p class="mono" v-gather="{ dir: 'down', fx: 'fly' }">// 下一次端起饭碗时，愿你想起一条河、一阵风，和弯下腰的人。</p>
      <h2 id="closing-title" class="font-callig" v-gather="{ dir: 'up', fx: 'zoom', delay: 120 }">好好吃饭，<br>也认真认识一粒米。</h2>
      <div class="closing-actions" v-gather="{ dir: 'up', fx: 'fly', delay: 260 }">
        <router-link class="mono" to="/quiz">用十道题，测测你懂多少米 <span aria-hidden="true">↗</span></router-link>
        <router-link class="mono" to="/qa">还有一个问题？去问稻香 <span aria-hidden="true">→</span></router-link>
      </div>
      <span class="closing-seal" aria-hidden="true">稻田<br>长卷</span>
    </section>
  </div>
</template>

<script setup>
import { defineAsyncComponent, onMounted, onUnmounted, ref } from 'vue'
import ScrollChronicle from '../components/ScrollChronicle.vue'
/* 开场只在每会话首次/重播时渲染（v-if=showIntro）：异步加载，已看过/减少动态的用户不下载开场代码 */
const IntroScene = defineAsyncComponent(() => import('../components/IntroScene.vue'))
import HomeHero from '../components/home/HomeHero.vue'
import HomeTerroir from '../components/home/HomeTerroir.vue'
import HomeGrowth from '../components/home/HomeGrowth.vue'
import HomeExplore from '../components/home/HomeExplore.vue'
import HomeStories from '../components/home/HomeStories.vue'

/* 开场：每次会话只播一次，减少动态效果时不播。
   sessionStorage 在隐私模式/禁用存储时可能抛错，容错后最多重复播，不能拖垮首页。 */
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const introSeen = () => { try { return !!sessionStorage.getItem('intro-seen') } catch { return false } }
const showIntro = ref(!reducedMotion && !introSeen())
const onIntroDone = () => {
  try { sessionStorage.setItem('intro-seen', '1') } catch { /* 存储不可用时忽略 */ }
  showIntro.value = false
}
const replayIntro = () => { showIntro.value = true }

const chapters = [
  { id: 'terroir', no: '01', label: '风土' },
  { id: 'growth', no: '02', label: '生长' },
  { id: 'chronicle', no: '03', label: '农时' },
  { id: 'index', no: '04', label: '出发' },
  { id: 'articles', no: '05', label: '档案' }
]
const activeChapter = ref('')
const railOnInk = ref(false)
const railEl = ref(null)
/* 卷首坐标直接展示终值，避免长时间数字滚动干扰阅读。 */
let chapterObserver = null
const scrollToChapter = (id) => {
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  document.getElementById(id)?.scrollIntoView({ behavior: reduced ? 'auto' : 'smooth', block: 'start' })
}

/* 轨道压在深色段上时切换为纸色字。
   不跟 activeChapter 走：滚出章节区后（卷尾·纸 / 页脚·墨）颜色状态会与真实底色脱节，
   所以按真实采样判定——整轨看 rail 自身中线，每个章节项看它自己的中线，
   这样轨道横跨「深卷 / 浅卷」交界时，落在纸面上的那一项仍是墨字。 */
const railInkItems = ref({})
const updateRailInk = () => {
  const rail = railEl.value
  if (!rail) return
  const darkRanges = ['terroir', 'chronicle', 'articles']
    .map(id => document.getElementById(id))
    .concat(document.querySelector('.footer'))
    .filter(Boolean)
    .map(el => {
      const r = el.getBoundingClientRect()
      return [r.top, r.bottom]
    })
  const inDark = y => darkRanges.some(([t, b]) => t <= y && b >= y)
  const rr = rail.getBoundingClientRect()
  railOnInk.value = inDark(rr.top + rr.height / 2)
  const map = {}
  rail.querySelectorAll('nav a').forEach((a, i) => {
    const ch = chapters[i]
    if (!ch) return
    const ar = a.getBoundingClientRect()
    map[ch.id] = inDark(ar.top + ar.height / 2)
  })
  railInkItems.value = map
}
let railTick = false
const scheduleRailInk = () => {
  if (railTick) return
  railTick = true
  requestAnimationFrame(() => { railTick = false; updateRailInk() })
}

const scrollToArticles = () => {
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  document.getElementById('articles')?.scrollIntoView({ behavior: reduced ? 'auto' : 'smooth' })
}

onMounted(() => {
  chapterObserver = new IntersectionObserver(entries => {
    for (const entry of entries) {
      if (entry.isIntersecting) activeChapter.value = entry.target.id
    }
  }, { rootMargin: '-45% 0px -50% 0px' })
  chapters.forEach(chapter => {
    const section = document.getElementById(chapter.id)
    if (section) chapterObserver.observe(section)
  })

  updateRailInk()
  window.addEventListener('scroll', scheduleRailInk, { passive: true })
  window.addEventListener('resize', scheduleRailInk, { passive: true })
})
onUnmounted(() => {
  chapterObserver?.disconnect()
  window.removeEventListener('scroll', scheduleRailInk)
  window.removeEventListener('resize', scheduleRailInk)
})
</script>

<style scoped>
/* ============================================================
   首页 · 墨田长卷
   卷首（纸）— 01 风土（墨）— 02 生长（纸）— 03 农时（墨）
            — 04 出发（纸）— 05 档案（墨）— 卷尾（纸）
   ============================================================ */
.ink-scroll {
  --page-pad: clamp(20px, 4.6vw, 82px);
  --section-space: clamp(54px, 5.4vw, 92px);
  --vert-ink: rgba(33, 31, 25, .34);
  color: var(--ink);
}
/* 五卷共用：section-shell 内边距（子组件根/内层都命中） */
:deep(.section-shell) { padding-inline: var(--page-pad); }

/* ---------- 竖排章节轨道 ---------- */
.chapter-rail {
  position: fixed; left: 16px; top: 50%; transform: translateY(-50%);
  z-index: 40;
  display: flex; flex-direction: column; align-items: center; gap: 18px;
  color: var(--muted); font-size: 9px; letter-spacing: .2em;
}
.rail-mark { color: var(--cinnabar); font-family: var(--serif); font-size: 13px; }
.chapter-rail nav { display: flex; flex-direction: column; gap: 24px; }
.chapter-rail nav a {
  position: relative;
  display: flex; flex-direction: column; align-items: center; gap: 6px;
  padding: 5px 3px;
  color: var(--ink-2); font-size: 12px; letter-spacing: .14em;
  transition: color var(--dur-fast);
}
.chapter-rail nav a b { font-size: 12px; font-weight: 500; color: var(--ink); transition: color var(--dur-fast); }
.chapter-rail nav a::after {
  content: ""; position: absolute; top: 0; right: -7px;
  width: 1px; height: 0; background: linear-gradient(180deg, var(--ink), var(--cinnabar));
  transition: height var(--dur-base) var(--ease-brush);
}
.chapter-rail nav a:hover, .chapter-rail nav a.active { color: var(--ink); }
.chapter-rail nav a.active b, .chapter-rail nav a:hover b { color: var(--cinnabar); }
.chapter-rail nav a.active::after { height: 100%; }
.rail-coordinate { color: var(--paper-muted); font-size: 10px; }
/* 深墨段里落在浓墨底上的那一项改用纸色与提亮朱砂，否则序号整排看不清。
   逐项判定，白黑交界处不会把纸面上的项一起漂白。 */
.chapter-rail nav a.ink { color: rgba(250, 246, 234, .9); text-shadow: 0 1px 3px rgba(0, 0, 0, .45); }
.chapter-rail nav a.ink b { font-size: 11px; color: rgba(250, 246, 234, .74); }
.chapter-rail nav a.ink:hover,
.chapter-rail nav a.ink.active { color: var(--paper-warm); }
.chapter-rail nav a.ink.active b,
.chapter-rail nav a.ink:hover b { color: #f7a48c; font-weight: 600; }
.chapter-rail nav a.ink::after { background: linear-gradient(180deg, var(--paper-warm), #f29273); }
.chapter-rail.on-ink .rail-mark { color: #f29273; }
.chapter-rail.on-ink .rail-coordinate { color: rgba(250, 246, 234, .58); }


/* ---------- 跑马灯：墨线分幅 ---------- */
.signal-strip { position: relative; overflow: hidden; border-block: 1px solid var(--line); background: rgba(33, 31, 25, .018); }
.ticker-track { display: flex; width: max-content; padding: 18px 0; animation: ticker-roll 34s linear infinite; }
.signal-strip:hover .ticker-track,
.signal-strip:focus-within .ticker-track { animation-play-state: paused; }
.signal-strip:focus-visible { outline: 2px solid var(--green); outline-offset: -2px; }
.ticker-segment { color: var(--muted); font-size: 11px; letter-spacing: .16em; white-space: nowrap; }
.ticker-segment i { display: inline-block; width: 5px; height: 5px; margin: 0 18px; background: var(--cinnabar); font-size: 0; line-height: 0; vertical-align: middle; transform: rotate(-4deg); opacity: .8; }

/* ---------- 章节骨架 + 卷脊（五卷共用一份） ----------
   01/02/04/05 已拆为子组件，骨架样式留在 Home 以 :deep 穿透到各卷，
   03 农时在 Home 内同样命中。各卷自有样式（含墨段提亮、一卷一屏、响应式）在子组件内。 */
/* ---------- 章节骨架 ---------- */
/* 章节栏与正文同高：卷脊要顺着章节栏一直落到段尾，才能把那段留白吃住 */
:deep(.chapter-grid) { display: grid; grid-template-columns: minmax(200px, 1fr) minmax(0, 4fr); gap: clamp(24px, 3.4vw, 64px); align-items: stretch; }
/* 大卷号与右栏大标题顶部对齐：两条各自 8 / 10px 的起点差正好抵掉 2px 分隔线与字体行间 */
:deep(.chapter-body) { padding-top: 10px; }
:deep(.chapter-head) {
  position: relative;
  display: flex; flex-direction: column;
  padding-top: 8px;
  border-top: 2px solid var(--ink);
}
:deep(.chapter-head::before) {
  content: ""; position: absolute; top: -2px; left: 0;
  width: 54px; height: 2px; background: var(--cinnabar);
}
:deep(.chapter-index) { display: block; font-size: clamp(58px, 6vw, 100px); line-height: 1; color: var(--ink-15); letter-spacing: .04em; }
:deep(.chapter-label) { display: block; margin-top: 16px; color: var(--green); font-size: 10px; letter-spacing: .22em; }
:deep(.chapter-note) { display: block; margin-top: 10px; max-width: 210px; color: var(--ink-3); font-size: 12.5px; line-height: 1.85; }
:deep(.chapter-vert) {
  position: absolute; right: -8px; top: 10px;
  writing-mode: vertical-rl;
  font-size: clamp(18px, 1.55vw, 25px);
  letter-spacing: .32em;
  color: var(--vert-ink);
  padding-left: 12px;
  border-left: 1px solid var(--ink-15);
  pointer-events: none;
}
/* ---------- 卷脊：章节栏的纵向边注 ----------
   章节栏从标题到段尾原本是一条 700–1000px 的纯空白。
   这里给一条带刻度的竖线，把常数、日历、检索词挂在上面：
   信息在上、注脚与印章压到段尾，中间那段竖线本身就是“卷脊”。 */
:deep(.chapter-spine) {
  position: relative;
  flex: 1 1 auto;
  display: flex; flex-direction: column;
  min-height: 0;
  margin-top: clamp(26px, 3.2vw, 44px);
  padding-left: 15px;
  border-left: 1px solid var(--line-strong);
}
/* 卷脊上的刻度：每 56px 一道小横线，像旧档案的装订孔 */
:deep(.chapter-spine::before) {
  content: ""; position: absolute; left: -1px; top: 0; bottom: 0;
  width: 5px;
  pointer-events: none;
  background: repeating-linear-gradient(180deg, var(--line) 0 1px, transparent 1px 56px);
}
:deep(.spine-kicker) { margin: 0 0 clamp(14px, 1.8vw, 22px); color: var(--gold-ink); font-size: 9.5px; letter-spacing: .2em; }
:deep(.spine-list) { display: flex; flex-direction: column; gap: clamp(12px, 1.5vw, 20px); margin: 0; padding: 0; list-style: none; }
:deep(.spine-list li) { position: relative; display: flex; flex-direction: column; gap: 4px; }
:deep(.spine-list li::before) {
  content: ""; position: absolute; left: -15px; top: .62em;
  width: 8px; height: 1px; background: var(--line-strong);
}
:deep(.spine-list b) {
  color: var(--ink-strong);
  font-family: var(--display); font-weight: 400; font-size: 19px;
  line-height: 1.2; letter-spacing: .04em;
  transition: color var(--dur-fast);
}
:deep(.spine-list span) { color: var(--ink-3); font-size: 11.5px; line-height: 1.7; letter-spacing: .02em; }
/* 检索词是链接：悬停整条上色，箭头从左侧长出来 */
:deep(.spine-links li a) { display: flex; flex-direction: column; gap: 4px; color: inherit; }
:deep(.spine-links li a:hover b) { color: var(--green-deep); }
:deep(.spine-links li a:hover span) { color: var(--ink); }
:deep(.spine-foot) {
  margin: auto 0 0;
  padding-top: clamp(16px, 2.2vw, 30px);
  max-width: 176px;
  color: var(--muted); font-size: 9.5px; line-height: 1.95; letter-spacing: .04em;
}
:deep(.spine-seal) {
  align-self: flex-start;
  margin-top: 18px;
  padding: 6px 4px;
  writing-mode: vertical-rl;
  border: 1px solid rgba(166, 51, 31, .45);
  color: var(--cinnabar-deep);
  font-size: 13px; line-height: 1.4; letter-spacing: .24em;
}
/* 墨段里朱砂要提亮，否则浓墨底上看不出那是一枚印 */
:deep(#terroir .spine-seal),
:deep(#articles .spine-seal) { color: #e7a189; border-color: rgba(231, 161, 137, .42); }
/* 卷脊逐条落定：等章节头整体揭完再一条条推出来，与 v-gather 的节奏接上 */
:deep(.chapter-head.gathered .spine-kicker),
:deep(.chapter-head.gathered .spine-list li),
:deep(.chapter-head.gathered .spine-foot),
:deep(.chapter-head.gathered .spine-seal) { animation: spine-in .56s var(--ease-out) both; }
:deep(.chapter-head.gathered .spine-list li:nth-child(1)) { animation-delay: .10s; }
:deep(.chapter-head.gathered .spine-list li:nth-child(2)) { animation-delay: .16s; }
:deep(.chapter-head.gathered .spine-list li:nth-child(3)) { animation-delay: .22s; }
:deep(.chapter-head.gathered .spine-list li:nth-child(4)) { animation-delay: .28s; }
:deep(.chapter-head.gathered .spine-list li:nth-child(5)) { animation-delay: .34s; }
:deep(.chapter-head.gathered .spine-foot) { animation-delay: .40s; }
:deep(.chapter-head.gathered .spine-seal) { animation-delay: .48s; }
@keyframes spine-in {
  from { opacity: 0; transform: translateX(-12px); }
  to { opacity: 1; transform: none; }
}

/* ---------- 03 农时：墨段（与 01/05 同属墨章） ----------
   与另四卷共用 chapter-grid 骨架；正文是一屏高的节气卷。 */
.chronicle {
  position: relative;
  color: var(--ink);
  --ink: #f2ecdd;
  --ink-strong: #fffdf7;
  --ink-2: #ded4bd;
  --ink-3: rgba(250, 246, 234, .84);
  --muted: rgba(250, 246, 234, .76);
  --gold: #d9bb7f;
  --gold-ink: #ecd8a6;
  --gold-soft: #f4e6c2;
  --green: #93ae84;
  --green-deep: #a9c39b;
  --cinnabar-soft: #f4c9b6;
  --paper-muted: rgba(250, 246, 234, .58);
  --line: rgba(250, 246, 234, .18);
  --line-strong: rgba(250, 246, 234, .40);
  --ink-15: rgba(250, 246, 234, .16);
  --ink-40: rgba(250, 246, 234, .40);
  --vert-ink: rgba(250, 246, 234, .38);
  background:
    radial-gradient(46rem 26rem at 82% 6%, rgba(250, 246, 234, .05), transparent 64%),
    linear-gradient(180deg, #1b1912 0%, #14130d 46%, #1b1912 100%);
  border-block: 1px solid rgba(250, 246, 234, .14);
  overflow: clip;
}
.chronicle::before {
  content: "";
  position: absolute; inset: -2%;
  z-index: 0;
  pointer-events: none;
  background:
    linear-gradient(248deg,
      rgba(250, 246, 234, .07) 0%,
      rgba(250, 246, 234, .022) 24%,
      transparent 44%,
      transparent 58%,
      rgba(217, 187, 127, .03) 78%,
      rgba(217, 187, 127, .075) 100%);
  animation: aura-drift 23s ease-in-out infinite alternate;
}
.chronicle .chapter-head,
.chronicle .chapter-body { position: relative; z-index: 1; }
#chronicle .chapter-label { color: var(--green); }
#chronicle .chapter-index { color: rgba(250, 246, 234, .28); }
#chronicle .spine-seal { color: #e7a189; border-color: rgba(231, 161, 137, .42); }

/* 一卷一屏（03 农时一份；其余四卷在各自子组件内） */
.chronicle {
  --screen-pad: clamp(32px, 4.4vh, 52px);
  display: flex;
  align-items: center;
  min-height: 100vh;
  min-height: 100svh;
  padding-block: var(--screen-pad);
}
/* 03 的正文撑满一屏：节气卷压到段尾，与左栏卷脊同时收口 */
.chronicle .chapter-grid { min-height: calc(100svh - 2 * var(--screen-pad)); }
.chronicle > .section-shell { width: 100%; }

/* ---------- 卷尾 ---------- */
.closing {
  position: relative;
  min-height: 520px;
  display: flex; flex-direction: column; justify-content: center; align-items: center;
  padding: 80px var(--page-pad);
  background: linear-gradient(180deg, transparent 40%, rgba(91, 115, 83, .05) 100%);
  text-align: center;
  overflow: hidden;
}
/* 卷尾同样给一层缓慢气韵，让落款段不是一块静态纸 */
.closing::before {
  content: "";
  position: absolute; inset: -2%;
  pointer-events: none;
  background:
    linear-gradient(112deg,
      rgba(91, 115, 83, .07) 0%,
      transparent 40%,
      transparent 60%,
      rgba(154, 118, 53, .06) 100%);
  animation: aura-drift 28s ease-in-out infinite alternate;
}
.closing p, .closing h2, .closing-actions { position: relative; z-index: 1; }
.closing-mark { position: absolute; top: 34px; color: var(--cinnabar); font-size: 50px; opacity: .85; }
.closing p { margin: 0; color: var(--muted); font-size: 12px; letter-spacing: .1em; }
.closing h2 {
  margin: 22px 0 0;
  font-weight: 400;
  font-size: clamp(50px, 7vw, 116px);
  line-height: 1.14; letter-spacing: .04em;
  color: var(--ink-strong);
}
.closing-actions { display: flex; gap: 40px; flex-wrap: wrap; justify-content: center; margin-top: 50px; }
.closing-actions a {
  display: inline-flex; align-items: center; gap: 22px;
  min-height: 48px;
  border-bottom: 1px solid var(--ink-40);
  color: var(--ink-2); font-size: 13px; letter-spacing: .06em;
  transition: gap var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast);
}
.closing-actions a:hover { gap: 32px; color: var(--green-deep); border-color: var(--green); }
.closing-seal {
  position: absolute;
  right: clamp(22px, 7vw, 120px); bottom: clamp(40px, 9vh, 110px);
  writing-mode: vertical-rl;
  padding: 8px 6px;
  border: 1.5px solid rgba(166, 51, 31, .55);
  color: rgba(166, 51, 31, .75);
  font-family: var(--serif); font-weight: 900; font-size: 15px; line-height: 1.5; letter-spacing: .2em;
  transform: rotate(3deg);
  opacity: .8;
}

@keyframes aura-drift {
  0% { transform: translate3d(-1.8%, 1.2%, 0) scale(1); opacity: .78; }
  50% { opacity: 1; }
  100% { transform: translate3d(1.8%, -1.4%, 0) scale(1.07); opacity: .88; }
}

/* 滚动深度：大卷号与竖排题字随章节进出视口错层漂移（纯 CSS scroll-driven，
   不支持的浏览器保持静态）。只动装饰层，不动正文，阅读不晃。 */
@supports (animation-timeline: view()) {
  :deep(.chapter-index) {
    animation: index-drift linear both;
    animation-timeline: view();
    animation-range: entry 0% exit 100%;
  }
  :deep(.chapter-vert) {
    animation: vert-drift linear both;
    animation-timeline: view();
    animation-range: entry 0% exit 100%;
  }
  .closing h2 {
    animation: closing-push linear both;
    animation-timeline: view();
    animation-range: entry 10% entry 90%;
  }
}
@keyframes index-drift {
  from { transform: translateY(34px); }
  to { transform: translateY(-34px); }
}
@keyframes vert-drift {
  from { transform: translateY(-22px); }
  to { transform: translateY(22px); }
}
@keyframes closing-push {
  from { transform: perspective(900px) rotateX(9deg) translateY(36px); opacity: .35; }
  to { transform: perspective(900px) rotateX(0deg) translateY(0); opacity: 1; }
}

@media (prefers-reduced-motion: reduce) {
  :deep(.chapter-index), :deep(.chapter-vert), .closing h2 { animation: none; }
  .ticker-track { animation: none; transform: none; flex-wrap: wrap; width: 100%; }
  .ticker-segment { white-space: normal; }
  .ticker-segment:nth-child(2) { display: none; }
  /* 卷脊逐条落定一律不跑，直接给终态 */
  :deep(.chapter-head.gathered .spine-kicker),
  :deep(.chapter-head.gathered .spine-list li),
  :deep(.chapter-head.gathered .spine-foot),
  :deep(.chapter-head.gathered .spine-seal) { animation: none; }
}

/* ---------- 响应式（轨道 / 章节骨架 / 卷尾；各卷自有响应式在子组件内） ---------- */
/* 轨道显示的宽度段里，左侧给固定轨道留净空（轨道右缘约 66px，留 ~26px 呼吸位） */
@media (min-width: 1241px) {
  .ink-scroll { --page-pad: clamp(92px, 7vw, 116px); }
}
@media (max-width: 1240px) {
  .chapter-rail { display: none; }
}
@media (max-width: 1100px) {
  :deep(.chapter-grid) { grid-template-columns: 1fr; }
  :deep(.chapter-head) { position: static; display: flex; flex-direction: row; align-items: baseline; gap: 16px; flex-wrap: wrap; border-top: 0; padding-top: 0; }
  /* 单列排版下章节栏改为横排，卷脊不再需要 */
  :deep(.chapter-spine) { display: none; }
  :deep(.chapter-index) { font-size: 52px; }
  :deep(.chapter-label) { margin-top: 0; }
  :deep(.chapter-note) { margin-top: 0; max-width: none; }
}
@media (max-width: 760px) {
  :deep(.chapter-vert) { display: none; }
  .closing-seal { display: none; }
}
@media (max-width: 560px) {
  .ink-scroll { --page-pad: 20px; --section-space: 64px; }
  .ticker-segment { font-size: 10px; }
  .closing-actions { flex-direction: column; gap: 16px; }
}

/* ===== 3D 增强：滚动景深加大 / 卷尾印呼吸 / 轨道光晕 / 跑马灯稻粒 ===== */
@keyframes index-drift { from { transform: translateY(46px); } to { transform: translateY(-46px); } }
@keyframes vert-drift { from { transform: translateY(-30px); } to { transform: translateY(30px); } }
.closing-seal { animation: closing-seal-breathe 4.8s ease-in-out infinite; }
@keyframes closing-seal-breathe {
  0%,100% { box-shadow: 0 0 0 0 rgba(166,51,31,0); }
  50% { box-shadow: 0 14px 30px -12px rgba(166,51,31,.55); }
}
.closing-mark { animation: closing-mark-float 5s ease-in-out infinite; display: inline-block; }
@keyframes closing-mark-float { 0%,100% { transform: translateY(0) rotate(0deg); } 50% { transform: translateY(-8px) rotate(24deg); } }
.closing-actions a { transition: gap var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast), transform .35s var(--ease-out); }
.closing-actions a:hover { transform: translateY(-3px); }
.chapter-rail nav a.active b { text-shadow: 0 0 12px rgba(166,51,31,.55); }
.ticker-segment i { animation: ticker-grain 2.8s ease-in-out infinite; }
@keyframes ticker-grain { 0%,100% { opacity: .55; transform: rotate(-4deg) scale(1); } 50% { opacity: 1; transform: rotate(38deg) scale(1.35); } }
:deep(.spine-seal) { transition: box-shadow .4s, transform .4s var(--ease-out); }
:deep(.chapter-head:hover .spine-seal) { transform: rotate(-3deg) translateY(-2px); box-shadow: 0 10px 20px -10px rgba(166,51,31,.55); }
@media (prefers-reduced-motion: reduce) {
  .closing-seal, .closing-mark, .ticker-segment i { animation: none; }
  .closing-actions a:hover { transform: none; }
}


/* ===== 序号修正：去掉穿字的顶边长线+朱砂段，短金线挂在序号下方随字走 ===== */
:deep(.chapter-head) { border-top: 0; padding-top: 0; }
:deep(.chapter-head::before) { content: none; }
:deep(.chapter-index) {
  position: relative;
  padding-bottom: 18px;
}
:deep(.chapter-index::after) {
  content: "";
  position: absolute; left: 2px; bottom: 0;
  width: 54px; height: 3px; border-radius: 2px;
  background: linear-gradient(90deg, #d0a55f, rgba(208, 165, 95, .25));
}
:deep(.chapter-label) { margin-top: 14px; }
:deep(.chapter-vert) { top: 6px; }
@keyframes index-drift {
  from { transform: translateY(10px); }
  to { transform: translateY(-10px); }
}
@keyframes vert-drift {
  from { transform: translateY(-8px); }
  to { transform: translateY(8px); }
}
@media (max-width: 1100px) {
  :deep(.chapter-index) { padding-bottom: 12px; }
}

/* 首页各卷入口链接按钮化（只在首页作用域） */
:deep(.ink-link) {
  display: inline-flex; align-items: center; gap: 10px;
  min-height: 48px; padding: 0 22px;
  border: 1.5px solid rgba(120, 92, 40, .6); border-radius: 999px;
  background: linear-gradient(180deg, #fffdf6, #f3ead3);
  color: #211f19 !important;
  font-weight: 700; letter-spacing: .06em;
  box-shadow: 0 4px 0 rgba(120, 92, 40, .38), 0 14px 22px -14px rgba(88, 64, 20, .55);
  transition: transform .22s var(--ease-out), box-shadow .22s, border-color .22s;
}
:deep(.ink-link)::after { display: none; }
:deep(.ink-link:hover) {
  transform: translateY(-3px);
  border-color: var(--gold-ink);
  box-shadow: 0 7px 0 rgba(120, 92, 40, .42), 0 20px 28px -14px rgba(88, 64, 20, .6);
}
:deep(.ink-link:active) { transform: translateY(1px); box-shadow: 0 1px 0 rgba(120, 92, 40, .4); }
:deep(.ink-link:focus-visible) { outline: 3px solid var(--cinnabar); outline-offset: 3px; }
@media (prefers-reduced-motion: reduce) {
  :deep(.ink-link) { transition: none; }
  :deep(.ink-link:hover), :deep(.ink-link:active) { transform: none; }
}
</style>
