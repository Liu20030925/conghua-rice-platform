<template>
  <!-- 作答态：左题号轨道，右当前题。所有题号都可直接到达，也能返回修改。 -->
  <section class="quiz-workspace" aria-label="答题区">
    <aside class="question-rail" v-gather="{ dir: 'left', fx: 'fly' }">
      <div class="rail-heading">
        <span class="paper-kicker">本册进度</span>
        <strong><b>{{ answeredCount }}</b> / {{ questions.length }}</strong>
        <span>已作答</span>
      </div>
      <div class="answer-meter" aria-hidden="true"><i ref="meterEl"></i></div>
      <nav class="question-index" aria-label="跳转到题目">
        <button v-for="(question, index) in questions" :key="question.id" type="button"
          :class="{ current: current === index, answered: !!answers[question.id] }"
          :aria-current="current === index ? 'step' : undefined"
          :aria-label="`第 ${index + 1} 题${answers[question.id] ? '，已作答' : '，未作答'}`"
          @click="emit('go-to', index)">
          <span>{{ String(index + 1).padStart(2, '0') }}</span><i aria-hidden="true"></i>
        </button>
      </nav>
      <p class="rail-note">选择后自动前往下一题；点左侧题号可随时返回。</p>
    </aside>

    <article class="question-sheet" v-gather="{ dir: 'right', fx: 'fly', delay: 80 }">
      <svg class="sheet-ear" viewBox="0 0 60 150" aria-hidden="true">
        <path d="M30 0v26" class="string" />
        <path d="M30 26C28 62 26 96 22 132" class="stem" />
        <g class="grains">
          <ellipse cx="20" cy="44" rx="5" ry="11" transform="rotate(-22 20 44)" />
          <ellipse cx="34" cy="36" rx="5" ry="11" transform="rotate(14 34 36)" />
          <ellipse cx="18" cy="68" rx="5" ry="11" transform="rotate(-26 18 68)" />
          <ellipse cx="32" cy="60" rx="5" ry="11" transform="rotate(12 32 60)" />
          <ellipse cx="17" cy="92" rx="5" ry="11" transform="rotate(-24 17 92)" />
        </g>
      </svg>
      <header class="question-meta">
        <span class="mono">FIELD QUIZ / SINGLE CHOICE</span>
        <span>第 {{ current + 1 }} 题，共 {{ questions.length }} 题</span>
      </header>
      <transition :css="false" mode="out-in" @enter="onQEnter" @leave="onQLeave">
        <div ref="questionBodyEl" class="question-body" :key="questions[current].id">
          <span class="question-number font-display" aria-hidden="true">{{ String(current + 1).padStart(2, '0') }}</span>
          <p class="question-label mono">单项选择</p>
          <h2>{{ questions[current].stem }}</h2>
          <div class="answer-options" role="group" :aria-label="`第 ${current + 1} 题选项`">
            <button v-for="(option, index) in questions[current].options" :key="index" type="button"
              class="answer-option" :class="{ selected: answers[questions[current].id] === extractLetter(option) }"
              :aria-pressed="answers[questions[current].id] === extractLetter(option)"
              @click="choose(questions[current].id, extractLetter(option))">
              <span class="option-letter font-display">{{ extractLetter(option) }}</span>
              <span class="option-text">{{ optionText(option) }}</span>
              <span class="answer-seal" aria-hidden="true">答</span>
            </button>
          </div>
        </div>
      </transition>
      <footer class="question-actions">
        <button type="button" class="nav-button" :disabled="current === 0" @click="emit('go-to', current - 1)">← 上一题</button>
        <span class="mono">{{ answeredCount === questions.length ? '本册已答完，可以交卷' : `还有 ${questions.length - answeredCount} 题未答` }}</span>
        <button v-if="current < questions.length - 1" type="button" class="nav-button next" @click="emit('go-to', current + 1)">下一题 →</button>
        <button v-else type="button" class="nav-button submit" :disabled="submitting" @click="emit('submit')">{{ submitting ? '正在判分…' : '交卷并看解析 ↗' }}</button>
      </footer>
    </article>
  </section>
</template>

<script setup>
import { nextTick, ref, watch } from 'vue'
import gsap from 'gsap'

const props = defineProps({
  questions: { type: Array, default: () => [] },
  answers: { type: Object, default: () => ({}) },
  current: { type: Number, default: 0 },
  answeredCount: { type: Number, default: 0 },
  submitting: { type: Boolean, default: false }
})
const emit = defineEmits(['choose', 'go-to', 'submit'])

const extractLetter = (option) => option.split('.')[0]
const optionText = (option) => option.slice(option.indexOf('.') + 1).trim()
const meterEl = ref(null)
const questionBodyEl = ref(null)
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches

/* 选中后盖「答」印：父级先写入答案，这里等渲染后播印章动画 */
const choose = (questionId, letter) => {
  emit('choose', questionId, letter)
  nextTick(() => {
    const seal = questionBodyEl.value?.querySelector('.answer-option.selected .answer-seal')
    if (!seal) return
    if (reduced) gsap.set(seal, { autoAlpha: 1, scale: 1, rotation: 0 })
    else gsap.fromTo(seal, { scale: 1.9, rotation: -10, autoAlpha: 0 }, { scale: 1, rotation: 0, autoAlpha: 1, duration: 0.34, ease: 'back.out(2)' })
  })
}

/* 换题翻卡：GSAP 时间轴做轻微 3D 翻入 + 选项依次浮现（:css="false" 关闭 CSS，避免双引擎） */
const onQEnter = (el, done) => {
  if (reduced) {
    gsap.set(el, { autoAlpha: 1 })
    const pre = el.querySelector('.answer-option.selected .answer-seal')
    if (pre) gsap.set(pre, { autoAlpha: 1, scale: 1, rotation: 0 })
    done()
    return
  }
  gsap.fromTo(el, { autoAlpha: 0, rotateX: 7, y: 16, transformOrigin: '50% 100%' }, { autoAlpha: 1, rotateX: 0, y: 0, duration: 0.42, ease: 'expo.out', onComplete: done })
  gsap.fromTo(el.querySelectorAll('.answer-option'), { autoAlpha: 0, y: 12 }, { autoAlpha: 1, y: 0, duration: 0.3, ease: 'expo.out', stagger: 0.05, delay: 0.08 })
  const pre = el.querySelector('.answer-option.selected .answer-seal')
  if (pre) gsap.set(pre, { autoAlpha: 1, scale: 1, rotation: 0 })
}
const onQLeave = (el, done) => {
  if (reduced) { gsap.set(el, { autoAlpha: 0 }); done(); return }
  gsap.to(el, { autoAlpha: 0, y: -12, duration: 0.16, ease: 'power2.in', onComplete: done })
}

/* 进度条：scaleX 走 GPU，不用 width 重排 */
watch(() => props.answeredCount, (n) => {
  if (!meterEl.value) return
  const to = { scaleX: n / props.questions.length }
  if (reduced) gsap.set(meterEl.value, to)
  else gsap.to(meterEl.value, { ...to, duration: 0.4, ease: 'expo.out' })
})
</script>

<style scoped>
/* ---------- 作答态：题册轨道 + 当前题纸面 ---------- */
.quiz-workspace { display: grid; grid-template-columns: 210px minmax(0, 1fr); min-height: 590px; border-block: 1px solid var(--line-strong); background: rgba(250, 246, 234, .66); box-shadow: var(--shadow-soft); }
.question-rail { display: flex; flex-direction: column; padding: 26px 24px; border-right: 1px solid var(--line); background: rgba(235, 226, 205, .4); }
.rail-heading { display: flex; flex-direction: column; align-items: flex-start; }
.rail-heading strong { margin-top: 18px; color: var(--ink); font-family: var(--mono); font-size: 18px; font-weight: 400; }
.rail-heading strong b { color: var(--cinnabar-deep); font-family: var(--display); font-size: 42px; font-weight: 500; }
.rail-heading > span:last-child { color: var(--muted); font-size: 11px; }
.answer-meter { height: 2px; margin: 16px 0 20px; background: var(--line); }
.answer-meter i { display: block; height: 100%; background: var(--cinnabar); transform: scaleX(0); transform-origin: 0 50%; will-change: transform; }
.question-index { display: grid; grid-template-columns: repeat(2, 1fr); gap: 7px; }
.question-index button { display: flex; align-items: center; justify-content: space-between; min-height: 44px; padding: 0 12px; border: 1px solid var(--line); background: rgba(253, 250, 241, .58); color: var(--muted); font-family: var(--mono); font-size: 12px; cursor: pointer; }
.question-index button i { width: 5px; height: 5px; border: 1px solid var(--line-strong); border-radius: 50%; }
.question-index button.answered { color: var(--green-deep); border-color: rgba(91, 115, 83, .38); }
.question-index button.answered i { border-color: var(--green); background: var(--green); }
.question-index button.current { border-color: var(--ink); background: var(--ink); color: var(--paper-warm); }
.question-index button.current i { border-color: var(--paper-warm); background: var(--cinnabar); }
.rail-note { margin: auto 0 0; padding-top: 22px; color: var(--muted); font-size: 10.5px; line-height: 1.8; }
.question-sheet { position: relative; display: flex; flex-direction: column; min-width: 0; padding: 26px clamp(26px, 4vw, 58px) 22px; background: rgba(253, 250, 241, .84); perspective: 900px; }
/* 主题元素：答纸押角干稻穗 */
.sheet-ear { position: absolute; top: 12px; right: 16px; width: 38px; height: 96px; opacity: .7; pointer-events: none; transform: rotate(5deg); }
.sheet-ear .string { stroke: var(--line-strong); stroke-width: 1.4; fill: none; }
.sheet-ear .stem { stroke: var(--green-deep); stroke-width: 1.6; fill: none; }
.sheet-ear .grains ellipse { fill: rgba(143, 106, 44, .3); stroke: rgba(85, 64, 26, .45); stroke-width: .8; }

.quiz-workspace { flex: 1; min-height: 520px; }
.question-sheet { padding-top: 18px; }
.question-meta { display: flex; justify-content: space-between; gap: 16px; padding-bottom: 14px; border-bottom: 1px solid var(--line); color: var(--muted); font-size: 10px; }
.question-meta .mono { font-size: 9px; letter-spacing: .12em; }
.question-body { position: relative; flex: 1; padding: clamp(30px, 5vh, 54px) 0 24px; }
.question-number { position: absolute; top: 18px; right: 0; color: rgba(33, 31, 25, .055); font-size: clamp(100px, 13vw, 170px); line-height: 1; pointer-events: none; }
.question-label { position: relative; margin: 0 0 12px; color: var(--cinnabar-deep); font-size: 9px; letter-spacing: .18em; }
.question-body h2 { position: relative; max-width: 760px; margin: 0 0 28px; color: var(--ink); font-family: var(--serif); font-size: clamp(20px, 2vw, 26px); font-weight: 600; line-height: 1.7; }
.answer-options { position: relative; display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.answer-option { display: grid; grid-template-columns: 36px minmax(0, 1fr) 30px; align-items: center; gap: 12px; min-height: 66px; padding: 10px 14px; border: 1px solid var(--line); border-radius: 2px; background: rgba(250, 246, 234, .5); color: var(--ink-2); text-align: left; cursor: pointer; }
.option-letter { display: grid; place-items: center; width: 34px; height: 34px; border: 1px solid var(--line-strong); color: var(--ink); font-size: 16px; }
.option-text { font-family: var(--serif); font-size: 13.5px; line-height: 1.7; }
.answer-seal {
  justify-self: center; align-self: center;
  width: 26px; height: 26px;
  display: grid; place-items: center;
  border: 1.5px solid var(--cinnabar);
  border-radius: 3px;
  color: var(--cinnabar-deep);
  font-family: var(--serif); font-size: 13px; font-weight: 700;
  opacity: 0;
  box-shadow: inset 0 0 0 1px rgba(250, 246, 234, .7);
}
.answer-option:hover { border-color: var(--green); background: var(--green-soft); transform: translateY(-1px); }
.answer-option.selected { border-color: var(--green-deep); background: var(--green-soft); box-shadow: inset 3px 0 0 var(--green-deep); }
.answer-option.selected .option-letter { border-color: var(--green-deep); background: var(--green-deep); color: var(--paper-warm); }
.question-actions { display: grid; grid-template-columns: auto 1fr auto; align-items: center; gap: 16px; padding-top: 18px; border-top: 1px solid var(--line); }
.question-actions > span { font-size: 9.5px; text-align: center; }
.nav-button { min-height: 46px; padding: 0 18px; border: 1px solid var(--line-strong); background: transparent; color: var(--ink); font-size: 12px; cursor: pointer; }
.nav-button:hover:not(:disabled) { border-color: var(--ink); background: var(--ink); color: var(--paper-warm); }
.nav-button:disabled { opacity: .35; cursor: not-allowed; }
.nav-button.submit { border-color: var(--cinnabar-deep); background: var(--cinnabar); color: var(--paper-warm); }
.nav-button.submit:hover:not(:disabled) { border-color: var(--cinnabar-deep); background: var(--cinnabar-deep); }

@media (max-width: 980px) {
  .quiz-workspace { grid-template-columns: 170px minmax(0, 1fr); }
  .answer-options { grid-template-columns: 1fr; }
}
@media (max-width: 700px) {
  .quiz-workspace { display: block; min-height: 0; }
  .question-rail { padding: 16px; border-right: 0; border-bottom: 1px solid var(--line); }
  .rail-heading { display: grid; grid-template-columns: 1fr auto; align-items: end; }
  .rail-heading .paper-kicker { grid-column: 1 / -1; }
  .rail-heading strong { margin-top: 8px; }
  .rail-heading strong b { font-size: 30px; }
  .answer-meter { margin: 10px 0 12px; }
  .question-index { grid-template-columns: repeat(5, 1fr); gap: 5px; }
  .question-index button { justify-content: center; min-height: 40px; padding: 0; }
  .question-index button i, .rail-note { display: none; }
  .question-sheet { padding: 18px 16px; }
  .question-meta { flex-wrap: wrap; }
  .question-body { padding-top: 28px; }
  .question-number { font-size: 100px; }
  .question-actions { grid-template-columns: 1fr 1fr; }
  .question-actions > span { grid-column: 1 / -1; grid-row: 1; }
  .nav-button { width: 100%; padding: 0 10px; }
}

/* ============================================================
   试田试炼场 · 卷轴题卡：轴杆、界栏、签牌选项、印章进度
   ============================================================ */
/* 题纸上下轴杆 + 左右界栏双线 */
.question-sheet {
  background:
    linear-gradient(90deg, rgba(143, 106, 44, .16) 0 1px, transparent 1px 5px, rgba(143, 106, 44, .16) 5px 6px, transparent 6px),
    linear-gradient(270deg, rgba(143, 106, 44, .16) 0 1px, transparent 1px 5px, rgba(143, 106, 44, .16) 5px 6px, transparent 6px),
    rgba(253, 250, 241, .92);
}
.question-sheet::before, .question-sheet::after {
  content: ""; position: absolute; left: 10px; right: 10px; height: 6px; z-index: 2;
  border-radius: 3px; pointer-events: none;
  background: linear-gradient(180deg, #c9a45c, #8f6a2c 55%, #55401a);
  box-shadow: 0 3px 8px -4px rgba(33, 31, 25, .7);
}
.question-sheet::before { top: 5px; }
.question-sheet::after { bottom: 5px; }

/* 进度：刻度尺轨道 + 朱砂—稻金进度，题号格如印章位 */
.answer-meter {
  height: 5px;
  background: repeating-linear-gradient(90deg, var(--line-strong) 0 1px, transparent 1px 10%) bottom / 100% 5px no-repeat,
    var(--line);
}
.answer-meter i { background: linear-gradient(90deg, var(--gold), var(--cinnabar)); }
.rail-heading strong { border-bottom: 3px double var(--gold); padding-bottom: 4px; }
.question-index button { min-height: 46px; transition: transform var(--dur-fast) var(--ease-out), opacity var(--dur-fast); }
.question-index button:hover { transform: translateY(-2px); border-color: var(--gold); }
.question-index button:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 2px; }
.question-index button.answered i {
  border-radius: 1px; border-color: var(--cinnabar); background: var(--cinnabar);
  transform: rotate(45deg);
}
.question-index button.current { box-shadow: inset 0 0 0 1px var(--gold); }

/* 题型签 + 选项签牌：悬停抬签，选中落印（朱砂「答」印已有 GSAP 动画） */
.question-label {
  display: inline-block; padding: 3px 10px;
  border: 1px solid var(--cinnabar); border-radius: 2px;
  background: rgba(246, 222, 210, .55);
}
.answer-option {
  border-left: 3px solid var(--paper-shade);
  transition: transform var(--dur-fast) var(--ease-out), opacity var(--dur-fast);
}
.answer-option:hover { transform: translateY(-2px); border-left-color: var(--gold); }
.answer-option:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.answer-option.selected {
  border-left-color: var(--cinnabar);
  box-shadow: inset 0 0 0 1px var(--green-deep), 0 12px 24px -20px rgba(33, 31, 25, .8);
}
.option-letter { transform: rotate(-2deg); border-radius: 2px; }
.answer-option.selected .option-letter { transform: rotate(2deg); }
.answer-seal { background: rgba(246, 222, 210, .65); }

/* 翻题/交卷：交卷如落印 */
.nav-button { min-height: 48px; }
.nav-button:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.nav-button.submit { box-shadow: 0 12px 24px -16px rgba(127, 36, 20, .85); letter-spacing: .06em; font-weight: 600; }

@media (max-width: 700px) {
  .question-index button { min-height: 44px; }
  .question-sheet::before, .question-sheet::after { left: 6px; right: 6px; }
}
@media (prefers-reduced-motion: reduce) {
  .answer-option, .question-index button { transition: none; }
  .answer-option:hover, .question-index button:hover { transform: none; }
}
</style>
