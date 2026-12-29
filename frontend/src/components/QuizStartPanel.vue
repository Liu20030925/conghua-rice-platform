<template>
  <!-- 开始态：左边讲规则、给出唯一主行动；右边一摞题签说明题册收了哪几类题。 -->
  <section class="quiz-start" aria-labelledby="quiz-start-title">
    <div class="quiz-intro" v-gather="{ dir: 'left', fx: 'fly', delay: 60 }">
      <p class="paper-kicker">十题一册 · 单选作答 · 交卷看解析</p>
      <h2 id="quiz-start-title" class="font-callig">把一碗饭里的知识，<br>答成自己的。</h2>
      <p class="quiz-lead">题目来自品种、农事、产地、储存与米食。无需计时，可以返回修改；交卷后逐题核对答案。</p>

      <ol class="quiz-flow" aria-label="答题流程">
        <li v-for="(step, index) in flow" :key="step.name">
          <span class="flow-no mono">{{ String(index + 1).padStart(2, '0') }}</span>
          <div><b>{{ step.name }}</b><p>{{ step.desc }}</p></div>
        </li>
      </ol>

      <div class="quiz-start-actions">
        <button type="button" class="quiz-start-btn" :disabled="starting" @click="emit('start')">
          <span>{{ starting ? '正在抽题…' : '开始这一局' }}</span><b aria-hidden="true">↗</b>
        </button>
        <span class="mono">随机 10 题 · 约 5 分钟</span>
      </div>
    </div>

    <aside class="quiz-side" v-gather="{ dir: 'right', fx: 'fly', delay: 140 }">
      <!-- 题签堆叠：题册收录的五类题各一张签。最前一张可以拖走（或点左右箭头），
           后面四张依次补位——像从签筒里一张张抽题。 -->
      <div class="q-deck">
        <div class="qd-stage">
          <button v-for="(card, i) in deck" :key="card.name" type="button" class="qd-card"
            :class="{ leaving: leaving === i, entering: entering === i, dragging: dragging === i }"
            :data-d="leaving === i ? 0 : depthOf(i)"
            :style="dragging === i ? { '--dx': dragX + 'px', '--rot': (dragX / 40) + 'deg' } : null"
            :tabindex="depthOf(i) === 0 ? 0 : -1" :aria-hidden="depthOf(i) !== 0"
            @pointerdown="deckDown($event, i)" @pointermove="deckMove" @pointerup="deckUp"
            @pointercancel="deckUp" @click="deckClick"
            @keydown.left.prevent="nextCard" @keydown.right.prevent="prevCard">
            <span class="qd-strip">
              <b class="mono">{{ card.no }}</b>
              <span class="qd-name font-callig">{{ card.name }}</span>
              <i class="qd-seal" aria-hidden="true">签</i>
            </span>
            <span class="qd-mark font-callig" aria-hidden="true">{{ card.mark }}</span>
            <p class="qd-line">{{ card.line }}</p>
            <span class="qd-foot mono">题库范围 · 第 {{ card.no }} 类</span>
          </button>
        </div>
        <div class="qd-bar">
          <button type="button" class="qd-arrow" @click="prevCard" aria-label="上一张题签">←</button>
          <span class="qd-pager mono" aria-live="polite">{{ pad(deckTop + 1) }} / {{ pad(deck.length) }}</span>
          <button type="button" class="qd-arrow" @click="nextCard" aria-label="下一张题签">→</button>
        </div>
      </div>
      <div class="quiz-ledger">
        <div v-for="tag in tags" :key="tag.k" class="ink-tile">
          <i class="ear-ico" aria-hidden="true"><svg viewBox="0 0 14 20"><path class="s" d="M7 1C6.4 7 6 13 5 19" /><ellipse class="g" cx="4.6" cy="4" rx="1.8" ry="3.4" transform="rotate(-22 4.6 4)" /><ellipse class="g" cx="8.6" cy="3" rx="1.8" ry="3.4" transform="rotate(16 8.6 3)" /><ellipse class="g" cx="4.2" cy="9" rx="1.8" ry="3.4" transform="rotate(-20 4.2 9)" /><ellipse class="g" cx="8.2" cy="8" rx="1.8" ry="3.4" transform="rotate(14 8.2 8)" /></svg></i>
          <b class="font-display">{{ tag.v }}</b><span>{{ tag.k }}</span>
        </div>
      </div>
      <div class="quiz-rank-brief corner-marks">
        <div class="rank-brief-head"><span class="mono">当前榜首</span><button type="button" @click="emit('open-rank')">完整榜单 →</button></div>
        <ol v-if="rank.length">
          <li v-for="(item, index) in rank.slice(0, 3)" :key="item.userId">
            <span class="mono">{{ String(index + 1).padStart(2, '0') }}</span>
            <b>{{ item.nickname }}</b><em>{{ item.score }} 分</em>
          </li>
        </ol>
        <p v-else>榜单还空着，第一局就能留下名字。</p>
      </div>
    </aside>
  </section>
</template>

<script setup>
import { onBeforeUnmount, ref } from 'vue'

defineProps({
  starting: { type: Boolean, default: false },
  isAdmin: { type: Boolean, default: false },
  tags: { type: Array, default: () => [] },
  rank: { type: Array, default: () => [] }
})
const emit = defineEmits(['start', 'open-rank', 'clear-pick-timer'])

const flow = [
  { name: '抽题', desc: '从题库随机抽取 10 道，每册组合不同。' },
  { name: '作答', desc: '每题单选，可返回检查，不计时。' },
  { name: '复盘', desc: '交卷查看正确答案与逐题解析。' }
]
/* 题签堆叠：每类题一张签，一个字做押角的「题眼」 */
const deck = [
  { no: '01', name: '品种特性', mark: '种', line: '丝苗血统、株型穗形，以及一粒好米该有的样子。' },
  { no: '02', name: '种植农事', mark: '农', line: '育秧、插秧、水肥与病虫的田间管理。' },
  { no: '03', name: '产地生态', mark: '土', line: '北回归线、流溪河与晚造的光温水土。' },
  { no: '04', name: '加工储存', mark: '藏', line: '烘干、碾米、垩白，与常温下的保存。' },
  { no: '05', name: '烹饪营养', mark: '炊', line: '水米比例、火候，直链淀粉与口感的关系。' }
]
const deckTop = ref(0)
const leaving = ref(null)
const entering = ref(null)
const dragging = ref(null)
const dragX = ref(0)
let swapTimer = 0
let enterFrame = 0
let dragStartX = 0
let dragMoved = false
const pad = (n) => String(n).padStart(2, '0')
/* 每张签离最前一张的「深度」：0 在最前，越大越靠后 */
const depthOf = (i) => (i - deckTop.value + deck.length) % deck.length

/* 抽走最前一张：它向左飞出，其余依次补位；飞出那张排到队尾 */
const nextCard = () => {
  if (leaving.value !== null || entering.value !== null) return
  emit('clear-pick-timer')
  clearTimeout(swapTimer)
  leaving.value = deckTop.value
  swapTimer = setTimeout(() => {
    deckTop.value = (deckTop.value + 1) % deck.length
    leaving.value = null
  }, 280)
}
/* 倒回一张：队尾那张直接回到最前，从左侧飞入 */
const prevCard = () => {
  if (leaving.value !== null || entering.value !== null) return
  clearTimeout(swapTimer)
  const target = (deckTop.value - 1 + deck.length) % deck.length
  entering.value = target
  deckTop.value = target
  cancelAnimationFrame(enterFrame)
  enterFrame = requestAnimationFrame(() => { entering.value = null })
}
/* 拖动换签：横向拖过 56px 松手即换；没拖够弹回原位 */
const deckDown = (event, i) => {
  if (depthOf(i) !== 0 || leaving.value !== null || entering.value !== null) return
  if (event.button && event.button !== 0) return
  dragging.value = i
  dragMoved = false
  dragStartX = event.clientX
  event.currentTarget.setPointerCapture(event.pointerId)
}
const deckMove = (event) => {
  if (dragging.value === null) return
  dragX.value = event.clientX - dragStartX
  if (Math.abs(dragX.value) > 5) dragMoved = true
}
const deckUp = () => {
  if (dragging.value === null) return
  const dx = dragX.value
  dragging.value = null
  dragX.value = 0
  if (dx < -56) nextCard()
  else if (dx > 56) prevCard()
}
/* 点一下最前一张 = 抽走；拖过的那一下不算点击 */
const deckClick = () => {
  if (dragMoved) { dragMoved = false; return }
  nextCard()
}

onBeforeUnmount(() => {
  clearTimeout(swapTimer)
  cancelAnimationFrame(enterFrame)
})
</script>

<style scoped>
/* ---------- 开始态：非对称卷首，规则与行动先于装饰 ---------- */
/* 尺寸只有这一套：矮屏由 v-fit 整体等比缩小，不再按视口高度逐项去挤 */
.quiz-start {
  position: relative;
  flex: 1;
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(300px, .85fr);
  gap: clamp(32px, 5vw, 76px);
  align-items: center;
  padding: 14px 0 6px;
  border-top: 1px solid var(--line);
}
.quiz-start::before,
.quiz-start::after {
  content: "";
  position: absolute;
  top: -4px;
  width: 7px;
  height: 7px;
  background: var(--ink);
}
.quiz-start::before { left: 0; }
.quiz-start::after { right: 0; }
.quiz-intro { max-width: 720px; }
.quiz-intro h2 {
  margin: 12px 0 10px;
  color: var(--ink-strong);
  font-size: clamp(32px, 3.3vw, 46px);
  font-weight: 400;
  line-height: 1.14;
  letter-spacing: .03em;
}
.quiz-lead { max-width: 590px; margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 13.5px; line-height: 1.9; }
.quiz-flow { display: grid; grid-template-columns: repeat(3, 1fr); gap: 0; margin: 16px 0 0; padding: 0; list-style: none; border-block: 1px solid var(--line); }
.quiz-flow li { display: flex; gap: 12px; min-height: 76px; padding: 12px 16px 10px 0; }
.quiz-flow li + li { padding-left: 16px; border-left: 1px solid var(--line); }
.flow-no { flex: none; padding-top: 3px; color: var(--cinnabar); font-size: 10px; }
.quiz-flow b { color: var(--ink); font-family: var(--display); font-size: 17px; font-weight: 600; }
.quiz-flow p { margin: 5px 0 0; color: var(--muted); font-size: 12px; line-height: 1.7; }
.quiz-start-actions { display: flex; align-items: center; gap: 20px; flex-wrap: wrap; margin-top: 14px; }
.quiz-start-btn {
  position: relative;
  isolation: isolate;
  overflow: hidden;
  display: inline-flex;
  align-items: center;
  justify-content: space-between;
  gap: 42px;
  min-width: 218px;
  min-height: 54px;
  padding: 0 20px 0 24px;
  border: 1px solid var(--ink);
  border-radius: 2px;
  background: var(--paper-warm);
  color: var(--ink);
  font-size: 14px;
  letter-spacing: .1em;
  cursor: pointer;
}
.quiz-start-btn::before { content: ""; position: absolute; inset: 0; z-index: -1; background: var(--ink); transform: scaleY(0); transform-origin: bottom; transition: transform .18s var(--ease-out); }
.quiz-start-btn:hover { color: var(--paper-warm); }
.quiz-start-btn:hover::before { transform: scaleY(1); }
.quiz-start-btn:disabled { opacity: .5; cursor: wait; }
.quiz-start-btn b { font-family: var(--mono); font-size: 18px; font-weight: 400; }
.quiz-start-actions > span { font-size: 10px; letter-spacing: .08em; }

/* ---------- 右栏：题签堆叠 ---------- */
/* 五张签叠成一摞：最前一张完整可读，后面四张只露出顶上的题号与类名，
   一张比一张小、一张比一张淡——抽走一张，其余依次往前补位。 */
.quiz-side { position: relative; align-self: center; }
/* 签堆是这一页的主视觉：不参与 flex 收缩，页面变矮时由 v-fit 整体缩，而不是把签压扁 */
.q-deck { flex: none; }
.qd-stage { position: relative; height: 246px; margin: 0 14px; }
.qd-card {
  --dx: 0px;
  --rot: 0deg;
  position: absolute;
  left: 0; right: 0; top: 86px; bottom: 14px;
  display: flex; flex-direction: column; padding: 0 18px 14px;
  overflow: hidden;
  text-align: left; cursor: grab;
  border: 1px solid rgba(85, 64, 26, .5);
  background:
    repeating-linear-gradient(180deg, transparent 0 27px, rgba(33, 31, 25, .045) 27px 28px),
    linear-gradient(165deg, rgba(253, 250, 241, .98), rgba(242, 232, 210, .97));
  box-shadow: 0 18px 36px -26px rgba(33, 31, 25, .7);
  transition: transform .24s var(--ease-out), opacity .2s ease, box-shadow .18s ease;
  transform: translate3d(0, 0, 0) rotate(var(--rot));
  will-change: transform;
}
/* 每往后一张，顶边比前一张高出约 25px——正好露出一条题号 + 类名 */
.qd-card[data-d="1"] { transform: translate3d(16px, -34px, 0) rotate(4deg) scale(.95); opacity: .9; z-index: 4; box-shadow: 0 12px 26px -22px rgba(33, 31, 25, .6); }
.qd-card[data-d="2"] { transform: translate3d(-20px, -64px, 0) rotate(-6deg) scale(.9); opacity: .76; z-index: 3; }
.qd-card[data-d="3"] { transform: translate3d(22px, -94px, 0) rotate(7deg) scale(.85); opacity: .62; z-index: 2; }
.qd-card[data-d="4"] { transform: translate3d(-14px, -124px, 0) rotate(-4deg) scale(.8); opacity: .48; z-index: 1; }
.qd-card[data-d="0"] { z-index: 5; }
.qd-card[data-d="0"]:hover { box-shadow: 0 26px 44px -26px rgba(33, 31, 25, .75); }
/* 抽走：向左上飞出并淡出，随后排到队尾淡回来 */
.qd-card.leaving { transform: translate3d(-150%, -12%, 0) rotate(-18deg) scale(1.02); opacity: 0; transition: transform .3s cubic-bezier(.4, 0, .7, .2), opacity .22s ease; pointer-events: none; }
/* 倒回：队尾那张先瞬移到左侧画外，下一帧再飞回最前 */
.qd-card.entering { transform: translate3d(-150%, -12%, 0) rotate(-18deg); opacity: 0; transition: none; }
.qd-card:not([data-d="0"]) { pointer-events: none; }
/* 拖动中：跟手，不做过渡 */
.qd-card.dragging { transition: none; cursor: grabbing; transform: translate3d(var(--dx), 0, 0) rotate(var(--rot)); }
.qd-strip {
  display: flex; align-items: center; gap: 10px; height: 26px; flex: none;
  margin: 0 -18px; padding: 0 18px;
  border-bottom: 1px solid rgba(85, 64, 26, .28);
  background: rgba(232, 215, 180, .5);
}
.qd-strip > b { color: var(--cinnabar); font-size: 10px; font-weight: 400; letter-spacing: .08em; }
.qd-name { color: var(--ink); font-size: 15px; line-height: 1; letter-spacing: .06em; }
.qd-seal {
  margin-left: auto; display: grid; place-items: center; width: 18px; height: 18px;
  border: 1px solid rgba(166, 51, 31, .55); border-radius: 2px; color: var(--cinnabar);
  font-family: var(--serif); font-size: 11px; font-style: normal; font-weight: 700; transform: rotate(4deg);
}
.qd-mark {
  position: absolute; right: 10px; bottom: 30px;
  color: rgba(33, 31, 25, .07); font-size: 92px; line-height: 1; pointer-events: none;
}
.qd-line { position: relative; max-width: 82%; margin: 22px 0 0; color: var(--ink-2); font-family: var(--serif); font-size: 13px; line-height: 1.8; }
.qd-foot { position: relative; margin-top: auto; color: var(--muted); font-size: 9px; letter-spacing: .1em; }
.qd-bar { display: flex; align-items: center; justify-content: center; gap: 10px; margin-top: 6px; }
.qd-arrow {
  display: grid; place-items: center; width: 34px; height: 34px;
  border: 1px solid var(--line-strong); border-radius: 2px; background: transparent; color: var(--ink-2);
  font-family: var(--mono); font-size: 13px; cursor: pointer;
  transition: background var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast);
}
.qd-arrow:hover { background: var(--ink); border-color: var(--ink); color: var(--paper-warm); }
.qd-arrow:focus-visible, .qd-card:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.qd-pager {
  min-width: 76px; padding: 4px 10px; text-align: center;
  border: 1px solid var(--line); border-radius: 999px; background: rgba(250, 246, 234, .7);
  color: var(--ink-2); font-size: 10.5px; letter-spacing: .1em;
}
.quiz-ledger { flex: none; display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; margin: 8px 0 0; }
.quiz-ledger > div { padding: 10px 6px 8px; text-align: center; display: grid; justify-items: center; gap: 2px; }
.quiz-ledger > div + div { border-left: 0; }
.quiz-ledger .ear-ico { color: #e3c894; opacity: .85; }
.quiz-ledger b { display: block; color: #e3c894; font-size: 24px; font-weight: 500; line-height: 1.2; }
.quiz-ledger span { color: rgba(230, 213, 168, .8); font-size: 10.5px; }
.quiz-rank-brief { flex: none; margin-top: 10px; padding: 10px 12px; border: 1px solid var(--line); background: rgba(250, 246, 234, .6); }
.rank-brief-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding-bottom: 8px; border-bottom: 1px solid var(--line); }
.rank-brief-head > span { font-size: 9px; letter-spacing: .14em; }
.rank-brief-head button { min-height: 32px; border: 0; background: transparent; color: var(--green-deep); font-size: 11px; cursor: pointer; }
.quiz-rank-brief ol { margin: 0; padding: 0; list-style: none; }
.quiz-rank-brief li { display: grid; grid-template-columns: 30px 1fr auto; align-items: center; min-height: 34px; border-bottom: 1px dashed var(--line); }
.quiz-rank-brief li > span { color: var(--cinnabar); font-size: 10px; }
.quiz-rank-brief li b { overflow: hidden; color: var(--ink-2); font-size: 12px; font-weight: 500; text-overflow: ellipsis; white-space: nowrap; }
.quiz-rank-brief li em { color: var(--gold-ink); font-family: var(--mono); font-size: 11px; font-style: normal; }
.quiz-rank-brief > p { color: var(--muted); font-size: 12px; }

/* ---------- 一屏：整页由 v-fit 等比缩放，这里只决定「谁吃掉剩余高度」 ---------- */
.quiz-start { min-height: 0; }

@media (max-width: 980px) {
  .quiz-start { grid-template-columns: 1fr; min-height: 0; }
  /* 窄一档：签堆占左，读数与榜首靠右 */
  .quiz-side { display: grid; grid-template-columns: minmax(250px, .9fr) 1fr; gap: 16px 20px; align-items: start; }
  .q-deck { grid-row: 1 / 3; }
  .quiz-ledger, .quiz-rank-brief { grid-column: 2; margin-top: 0; }
  .quiz-ledger { grid-row: 1; }
  .quiz-rank-brief { grid-row: 2; }
}
@media (max-width: 700px) {
  .quiz-intro h2 { font-size: 34px; }
  .quiz-flow { grid-template-columns: 1fr; }
  .quiz-flow li { min-height: 0; padding: 13px 0; }
  .quiz-flow li + li { padding-left: 0; border-top: 1px dashed var(--line); border-left: 0; }
  .quiz-side { display: block; }
  .qd-stage { height: 300px; margin: 0 6px; }
  .qd-card { top: 104px; }
  .quiz-ledger { margin-top: 20px; }
  .quiz-rank-brief { margin-top: 18px; padding-top: 0; }
}
@media (prefers-reduced-motion: reduce) {
  .qd-card { transition: none; }
  .qd-card.leaving { transition: none; }
  .quiz-start-btn::before { transition: none; }
}

/* ============================================================
   试田试炼场 · 开卷仪式：朱砂落款、界栏、启印、签牌
   ============================================================ */
.quiz-intro .paper-kicker { color: var(--cinnabar-deep); }
.quiz-intro h2 {
  padding-bottom: 14px;
  background: linear-gradient(90deg, var(--cinnabar) 0 54px, var(--gold) 54px 108px, transparent 108px)
    left bottom / 100% 3px no-repeat;
}
/* 流程三步：卷轴界栏（双线）+ 朱砂步号印 */
.quiz-flow { border-top: 3px double var(--line-strong); border-bottom: 1px solid var(--line-strong); }
.flow-no {
  display: grid; place-items: center; width: 26px; height: 26px; padding-top: 0;
  border: 1.5px solid var(--cinnabar); border-radius: 3px;
  color: var(--cinnabar-deep); font-weight: 700; transform: rotate(-3deg);
  background: rgba(246, 222, 210, .55);
}
/* 开始按钮：右上角一枚「启」印，悬停浸墨时印转纸色 */
.quiz-start-btn { border-width: 1.5px; box-shadow: 0 14px 28px -20px rgba(33, 31, 25, .75); }
.quiz-start-btn::after {
  content: "启"; position: absolute; top: 6px; right: 44px;
  display: grid; place-items: center; width: 22px; height: 22px;
  border: 1.5px solid var(--cinnabar); border-radius: 3px;
  color: var(--cinnabar-deep); font-family: var(--serif); font-size: 12px; font-weight: 700;
  transform: rotate(5deg); pointer-events: none;
}
.quiz-start-btn:hover::after { border-color: rgba(253, 250, 241, .8); color: var(--paper-warm); }
.quiz-start-btn:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.quiz-start-actions > span { color: var(--muted); }

/* 题签：签牌左沿稻金线 + 更实的朱砂签印；最前一张悬停微抬 */
.qd-card { border-left: 3px solid var(--gold); }
.qd-seal { width: 22px; height: 22px; border-width: 1.5px; color: var(--cinnabar-deep); background: rgba(246, 222, 210, .6); }
.qd-card[data-d="0"]:hover:not(.dragging):not(.leaving) { transform: translate3d(0, -3px, 0) rotate(var(--rot)); }
.qd-arrow { width: 44px; height: 44px; }
.qd-pager { color: var(--ink-2); border-color: var(--line-strong); }

/* 榜首牌：稻金双界栏，榜首分数落朱砂 */
.quiz-rank-brief { border-top: 3px double var(--gold); background: var(--paper-warm); }
.rank-brief-head button { min-height: 44px; padding: 0 6px; color: var(--green-deep); font-weight: 600; }
.rank-brief-head button:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 2px; }
.quiz-rank-brief li:first-child em { color: var(--cinnabar-deep); font-weight: 700; }
.quiz-rank-brief li:first-child > span { color: var(--paper-warm); background: var(--cinnabar); border-radius: 2px; text-align: center; width: 22px; padding: 2px 0; }

@media (prefers-reduced-motion: reduce) {
  .qd-arrow, .rank-brief-head button { transition: none; }
}
</style>
