<template>
  <!-- 03 农时 · 二十四节气长卷（一屏版）
       原先是纵向滚动驱动，整卷要占两屏多。现在改成横向的一条节气卷：
       二十四格排成一行，卷自己往前走，换季时翻过一页，点任一格即停在该节气。
       骨架交给 Home.vue 的 chapter-grid，这里只负责右栏正文。 -->
  <div class="chapter-body chron-body" @mouseenter="hold = true" @mouseleave="hold = false"
    @focusin="hold = true" @focusout="hold = false">
    <div class="chron-top">
      <h2 id="chronicle-title" class="font-callig">二十四节气，<br>一条会走的长卷</h2>
      <p class="chron-lede">
        不用滚动，卷自己往前走：二十四节气依次行过，换季时翻过一页。
        <span class="drag-only">按住这一条还能左右拉动，松手落在最近的一格；</span>
        点任一节气，翻到那一页读。
      </p>
    </div>

    <div class="chron-main">
      <span class="chron-glyph font-callig" aria-hidden="true">{{ season.glyph }}</span>

      <div class="chron-copy">
        <div class="chron-meta mono">
          <span>{{ String(index + 1).padStart(2, '0') }} / 24</span>
          <span>{{ term.month }}月{{ term.day }}日 · 常年</span>
          <span class="chron-quarter">{{ season.name }} · {{ season.quarter }}</span>
        </div>
        <Transition name="term" mode="out-in">
          <h3 :key="term.name" class="chron-term font-callig">{{ term.name }}</h3>
        </Transition>
        <p class="chron-note">{{ term.note }}</p>
        <p class="chron-season-line">{{ season.line }}</p>
      </div>

      <figure class="chron-plate shape-torn">
        <img :src="season.image" :alt="season.alt" loading="lazy" decoding="async">
        <span ref="coverEl" class="chron-cover" aria-hidden="true"></span>
        <figcaption class="mono">{{ season.caption }}</figcaption>
      </figure>
    </div>

    <div class="chron-strip">
      <div class="chron-strip-head mono">
        <span>节气卷 / 24 SOLAR TERMS</span>
        <span class="chron-strip-hint">{{ hint }}</span>
      </div>
      <!-- 卷轴视窗：按住即可拉动，跟手位移，松手吸附到最近的一格 -->
      <div class="chron-drag" :class="{ 'is-pulling': pulling }" @pointerdown="onDown">
        <ol ref="stripEl" class="chron-terms" :style="stripStyle" aria-label="二十四节气"
          @click.capture="onClickCapture">
          <li v-for="(item, i) in terms" :key="item.name"
            :class="{ on: i === index, past: i < index, 'season-start': i % 6 === 0, preview: pulling && i === previewIndex && i !== index }">
            <button type="button" :aria-current="i === index ? 'true' : undefined"
              :aria-label="`${item.name}，${item.month}月${item.day}日`" @click="pick(i)">
              <i aria-hidden="true"></i>
              <b class="font-callig">{{ item.name }}</b>
              <span class="mono">{{ item.month }}.{{ String(item.day).padStart(2, '0') }}</span>
            </button>
          </li>
        </ol>
      </div>
      <div class="chron-bar" aria-hidden="true"><span :style="{ transform: `scaleX(${barScale})` }"></span></div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { SOLAR_TERMS, termToday } from '../data/solarTerms'

const byName = Object.fromEntries(SOLAR_TERMS.map(item => [item.name, item]))

/* 按农事顺序排列：立春起，到大寒止（跨年） */
const seasons = [
  {
    key: 'spring', glyph: '春', name: '春', quarter: '立春—谷雨',
    image: '/images/seedling-bed.webp', alt: '秧田里整齐出土的嫩绿秧苗',
    caption: '春 · 秧田 / 从化田头',
    line: '春天的水比气温先暖起来。秧苗下田之后，田里的活计一天多过一天。',
    terms: ['立春', '雨水', '惊蛰', '春分', '清明', '谷雨'].map(name => byName[name])
  },
  {
    key: 'summer', glyph: '夏', name: '夏', quarter: '立夏—大暑',
    image: '/images/origin-field.webp', alt: '水田中郁绿成丛的分蘖期水稻',
    caption: '夏 · 分蘖 / 从化稻田',
    line: '日头最长的一段，稻子在攒劲。水层、光照与温度彼此配合，决定将来稻穗的数量。',
    terms: ['立夏', '小满', '芒种', '夏至', '小暑', '大暑'].map(name => byName[name])
  },
  {
    key: 'autumn', glyph: '秋', name: '秋', quarter: '立秋—霜降',
    image: '/images/paddy-sunset.webp', alt: '夕阳下已经成熟的稻穗',
    caption: '秋 · 成熟 / 晚造稻田',
    line: '稻穗开始低头，谷粒由绿转黄。农人看叶色、捏谷粒，等一个合适的收割时机。',
    terms: ['立秋', '处暑', '白露', '秋分', '寒露', '霜降'].map(name => byName[name])
  },
  {
    key: 'winter', glyph: '冬', name: '冬', quarter: '立冬—大寒',
    image: '/images/rice-jar.webp', alt: '盛放新米的陶罐',
    caption: '冬 · 入仓 / 新米归仓',
    line: '稻已归仓，田面渐空。这一年的答案装进米缸，等一碗热饭把它重新打开。',
    terms: ['立冬', '小雪', '大雪', '冬至', '小寒', '大寒'].map(name => byName[name])
  }
]
const terms = seasons.flatMap(season => season.terms)

/* 从当下的节气开卷：卷轴停在今天，读者一眼看见“此时此地” */
const todayName = termToday().current.name
const start = Math.max(0, terms.findIndex(item => item.name === todayName))

const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const index = ref(start)
const coverEl = ref(null)
const stripEl = ref(null)
const hold = ref(false)
let holdUntil = 0
let visible = false
let timer = 0
let io = null

const term = computed(() => terms[index.value])
const season = computed(() => seasons[Math.floor(index.value / 6)])
/* 换季：墨色遮罩从左侧横擦过去，露出新一季的图版 */
const wipe = () => {
  const cover = coverEl.value
  if (!cover || reduced) return
  cover.style.transition = 'none'
  cover.style.transform = 'translate3d(0,0,0)'
  void cover.offsetWidth
  requestAnimationFrame(() => {
    cover.style.transition = 'transform .92s cubic-bezier(.16, 1, .3, 1)'
    cover.style.transform = 'translate3d(101%,0,0)'
  })
}

const turn = (next) => {
  const seasonChanged = Math.floor(next / 6) !== Math.floor(index.value / 6)
  index.value = next
  if (seasonChanged) nextTick(wipe)
}

const pick = (i) => {
  turn(i)
  /* 手点之后先停一会儿，别刚看两行就被卷带走 */
  holdUntil = Date.now() + 9000
}

/* ── 拉动节气卷 ──
   按住左右拖，整条刻度带跟手位移（拉出极限后带阻尼），
   松手按拉过的距离落格；快速一拂可以越过半格直接翻页。
   跟手的位移只画在 transform 上，不改版面，所以不会引起重排。 */
const pulling = ref(false)
const pull = ref(0)          // 当前位移 px，正 = 内容右移 = 往回拉
const cellW = ref(1)
const steps = computed(() => Math.round(-pull.value / cellW.value))
const previewIndex = computed(() => ((index.value + steps.value) % 24 + 24) % 24)
const stripStyle = computed(() => ({ transform: `translate3d(${pull.value.toFixed(2)}px, 0, 0)` }))
const barScale = computed(() => {
  const at = index.value + 1 + (pulling.value ? steps.value : 0)
  return Math.max(0, Math.min(24, at)) / 24
})

const hint = computed(() => {
  if (pulling.value) {
    if (steps.value > 0) return '左拉 → 松手前进一格'
    if (steps.value < 0) return '右拉 → 松手退回一格'
    return '拖着卷走 · 松手落在最近一格'
  }
  if (reduced) return '已按系统设置停卷 · 可拖动或点击'
  return hold.value ? '卷暂歇 · 移开指针继续走' : '可拖动 / 点击 · 每四秒走一格'
})

const MAX_PULL = 1.32   // 最远能拉出 1.32 格，再多按 0.18 的系数走，像皮筋
const DRAG_SLOP = 5     // 小于这个位移算点击，不算拖动
let pointerId = null
let startX = 0
let active = false
let moved = false
let dragEndAt = 0
const samples = []

const onMove = (e) => {
  if (!active || e.pointerId !== pointerId) return
  const raw = e.clientX - startX
  if (!moved) {
    if (Math.abs(raw) < DRAG_SLOP) return
    moved = true
    pulling.value = true
  }
  if (e.cancelable) e.preventDefault()
  const limit = cellW.value * MAX_PULL
  const abs = Math.abs(raw)
  const soft = abs <= limit ? abs : limit + (abs - limit) * 0.18
  pull.value = Math.sign(raw) * soft
  samples.push({ x: e.clientX, t: performance.now() })
  if (samples.length > 8) samples.shift()
}

const onUp = (e) => {
  if (!active) return
  active = false
  detachGesture()
  pointerId = null
  const cancelled = e?.type === 'pointercancel' || e?.type === 'blur'
  const dist = pull.value
  let n = Math.round(-dist / cellW.value)

  /* 甩动：手指一拂，即使没拉满一格也让它过去 */
  const home = samples[0]
  const last = samples[samples.length - 1]
  const dt = home && last ? last.t - home.t : 0
  const speed = dt > 16 ? (last.x - home.x) / dt : 0
  if (Math.abs(dist) > cellW.value * 0.28 && Math.abs(speed) > 0.45) {
    n = speed > 0 ? Math.min(n, -1) : Math.max(n, 1)
  }

  if (!cancelled && moved && n !== 0) {
    /* 一次最多走三格，拉得再狠也别一口气跨两个季 */
    n = Math.max(-3, Math.min(3, n))
    turn(((index.value + n) % 24 + 24) % 24)
    holdUntil = Date.now() + 9000
  }
  if (moved) dragEndAt = performance.now()
  pulling.value = false
  /* 下一帧再归零，回弹的 transition 才吃得上 */
  requestAnimationFrame(() => { pull.value = 0 })
}

const attachGesture = () => {
  window.addEventListener('pointermove', onMove, { passive: false })
  window.addEventListener('pointerup', onUp)
  window.addEventListener('pointercancel', onUp)
  window.addEventListener('blur', onUp)
}
const detachGesture = () => {
  window.removeEventListener('pointermove', onMove)
  window.removeEventListener('pointerup', onUp)
  window.removeEventListener('pointercancel', onUp)
  window.removeEventListener('blur', onUp)
}

const onDown = (e) => {
  /* 760 以下刻度改成多行方块，横拉没有意义，留着正常滚动与点击 */
  if (window.innerWidth <= 760) return
  if (e.pointerType === 'mouse' && e.button !== 0) return
  const ol = stripEl.value
  if (!ol) return
  const first = ol.querySelector('li')
  const w = first ? first.getBoundingClientRect().width : ol.getBoundingClientRect().width / 24
  cellW.value = Math.max(20, w || 1)
  pointerId = e.pointerId
  startX = e.clientX
  active = true
  moved = false
  samples.length = 0
  samples.push({ x: e.clientX, t: performance.now() })
  pull.value = 0
  attachGesture()
}

/* 拖动之后紧跟的那次 click 不该再选格 */
const onClickCapture = (e) => {
  if (!moved || performance.now() - dragEndAt > 320) return
  moved = false
  e.stopPropagation()
  e.preventDefault()
}

const tick = () => {
  if (!visible || reduced) return
  if (hold.value || Date.now() < holdUntil || document.hidden) return
  turn((index.value + 1) % 24)
}

onMounted(() => {
  /* 四张图版提前入缓存，换季时才不会卡在解码上 */
  const preload = () => seasons.forEach(item => { const img = new Image(); img.src = item.image })
  if ('requestIdleCallback' in window) window.requestIdleCallback(preload, { timeout: 2200 })
  else setTimeout(preload, 900)

  if (reduced) return
  io = new IntersectionObserver(entries => {
    visible = entries.some(entry => entry.isIntersecting)
  }, { threshold: .25 })
  io.observe(document.getElementById('chronicle'))
  timer = window.setInterval(tick, 4000)
})

onBeforeUnmount(() => {
  io?.disconnect()
  window.clearInterval(timer)
  detachGesture()
})
</script>

<style scoped>
/* ── 抬头：标题在左，说明在右，压成一条，不再占两行 ── */
.chron-body { display: flex; flex-direction: column; height: 100%; justify-content: space-between; gap: clamp(16px, 2.2vh, 26px); }
.chron-top {
  display: flex; align-items: flex-end; justify-content: space-between;
  gap: clamp(20px, 3vw, 56px); flex-wrap: wrap;
}
.chron-top h2 {
  margin: 0; font-weight: 400;
  font-size: clamp(30px, 3.3vw, 48px); line-height: 1.2; letter-spacing: .04em;
  color: var(--ink-strong);
}
.chron-lede {
  margin: 0 0 4px; max-width: 330px;
  color: var(--ink-3); font-family: var(--serif); font-size: 12.5px; line-height: 1.95;
}

/* ── 主体：字 + 图版 ── */
.chron-main {
  position: relative;
  flex: 1 1 auto;
  display: grid;
  grid-template-columns: minmax(0, .92fr) minmax(0, 1.08fr);
  gap: clamp(22px, 3.4vw, 56px);
  align-items: stretch;
  min-height: 0;
}
.chron-glyph {
  position: absolute; left: -0.06em; top: 50%;
  transform: translateY(-50%);
  font-size: clamp(110px, 15vw, 210px); line-height: 1;
  color: rgba(250, 246, 234, .055);
  pointer-events: none; user-select: none;
}
.chron-copy { position: relative; display: flex; flex-direction: column; justify-content: center; gap: 10px; min-width: 0; }
.chron-meta { display: flex; flex-wrap: wrap; gap: 8px 16px; color: rgba(250, 246, 234, .55); font-size: 10px; letter-spacing: .16em; }
.chron-quarter { color: rgba(244, 201, 182, .8); }
.chron-term {
  margin: 0;
  font-size: clamp(52px, 6.2vw, 88px); line-height: 1;
  color: var(--ink-strong); letter-spacing: .1em;
}
.chron-note {
  margin: 0; max-width: 380px;
  color: var(--ink); font-family: var(--serif); font-size: 14.5px; line-height: 1.95;
}
.chron-season-line {
  margin: 4px 0 0; max-width: 380px;
  padding-top: 11px; border-top: 1px solid var(--line);
  color: rgba(250, 246, 234, .62); font-family: var(--serif); font-size: 12px; line-height: 1.9;
}

/* 图版：压一层墨色渐变，让底部题注的白字在照片上也站得住 */
.chron-plate {
  position: relative; overflow: hidden; margin: 0;
  /* 图版改成竖幅：一屏里剩下的高度由它吃掉，像一幅挂起来的画心 */
  height: 100%; min-height: 220px;
  border: 1px solid var(--line-strong);
  background: #241f17;
}
.chron-plate img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.chron-plate::after {
  content: ""; position: absolute; inset: 0; pointer-events: none;
  background: linear-gradient(180deg, rgba(23, 22, 16, 0) 46%, rgba(23, 22, 16, .86) 100%);
}
.chron-cover {
  position: absolute; inset: 0; z-index: 2;
  transform: translate3d(101%, 0, 0);
  background: linear-gradient(90deg, #17160f, #241f17 62%, #17160f);
  will-change: transform;
}
.chron-plate figcaption {
  position: absolute; left: 14px; bottom: 12px; z-index: 3;
  color: rgba(250, 246, 234, .75); font-size: 9px; letter-spacing: .16em;
}

/* 节气名换页：一行字先退后进，快出慢入，不留空帧 */
.term-enter-active { transition: opacity .24s var(--ease-out), transform .24s var(--ease-out); }
.term-leave-active { transition: opacity .14s ease, transform .14s ease; }
.term-enter-from { opacity: 0; transform: translateY(10px); }
.term-leave-to { opacity: 0; transform: translateY(-8px); }

/* ── 节气卷：二十四格排成一行，卷自己走 ── */
.chron-strip { min-width: 0; }
.chron-strip-head {
  display: flex; justify-content: space-between; gap: 16px; flex-wrap: wrap;
  padding-bottom: 8px; border-bottom: 1px solid var(--line);
  color: rgba(250, 246, 234, .46); font-size: 9px; letter-spacing: .16em;
}
.chron-strip-hint { color: rgba(250, 246, 234, .34); letter-spacing: .08em; }
/* 视窗：卷在里面被拉着走，超出部分裁掉，像从画框里抽出来 */
.chron-drag {
  position: relative;
  overflow: hidden;
  cursor: grab;
  touch-action: pan-y;
  user-select: none;
  -webkit-user-select: none;
}
/* 卷底：拉出来的那一段不是空的，底下还有一层更淡的刻度，像卷轴背面的格纸 */
.chron-drag::before {
  content: ""; position: absolute; inset: 0; z-index: 0;
  pointer-events: none; opacity: 0; transition: opacity .28s var(--ease-out);
  background-image: repeating-linear-gradient(to right,
    rgba(250, 246, 234, .085) 0 1px, transparent 1px calc(100% / 24));
}
.chron-drag.is-pulling {
  cursor: grabbing;
  /* 被拉出画框的那两端淡出去，像卷进轴里，而不是把字硬切一刀 */
  -webkit-mask-image: linear-gradient(90deg, transparent 0, #000 26px, #000 calc(100% - 26px), transparent 100%);
  mask-image: linear-gradient(90deg, transparent 0, #000 26px, #000 calc(100% - 26px), transparent 100%);
}
.chron-drag.is-pulling::before { opacity: 1; }
.chron-terms {
  position: relative; z-index: 1;
  display: grid; grid-template-columns: repeat(24, minmax(0, 1fr));
  margin: 0; padding: 0; list-style: none;
  transition: transform .24s var(--ease-out);
  will-change: transform;
}
.chron-drag.is-pulling .chron-terms { transition: none; }
.chron-terms li { border-left: 1px solid transparent; }
.chron-terms li.season-start { border-left-color: var(--line-strong); }
.chron-terms button {
  display: flex; flex-direction: column; align-items: center; gap: 4px;
  width: 100%; padding: 9px 1px 8px;
  border: 0; background: transparent; cursor: pointer;
  color: rgba(250, 246, 234, .4);
  transition: color var(--dur-base) var(--ease-out), background var(--dur-base);
}
.chron-terms i { width: 1px; height: 7px; background: currentColor; opacity: .55; transition: height var(--dur-base) var(--ease-out), background var(--dur-base); }
.chron-terms b { font-family: var(--serif); font-weight: 400; font-size: 11.5px; letter-spacing: 0; line-height: 1.2; }
.chron-terms span { font-size: 7.5px; letter-spacing: .02em; opacity: .72; }
.chron-terms li.past button { color: rgba(250, 246, 234, .68); }
.chron-terms li:hover button { color: var(--ink-strong); background: rgba(250, 246, 234, .05); }
.chron-terms li.on button { color: #f4c9b6; background: rgba(250, 246, 234, .07); }
/* 拉到一半时，即将落下的那一格先亮起来，读者知道会停在哪 */
.chron-terms li.preview button { color: rgba(250, 246, 234, .92); background: rgba(250, 246, 234, .05); }
.chron-terms li.preview i { height: 12px; background: rgba(244, 201, 182, .7); }
/* 拖动期间把原来的当前格压下去，视线只跟“将要到的那一格” */
.chron-drag.is-pulling .chron-terms li.on button { color: rgba(250, 246, 234, .6); background: none; }
.chron-drag.is-pulling .chron-terms li.on i { height: 7px; background: rgba(250, 246, 234, .5); }
.chron-terms li.on i { height: 13px; background: var(--cinnabar); }
.chron-bar { position: relative; height: 1px; margin-top: 2px; background: rgba(250, 246, 234, .14); }
.chron-bar span {
  display: block; height: 100%; transform-origin: 0 50%;
  background: linear-gradient(90deg, var(--cinnabar), var(--gold));
  transition: transform .6s var(--ease-out);
}

@media (max-width: 1100px) {
  .chron-lede { max-width: none; }
  .chron-main { grid-template-columns: minmax(0, 1fr) minmax(0, .82fr); gap: 24px; }
  .chron-plate { min-height: 260px; }
  .chron-term { font-size: clamp(44px, 7vw, 72px); }
  .chron-terms b { font-size: 10.5px; }
}
@media (max-width: 760px) {
  .chron-main { grid-template-columns: 1fr; flex: 0 0 auto; }
  .chron-plate { height: auto; aspect-ratio: 4 / 3; max-height: 34vh; }
  .chron-glyph { display: none; }
  /* 窄屏刻度折成多行，横向拉动没有意义，交回正常滚动 */
  .chron-drag { cursor: auto; touch-action: auto; }
  .drag-only { display: none; }
  .chron-terms { grid-template-columns: repeat(12, minmax(0, 1fr)); transition: none; }
  .chron-drag::before { display: none; }
  .chron-terms li:nth-child(6n + 1) { border-left-color: var(--line-strong); }
  .chron-terms li:nth-child(12n + 1) { border-left-color: transparent; }
  .chron-strip-hint { display: none; }
}
@media (max-width: 560px) {
  .chron-terms { grid-template-columns: repeat(6, minmax(0, 1fr)); }
  .chron-terms li { border-left-color: var(--line); }
  .chron-terms li:nth-child(6n + 1) { border-left-color: transparent; }
}
@media (prefers-reduced-motion: reduce) {
  .term-enter-active, .term-leave-active { transition: none; }
  .chron-bar span { transition: none; }
  /* 仍可拖动，只是松手即刻落位，不做回弹位移 */
  .chron-terms { transition: none; }
}
</style>
