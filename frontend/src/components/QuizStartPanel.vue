<template>
  <!-- 开始态（一屏）：上介绍+开始按钮，中横排五类题签，下读数与榜首一行。
       题签整齐横排、点选高亮，不再堆叠遮挡。 -->
  <section class="quiz-start" aria-labelledby="quiz-start-title">
    <div class="quiz-intro" v-gather="{ dir: 'left', fx: 'fly', delay: 60 }">
      <div class="intro-main">
        <p class="paper-kicker">十题一册 · 单选作答 · 交卷看解析</p>
        <h2 id="quiz-start-title" class="font-callig">把一碗饭里的知识，答成自己的。</h2>
        <p class="quiz-lead">题目来自品种、农事、产地、储存与米食。无需计时，可以返回修改；交卷后逐题核对答案。</p>
        <div class="quiz-start-actions">
          <button type="button" class="quiz-start-btn" :disabled="starting" @click="emit('start')">
            <span>{{ starting ? '正在抽题…' : '开始这一局' }}</span><b aria-hidden="true">↗</b>
          </button>
          <span class="mono">随机 10 题 · 约 5 分钟</span>
        </div>
      </div>
      <ol class="quiz-flow" aria-label="答题流程">
        <li v-for="(step, index) in flow" :key="step.name">
          <span class="flow-no mono">{{ String(index + 1).padStart(2, '0') }}</span>
          <div><b>{{ step.name }}</b><p>{{ step.desc }}</p></div>
        </li>
      </ol>
    </div>

    <div class="q-signs" v-gather="{ dir: 'up', fx: 'fly', delay: 140 }" role="group" aria-label="题库五类">
      <button v-for="(card, i) in deck" :key="card.name" type="button" class="qd-card"
        :class="{ active: deckTop === i }" :aria-pressed="deckTop === i"
        @click="selectCard(i)">
        <span class="qd-strip">
          <b class="mono">{{ card.no }}</b>
          <span class="qd-name font-callig">{{ card.name }}</span>
          <i class="qd-seal" aria-hidden="true">签</i>
        </span>
        <span class="qd-mark font-callig" aria-hidden="true">{{ card.mark }}</span>
        <span class="qd-line">{{ card.line }}</span>
      </button>
    </div>

    <div class="quiz-foot">
      <div class="quiz-ledger">
        <div v-for="tag in tags" :key="tag.k" class="ink-tile">
          <b class="font-display">{{ tag.v }}</b><span>{{ tag.k }}</span>
        </div>
      </div>
      <div class="quiz-rank-brief">
        <span class="mono rank-label">当前榜首</span>
        <ol v-if="rank.length">
          <li v-for="(item, index) in rank.slice(0, 3)" :key="item.userId">
            <span class="mono">{{ String(index + 1).padStart(2, '0') }}</span>
            <b>{{ item.nickname }}</b><em>{{ item.score }} 分</em>
          </li>
        </ol>
        <p v-else>榜单还空着，第一局就能留下名字。</p>
        <button type="button" class="rank-more" @click="emit('open-rank')">完整榜单 →</button>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref } from 'vue'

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
/* 题签：题册收录的五类题各一张签，横排点选高亮（仅预览，不改变随机出题） */
const deck = [
  { no: '01', name: '品种特性', mark: '种', line: '丝苗血统、株型穗形，以及一粒好米该有的样子。' },
  { no: '02', name: '种植农事', mark: '农', line: '育秧、插秧、水肥与病虫的田间管理。' },
  { no: '03', name: '产地生态', mark: '土', line: '北回归线、流溪河与晚造的光温水土。' },
  { no: '04', name: '加工储存', mark: '藏', line: '烘干、碾米、垩白，与常温下的保存。' },
  { no: '05', name: '烹饪营养', mark: '炊', line: '水米比例、火候，直链淀粉与口感的关系。' }
]
const deckTop = ref(0)
const selectCard = (i) => {
  deckTop.value = i
  emit('clear-pick-timer')
}
</script>

<style scoped>
/* 开始态一屏：介绍 / 题签横排 / 底部一行，三段紧凑排布，无堆叠无遮挡 */
.quiz-start {
  position: relative;
  display: grid;
  grid-template-rows: auto 1fr auto;
  gap: clamp(14px, 2.4vh, 26px);
  height: 100%;
  padding: 12px 0 4px;
  border-top: 1px solid var(--line);
}
.quiz-start::before,
.quiz-start::after {
  content: ""; position: absolute; top: -4px; width: 7px; height: 7px; background: var(--ink);
}
.quiz-start::before { left: 0; }
.quiz-start::after { right: 0; }

/* 上段：左标题+按钮（主角），右流程三步退后 */
.quiz-intro {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(0, .75fr);
  column-gap: clamp(28px, 4vw, 64px);
  align-items: stretch;
}
.intro-main { display: flex; flex-direction: column; justify-content: center; } .paper-kicker { color: var(--cinnabar-deep); }
.intro-main h2 {
  margin: 8px 0 8px;
  padding-bottom: 10px;
  color: var(--ink-strong);
  font-size: clamp(32px, 3.2vw, 44px);
  font-weight: 400;
  line-height: 1.15;
  letter-spacing: .03em;
  background: linear-gradient(90deg, var(--cinnabar) 0 54px, var(--gold) 54px 108px, transparent 108px)
    left bottom / 100% 3px no-repeat;
}
.quiz-lead { max-width: 520px; margin: 0; color: var(--muted); font-family: var(--serif); font-size: 12.5px; line-height: 1.8; }
.quiz-start-actions { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; margin-top: 16px; }
.quiz-start-btn {
  position: relative; isolation: isolate; overflow: hidden;
  display: inline-flex; align-items: center; justify-content: space-between; gap: 42px;
  min-width: 308px; min-height: 64px; padding: 0 24px 0 30px;
  border: 1.5px solid var(--ink); border-radius: 2px;
  background: var(--ink); color: var(--paper-warm);
  font-size: 17px; font-weight: 700; letter-spacing: .14em; cursor: pointer;
  box-shadow: 0 20px 36px -18px rgba(33, 31, 25, .8), 0 0 0 1px rgba(208, 165, 95, .35);
  transition: transform var(--dur-fast) var(--ease-out), box-shadow var(--dur-fast);
}
.quiz-start-btn::before {
  content: ""; position: absolute; inset: 0; z-index: -1;
  background: var(--cinnabar); transform: scaleY(0); transform-origin: bottom;
  transition: transform .18s var(--ease-out);
}
.quiz-start-btn::after {
  content: "启"; position: absolute; top: 8px; right: 52px;
  display: grid; place-items: center; width: 22px; height: 22px;
  border: 1.5px solid rgba(253, 250, 241, .75); border-radius: 3px;
  color: var(--paper-warm); font-family: var(--serif); font-size: 12px; font-weight: 700;
  transform: rotate(5deg); pointer-events: none;
}
.quiz-start-btn:hover { transform: translateY(-2px); box-shadow: 0 18px 32px -16px rgba(33, 31, 25, .85), 0 0 20px rgba(208, 165, 95, .4); }
.quiz-start-btn:hover::before { transform: scaleY(1); }
.quiz-start-btn:disabled { opacity: .5; cursor: wait; }
.quiz-start-btn:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.quiz-start-btn b { font-family: var(--mono); font-size: 18px; font-weight: 400; }
.quiz-start-actions > span { font-size: 10px; letter-spacing: .08em; color: var(--muted); }

.quiz-flow {
  display: grid; grid-template-rows: repeat(3, 1fr); gap: 0; margin: 0; padding: 0; list-style: none;
  border-top: 3px double var(--line-strong); border-bottom: 1px solid var(--line-strong);
}
.quiz-flow li { display: flex; gap: 12px; align-items: center; padding: 9px 4px 8px; }
.quiz-flow li + li { border-top: 1px dashed var(--line); }
.flow-no {
  flex: none; display: grid; place-items: center; width: 24px; height: 24px;
  border: 1.5px solid var(--cinnabar); border-radius: 3px;
  color: var(--cinnabar-deep); font-size: 9px; font-weight: 700;
  background: rgba(246, 222, 210, .55); transform: rotate(-3deg);
}
.quiz-flow b { color: var(--ink); font-family: var(--display); font-size: 14px; font-weight: 600; }
.quiz-flow p { margin: 2px 0 0; color: var(--muted); font-size: 11px; line-height: 1.6; }

/* 中段：五类题签横排，整齐不重叠；选中镀金边+抬起 */
.q-signs {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
  min-height: 0;
}
.qd-card {
  position: relative;
  display: flex; flex-direction: column; gap: 8px;
  height: 100%; min-height: 118px; padding: 0 14px 12px;
  overflow: hidden; text-align: left; cursor: pointer;
  border: 1px solid rgba(85, 64, 26, .45);
  border-left: 3px solid var(--gold);
  border-radius: 2px;
  background:
    repeating-radial-gradient(ellipse 150% 78% at 50% 122%, transparent 0 22px, rgba(91, 115, 83, .1) 22px 23.5px, transparent 23.5px 46px, rgba(208, 165, 95, .13) 46px 47.5px),
    linear-gradient(165deg, rgba(253, 250, 241, .98), rgba(242, 232, 210, .97));
  box-shadow: 0 12px 24px -20px rgba(33, 31, 25, .65);
  transition: transform var(--dur-fast) var(--ease-out), box-shadow var(--dur-fast), border-color var(--dur-fast);
}
.qd-card:hover { transform: translateY(-3px); box-shadow: 0 18px 30px -20px rgba(143, 106, 44, .7); }
.qd-card.active {
  border-color: var(--gold);
  box-shadow: 0 0 0 1.5px rgba(208, 165, 95, .65), 0 20px 34px -20px rgba(143, 106, 44, .8);
  transform: translateY(-3px);
}
.qd-card:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.qd-strip {
  position: relative; z-index: 1;
  display: flex; align-items: center; gap: 8px; height: 30px; flex: none;
  margin: 0 -14px; padding: 0 14px;
  border-bottom: 1px solid rgba(85, 64, 26, .28);
  background: rgba(232, 215, 180, .5);
}
.qd-strip > b { color: var(--cinnabar); font-size: 10px; font-weight: 400; letter-spacing: .08em; }
.qd-name { color: var(--ink); font-size: 16px; line-height: 1; letter-spacing: .06em; }
.qd-seal {
  margin-left: auto; display: grid; place-items: center; width: 20px; height: 20px;
  border: 1.5px solid rgba(166, 51, 31, .55); border-radius: 2px;
  color: var(--cinnabar-deep); background: rgba(246, 222, 210, .6);
  font-family: var(--serif); font-size: 11px; font-style: normal; font-weight: 700; transform: rotate(4deg);
}
.qd-card.active .qd-seal { background: var(--cinnabar); color: var(--paper-warm); }
.qd-mark {
  position: absolute; right: 6px; bottom: 2px;
  color: rgba(33, 31, 25, .07); font-size: 64px; line-height: 1; pointer-events: none;
}
.qd-line { position: relative; z-index: 1; color: var(--ink-2); font-family: var(--serif); font-size: 12px; line-height: 1.75; }

/* 下段：读数 + 榜首一行小字，不抢戏 */
.quiz-foot {
  display: flex; align-items: center; gap: clamp(20px, 3vw, 44px); flex-wrap: wrap;
  padding-top: 10px; border-top: 1px solid var(--line);
}
.quiz-ledger { display: flex; gap: 8px; }
.quiz-ledger .ink-tile {
  display: flex; align-items: baseline; gap: 6px;
  padding: 7px 14px;
}
.quiz-ledger b { color: #e3c894; font-size: 17px; font-weight: 500; line-height: 1.2; }
.quiz-ledger span { color: rgba(230, 213, 168, .85); font-size: 10px; }
.quiz-rank-brief { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; margin-left: auto; }
.rank-label { font-size: 9px; letter-spacing: .14em; color: var(--muted); }
.quiz-rank-brief ol { display: flex; gap: 18px; margin: 0; padding: 0; list-style: none; }
.quiz-rank-brief li { display: flex; align-items: baseline; gap: 6px; }
.quiz-rank-brief li > span { color: var(--cinnabar); font-size: 10px; }
.quiz-rank-brief li:first-child > span {
  color: var(--paper-warm); background: var(--cinnabar); border-radius: 2px; padding: 1px 5px;
}
.quiz-rank-brief li b { color: var(--ink-2); font-size: 12px; font-weight: 500; }
.quiz-rank-brief li em { color: var(--gold-ink); font-family: var(--mono); font-size: 11px; font-style: normal; }
.quiz-rank-brief li:first-child em { color: var(--cinnabar-deep); font-weight: 700; }
.quiz-rank-brief > p { margin: 0; color: var(--muted); font-size: 11.5px; }
.rank-more {
  min-height: 36px; padding: 0 4px; border: 0; background: transparent;
  color: var(--green-deep); font-size: 11px; font-weight: 600; cursor: pointer;
}
.rank-more:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 2px; }

/* 矮屏桌面再收一档，保一屏 */
@media (max-height: 820px) and (min-width: 981px) {
  .quiz-start { gap: 12px; }
  .intro-main h2 { font-size: clamp(28px, 2.6vw, 36px); }
  .quiz-start-btn { min-height: 56px; }
  .quiz-flow li { padding: 7px 4px 6px; }
  .qd-card { min-height: 102px; }
  .qd-line { font-size: 11.5px; line-height: 1.65; }
}

@media (max-width: 980px) {
  .quiz-intro { grid-template-columns: 1fr; gap: 14px; }
  .q-signs { grid-template-columns: repeat(3, minmax(0, 1fr)); }
  .quiz-rank-brief { margin-left: 0; }
}
@media (max-width: 700px) {
  .intro-main h2 { font-size: 30px; }
  .quiz-start-btn { min-width: 0; width: 100%; min-height: 60px; }
  .q-signs { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .qd-card { min-height: 108px; }
  .quiz-foot { gap: 12px; }
  .quiz-ledger { flex-wrap: wrap; }
}
@media (prefers-reduced-motion: reduce) {
  .qd-card, .quiz-start-btn, .quiz-start-btn::before { transition: none; }
  .qd-card:hover, .qd-card.active, .quiz-start-btn:hover { transform: none; }
}
</style>
