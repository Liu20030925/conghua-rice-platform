<template>
  <!-- 作答态「稻田地图闯关」：上方梯田地图（田埂小径串起十块田），
       下方田间考牌。答一题点亮一块田、光点沿田埂前进一步。 -->
  <section class="quiz-workspace" aria-label="答题区">
    <!-- 梯田地图 -->
    <div class="terrace-map" v-gather="{ dir: 'down', fx: 'fly' }">
      <div class="map-head">
        <span class="paper-kicker">梯田地图 · TERRACE MAP</span>
        <span class="map-count">已点亮 <b>{{ answeredCount }}</b> / {{ questions.length }} 块田</span>
        <span v-if="streak >= 2" class="streak" :class="{ hot: streak >= 4 }" aria-live="polite">
          <svg viewBox="0 0 14 20" aria-hidden="true"><path class="s" d="M7 1C6.4 7 6 13 5 19" /><ellipse class="g" cx="4.6" cy="4" rx="1.8" ry="3.4" transform="rotate(-22 4.6 4)" /><ellipse class="g" cx="8.6" cy="3" rx="1.8" ry="3.4" transform="rotate(16 8.6 3)" /><ellipse class="g" cx="4.2" cy="9" rx="1.8" ry="3.4" transform="rotate(-20 4.2 9)" /><ellipse class="g" cx="8.2" cy="8" rx="1.8" ry="3.4" transform="rotate(14 8.2 8)" /></svg>
          连穗 ×{{ streak }}
        </span>
        <span class="map-note">点任意一块田可跳题改答</span>
        <span class="map-flag" aria-hidden="true">丰</span>
      </div>

      <div class="map-stage">
        <!-- 田埂小径：蛇形虚线串起十块田 -->
        <svg class="map-path" viewBox="0 0 1000 150" preserveAspectRatio="none" aria-hidden="true">
          <path class="path-bed" :d="pathD" />
          <path class="path-lit" :d="pathD" :style="{ strokeDasharray: '100', strokeDashoffset: 100 - litPercent }" pathLength="100" />
        </svg>
        <div class="plots">
          <button v-for="(question, index) in questions" :key="question.id" type="button" class="plot"
            :style="{ '--i': index, '--lift': plotLift(index) + 'px' }"
            :class="{ current: current === index, lit: !!answers[question.id] }"
            :aria-current="current === index ? 'step' : undefined"
            :aria-label="`第 ${index + 1} 题${answers[question.id] ? '，已作答' : '，未作答'}`"
            @click="emit('go-to', index)">
            <span v-if="current === index" class="walker" aria-hidden="true">
              <svg viewBox="0 0 24 30"><circle cx="12" cy="5" r="3.4" /><path d="M12 9v8M12 12l-5 4M12 12l5-3M12 17l-4 8M12 17l5 7" /></svg>
            </span>
            <span class="plot-field" aria-hidden="true">
              <i class="furrow f1"></i><i class="furrow f2"></i><i class="furrow f3"></i>
              <svg class="plot-ear" viewBox="0 0 14 20"><path class="s" d="M7 1C6.4 7 6 13 5 19" /><ellipse class="g" cx="4.6" cy="4" rx="1.8" ry="3.4" transform="rotate(-22 4.6 4)" /><ellipse class="g" cx="8.6" cy="3" rx="1.8" ry="3.4" transform="rotate(16 8.6 3)" /><ellipse class="g" cx="4.2" cy="9" rx="1.8" ry="3.4" transform="rotate(-20 4.2 9)" /><ellipse class="g" cx="8.2" cy="8" rx="1.8" ry="3.4" transform="rotate(14 8.2 8)" /></svg>
            </span>
            <span class="plot-no mono">{{ String(index + 1).padStart(2, '0') }}</span>
          </button>
        </div>
      </div>
    </div>

    <!-- 田间考牌 -->
    <article class="question-sheet" v-gather="{ dir: 'up', fx: 'fly', delay: 80 }">
      <header class="question-meta">
        <span class="mono">FIELD QUIZ / SINGLE CHOICE</span>
        <span>第 {{ current + 1 }} 块田 · 共 {{ questions.length }} 块</span>
      </header>
      <transition :css="false" mode="out-in" @enter="onQEnter" @leave="onQLeave">
        <div ref="questionBodyEl" class="question-body" :key="questions[current].id">
          <span class="question-number font-display" aria-hidden="true">{{ String(current + 1).padStart(2, '0') }}</span>
          <p class="question-label mono">田间考牌 · 单项选择</p>
          <h2>{{ questions[current].stem }}</h2>
          <div class="answer-options" role="group" :aria-label="`第 ${current + 1} 题选项`">
            <button v-for="(option, index) in questions[current].options" :key="index" type="button"
              class="answer-option" v-tilt="{ max: 5, lift: 5 }" :class="{ selected: answers[questions[current].id] === extractLetter(option) }"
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
        <button type="button" class="nav-button" :disabled="current === 0" @click="emit('go-to', current - 1)">← 上一块田</button>
        <span class="mono">{{ answeredCount === questions.length ? '十块田全亮，可以称粮交卷' : `还有 ${questions.length - answeredCount} 块田未点亮` }}</span>
        <button v-if="current < questions.length - 1" type="button" class="nav-button next" @click="emit('go-to', current + 1)">下一块田 →</button>
        <button v-else type="button" class="nav-button submit" :disabled="submitting" @click="emit('submit')">{{ submitting ? '正在称粮…' : '称粮交卷 ↗' }}</button>
      </footer>
    </article>
  </section>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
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
const questionBodyEl = ref(null)
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches

/* 连穗：从最后一块已答田往前数，连续已答的块数（答题中不判分，按连续作答计） */
const streak = computed(() => {
  let last = -1
  props.questions.forEach((q, i) => { if (props.answers[q.id]) last = i })
  if (last < 0) return 0
  let n = 0
  for (let i = last; i >= 0 && props.answers[props.questions[i].id]; i--) n++
  return n
})
/* 田埂点亮比例：走到最远一块已答田 */
const litPercent = computed(() => {
  let last = -1
  props.questions.forEach((q, i) => { if (props.answers[q.id]) last = i })
  if (last < 0 || props.questions.length < 2) return 0
  return (last / (props.questions.length - 1)) * 100
})
/* 梯田高低：十块田沿等高线起伏（与小径曲线同相位） */
const plotLift = (i) => Math.round(Math.sin(i * 0.85) * 5)
/* 田埂小径曲线（viewBox 1000×150，节点横坐标与 .plots 等分对齐） */
const pathD = computed(() => {
  const n = props.questions.length || 10
  const pts = Array.from({ length: n }, (_, i) => {
    const x = ((i + 0.5) / n) * 1000
    const y = 75 - Math.sin(i * 0.85) * 14
    return [x, y]
  })
  let d = `M ${pts[0][0]} ${pts[0][1]}`
  for (let i = 1; i < pts.length; i++) {
    const [x0, y0] = pts[i - 1]
    const [x1, y1] = pts[i]
    const mx = (x0 + x1) / 2
    d += ` C ${mx} ${y0}, ${mx} ${y1}, ${x1} ${y1}`
  }
  return d
})

/* 选中稻牌：盖「答」印 + 金粒迸发（父级先写入答案，这里等渲染后播） */
const choose = (questionId, letter) => {
  emit('choose', questionId, letter)
  nextTick(() => {
    const card = questionBodyEl.value?.querySelector('.answer-option.selected')
    if (!card) return
    const seal = card.querySelector('.answer-seal')
    if (reduced) {
      if (seal) gsap.set(seal, { autoAlpha: 1, scale: 1, rotation: 0 })
      return
    }
    if (seal) gsap.fromTo(seal, { scale: 1.9, rotation: -10, autoAlpha: 0 }, { scale: 1, rotation: 0, autoAlpha: 1, duration: 0.34, ease: 'back.out(2)' })
    /* 金粒：临时小点从稻牌上迸出上浮，播完自删 */
    for (let i = 0; i < 10; i++) {
      const dot = document.createElement('i')
      dot.className = 'grain-burst'
      card.appendChild(dot)
      gsap.fromTo(dot,
        { x: 0, y: 0, autoAlpha: 1, scale: gsap.utils.random(0.6, 1.3) },
        {
          x: gsap.utils.random(-46, 46), y: gsap.utils.random(-52, -14),
          autoAlpha: 0, duration: gsap.utils.random(0.55, 0.9), ease: 'power2.out',
          onComplete: () => dot.remove()
        })
    }
  })
}

/* 换题：考牌翻入 + 稻牌依次浮现 */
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
</script>

<style scoped>
/* ---------- 稻田地图闯关：上下结构，地图在上、考牌在下 ---------- */
.quiz-workspace {
  display: flex; flex-direction: column; gap: 0; height: 100%;
  border-block: 1px solid var(--line-strong);
  background: rgba(250, 246, 234, .66);
  box-shadow: var(--shadow-soft);
}

/* ===== 梯田地图 ===== */
.terrace-map {
  padding: 16px clamp(16px, 3vw, 40px) 6px;
  background:
    repeating-radial-gradient(ellipse 120% 90% at 50% 130%, transparent 0 30px, rgba(91, 115, 83, .1) 30px 31.5px, transparent 31.5px 62px, rgba(208, 165, 95, .12) 62px 63.5px),
    linear-gradient(180deg, rgba(253, 250, 241, .95), rgba(242, 232, 210, .8));
  border-bottom: 1px solid var(--line);
}
.map-head { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; }
.map-count { color: var(--ink-2); font-size: 12.5px; }
.map-count b { color: var(--cinnabar-deep); font-family: var(--display); font-size: 20px; }
.map-note { margin-left: auto; color: var(--muted); font-size: 11px; }
.streak {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 4px 12px 4px 8px; border: 1px solid var(--gold); border-radius: 999px;
  background: linear-gradient(165deg, rgba(250, 238, 205, .95), rgba(238, 220, 175, .8));
  color: var(--gold-ink); font-size: 12.5px; font-weight: 700;
  animation: streak-pop .4s var(--ease-out);
}
.streak svg { width: 12px; height: 17px; }
.streak .s { stroke: var(--green-deep); stroke-width: 1.4; fill: none; }
.streak .g { fill: #d0a55f; }
.streak.hot { border-color: var(--cinnabar); color: var(--cinnabar-deep); box-shadow: 0 0 14px rgba(208, 165, 95, .65); }
.streak.hot .g { fill: var(--cinnabar); }
@keyframes streak-pop { from { transform: scale(.7); } to { transform: scale(1); } }

.map-stage { position: relative; padding: 26px 0 14px; }
.map-path { position: absolute; inset: 8px 0 auto; width: 100%; height: 118px; pointer-events: none; }
.map-path path { fill: none; stroke-linecap: round; }
.path-bed { stroke: rgba(85, 64, 26, .3); stroke-width: 3; stroke-dasharray: 1 9; }
.path-lit {
  stroke: #d0a55f; stroke-width: 3.5;
  filter: drop-shadow(0 0 5px rgba(208, 165, 95, .8));
  transition: stroke-dashoffset .7s var(--ease-out);
}
.plots { position: relative; display: grid; grid-auto-flow: column; grid-auto-columns: 1fr; }
.plot {
  position: relative; display: flex; flex-direction: column; align-items: center; gap: 5px;
  min-height: 96px; padding: 0 2px; border: 0; background: transparent; cursor: pointer;
  transform: translateY(calc(var(--lift) * -1));
  transition: transform .45s var(--ease-out);
}
.plot-field {
  position: relative; display: block; width: min(74px, 86%); aspect-ratio: 1.25;
  border: 1.5px solid rgba(85, 64, 26, .4); border-radius: 4px;
  background: linear-gradient(170deg, #e9e4cd, #ddd2b2);
  box-shadow: 0 4px 0 rgba(85, 64, 26, .18);
  overflow: hidden;
  transition: background .5s ease, border-color .5s ease, box-shadow .5s ease, transform .3s var(--ease-out);
}
.furrow { position: absolute; left: 6%; right: 6%; height: 2px; border-radius: 2px; background: rgba(91, 115, 83, .35); }
.f1 { top: 30%; } .f2 { top: 52%; } .f3 { top: 74%; }
.plot-ear { position: absolute; left: 50%; top: 50%; width: 15px; height: 22px; transform: translate(-50%, -50%); opacity: .35; transition: opacity .5s ease, transform .5s var(--ease-out); }
.plot-ear .s { stroke: var(--green-deep); stroke-width: 1.3; fill: none; }
.plot-ear .g { fill: #b9a05e; }
/* 点亮：一块田转金，稻穗抽穗立起 */
.plot.lit .plot-field {
  border-color: var(--gold);
  background: linear-gradient(170deg, #f6e3ae, #e8c476);
  box-shadow: 0 4px 0 rgba(143, 106, 44, .35), 0 0 18px rgba(208, 165, 95, .55);
}
.plot.lit .furrow { background: rgba(143, 106, 44, .4); }
.plot.lit .plot-ear { opacity: 1; transform: translate(-50%, -58%) scale(1.25); }
.plot.lit .plot-ear .g { fill: #c98f2e; }
.plot:hover .plot-field { transform: translateY(-3px); }
.plot:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; border-radius: 4px; }
.plot-no { color: var(--muted); font-size: 11px; letter-spacing: .08em; }
.plot.lit .plot-no { color: var(--gold-ink); font-weight: 700; }
.plot.current .plot-no { color: var(--cinnabar-deep); font-weight: 700; }
.plot.current .plot-field { border-color: var(--cinnabar); animation: plot-pulse 1.8s ease-in-out infinite; }
@keyframes plot-pulse {
  0%, 100% { box-shadow: 0 4px 0 rgba(85, 64, 26, .18), 0 0 0 0 rgba(166, 51, 31, .35); }
  50% { box-shadow: 0 4px 0 rgba(85, 64, 26, .18), 0 0 0 7px rgba(166, 51, 31, 0); }
}
/* 行走光点小人：站在当前田上，随换题沿田埂滑行（grid 位置变化 + 过渡） */
.walker {
  position: absolute; top: -24px; left: 50%; z-index: 2;
  transform: translateX(-50%);
  color: var(--cinnabar-deep);
  filter: drop-shadow(0 0 6px rgba(232, 196, 118, .95));
  animation: walker-bob .9s ease-in-out infinite alternate;
  pointer-events: none;
}
.walker svg { width: 20px; height: 25px; fill: none; stroke: currentColor; stroke-width: 2.2; stroke-linecap: round; }
.walker svg circle { fill: #e8c476; stroke: var(--gold-ink); stroke-width: 1.4; }
@keyframes walker-bob { from { transform: translateX(-50%) translateY(0); } to { transform: translateX(-50%) translateY(-4px); } }
.map-flag {
  flex: none;
  display: grid; place-items: center; width: 26px; height: 26px;
  border: 1.5px solid var(--cinnabar); border-radius: 3px;
  color: var(--cinnabar-deep); background: rgba(246, 222, 210, .7);
  font-family: var(--serif); font-size: 14px; font-weight: 700; transform: rotate(5deg);
}

/* ===== 田间考牌 ===== */
.question-sheet {
  position: relative; display: flex; flex-direction: column; min-width: 0;
  padding: 20px clamp(20px, 4vw, 56px) 20px;
  background:
    repeating-radial-gradient(ellipse 130% 62% at 50% 118%, transparent 0 26px, rgba(91, 115, 83, .08) 26px 27.5px, transparent 27.5px 54px, rgba(208, 165, 95, .09) 54px 55.5px),
    rgba(253, 250, 241, .92);
  perspective: 900px;
}
.question-meta { display: flex; justify-content: space-between; gap: 16px; padding-bottom: 12px; border-bottom: 1px solid var(--line); color: var(--muted); font-size: 11px; }
.question-meta .mono { font-size: 9px; letter-spacing: .12em; }
.question-body { position: relative; flex: 1; padding: clamp(22px, 3.5vh, 38px) 0 20px; }
.question-number { position: absolute; top: 10px; right: 0; color: rgba(33, 31, 25, .055); font-size: clamp(90px, 11vw, 150px); line-height: 1; pointer-events: none; }
.question-label {
  display: inline-block; margin: 0 0 12px; padding: 3px 10px;
  border: 1px solid var(--cinnabar); border-radius: 2px; background: rgba(246, 222, 210, .55);
  color: var(--cinnabar-deep); font-size: 10px; letter-spacing: .18em;
}
.question-body h2 { position: relative; max-width: 820px; margin: 0 0 24px; color: var(--ink); font-family: var(--serif); font-size: clamp(20px, 2vw, 26px); font-weight: 600; line-height: 1.7; }
.answer-options { position: relative; display: grid; grid-template-columns: 1fr 1fr; gap: 12px; perspective: 1100px; }
.answer-option {
  position: relative; display: grid; grid-template-columns: 36px minmax(0, 1fr) 30px; align-items: center; gap: 12px;
  min-height: 68px; padding: 12px 16px; text-align: left; cursor: pointer;
  border: 1px solid var(--line); border-left: 4px solid rgba(143, 106, 44, .45); border-radius: 3px;
  background:
    repeating-linear-gradient(180deg, transparent 0 9px, rgba(91, 115, 83, .07) 9px 10px),
    linear-gradient(165deg, rgba(253, 250, 241, .95), rgba(242, 232, 210, .75));
  color: var(--ink-2);
  box-shadow: 0 3px 0 rgba(85, 64, 26, .14), 0 14px 26px -22px rgba(33, 31, 25, .75);
  transform-style: preserve-3d;
  transition: border-color var(--dur-fast), box-shadow var(--dur-fast);
}
.answer-option:hover {
  border-color: var(--gold); border-left-color: var(--gold);
  box-shadow: 0 0 0 1px rgba(208, 165, 95, .55), 0 22px 36px -20px rgba(143, 106, 44, .65);
}
.answer-option:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.option-letter {
  display: grid; place-items: center; width: 34px; height: 34px;
  border: 1px solid var(--line-strong); border-radius: 2px; color: var(--ink);
  font-size: 16px; transform: rotate(-2deg);
  transition: transform var(--dur-fast) var(--ease-out), border-color var(--dur-fast), color var(--dur-fast), background var(--dur-fast);
}
.answer-option:hover .option-letter { border-color: var(--gold); color: var(--gold-ink); transform: rotate(3deg) scale(1.08); }
.option-text { font-family: var(--serif); font-size: 14px; line-height: 1.7; }
.answer-seal {
  justify-self: center; display: grid; place-items: center; width: 27px; height: 27px;
  border: 1.5px solid var(--cinnabar); border-radius: 3px;
  color: var(--cinnabar-deep); background: rgba(246, 222, 210, .65);
  font-family: var(--serif); font-size: 13px; font-weight: 700; opacity: 0;
}
.answer-option.selected {
  border-color: var(--gold); border-left-color: var(--cinnabar);
  background:
    repeating-linear-gradient(180deg, transparent 0 9px, rgba(208, 165, 95, .13) 9px 10px),
    linear-gradient(165deg, rgba(250, 238, 205, .97), rgba(238, 220, 175, .85));
  box-shadow: inset 0 0 0 1px rgba(208, 165, 95, .85), 0 18px 34px -18px rgba(143, 106, 44, .85);
}
.answer-option.selected .option-letter { border-color: var(--green-deep); background: var(--green-deep); color: var(--paper-warm); transform: rotate(2deg); }
.answer-option.selected .answer-seal { box-shadow: 0 0 0 3px rgba(208, 165, 95, .3); }
.answer-option.selected::after {
  content: ""; position: absolute; inset: -1px; border-radius: 3px; pointer-events: none;
  border: 1.5px solid rgba(208, 165, 95, .85);
  animation: grain-ring 1.15s var(--ease-out) 2;
}
@keyframes grain-ring { from { opacity: .9; transform: scale(1); } to { opacity: 0; transform: scale(1.03, 1.12); } }
/* 选中迸发的金粒（JS 临时节点） */
:deep(.grain-burst) {
  position: absolute; right: 52px; top: 16px; width: 6px; height: 6px;
  border-radius: 50%; background: #e8c476; pointer-events: none;
  box-shadow: 0 0 7px rgba(232, 196, 118, .95);
}
.question-actions { display: grid; grid-template-columns: auto 1fr auto; align-items: center; gap: 16px; padding-top: 16px; border-top: 1px solid var(--line); }
.question-actions > span { font-size: 10px; text-align: center; color: var(--muted); }
.nav-button {
  min-height: 48px; padding: 0 20px; border: 1px solid var(--line-strong); border-radius: 2px;
  background: transparent; color: var(--ink); font-size: 12.5px; cursor: pointer;
  transition: transform var(--dur-fast) var(--ease-out), box-shadow var(--dur-fast), background var(--dur-fast), color var(--dur-fast);
}
.nav-button:hover:not(:disabled) { border-color: var(--ink); background: var(--ink); color: var(--paper-warm); transform: translateY(-2px); box-shadow: 0 14px 24px -16px rgba(33, 31, 25, .8); }
.nav-button:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.nav-button:disabled { opacity: .35; cursor: not-allowed; }
.nav-button.submit { border-color: var(--cinnabar-deep); background: var(--cinnabar); color: var(--paper-warm); font-weight: 700; letter-spacing: .06em; box-shadow: 0 12px 24px -16px rgba(127, 36, 20, .85); }
.nav-button.submit:hover:not(:disabled) { background: var(--cinnabar-deep); box-shadow: 0 16px 28px -14px rgba(127, 36, 20, .9), 0 0 18px rgba(208, 165, 95, .45); }

@media (max-width: 760px) {
  .answer-options { grid-template-columns: 1fr; }
  .map-note { display: none; }
  .plot { min-height: 78px; }
  .plot-field { width: min(52px, 92%); }
  .map-path { height: 92px; }
  .question-sheet { padding: 16px 16px 18px; }
  .question-actions { grid-template-columns: 1fr 1fr; }
  .question-actions > span { grid-column: 1 / -1; grid-row: 1; }
  .nav-button { width: 100%; padding: 0 10px; }
}
@media (prefers-reduced-motion: reduce) {
  .plot, .plot-field, .plot-ear, .path-lit, .answer-option, .option-letter, .nav-button { transition: none; }
  .walker, .plot.current .plot-field, .answer-option.selected::after, .streak { animation: none; }
  .plot:hover .plot-field, .nav-button:hover:not(:disabled) { transform: none; }
}

/* ===== 层级收束：主角=题目+选项；梯田地图退为顶部窄进度带 ===== */
.terrace-map { padding: 8px clamp(16px, 3vw, 40px) 2px; }
.map-head { gap: 10px; }
.map-head .paper-kicker { font-size: 9px; letter-spacing: .14em; opacity: .75; }
.map-count { font-size: 11px; }
.map-count b { font-size: 14px; }
.map-note { font-size: 10px; opacity: .8; }
.streak { padding: 2px 9px 2px 6px; font-size: 11px; }
.streak svg { width: 9px; height: 13px; }
.map-stage { padding: 24px 0 4px; }
.map-path { inset: 26px 0 auto; height: 48px; }
.plot { min-height: 52px; gap: 2px; }
.plot-field { width: min(46px, 84%); border-width: 1px; box-shadow: 0 2px 0 rgba(85, 64, 26, .16); }
.plot.lit .plot-field { box-shadow: 0 2px 0 rgba(143, 106, 44, .3), 0 0 10px rgba(208, 165, 95, .45); }
.plot-ear { width: 10px; height: 15px; }
.plot-no { font-size: 9.5px; }
.walker { top: -22px; }
.walker svg { width: 14px; height: 18px; }
.map-flag { width: 18px; height: 18px; font-size: 10px; top: 0; opacity: .85; }

/* 题目牌放大居中，留白给主角 */
.question-sheet { flex: 1; min-height: 0; padding: clamp(16px, 2.6vh, 28px) clamp(20px, 3.5vw, 48px) 20px; }
.question-meta { padding-bottom: 8px; font-size: 10px; opacity: .8; }
.question-body { display: flex; flex-direction: column; justify-content: center; width: 100%; padding: clamp(18px, 3vh, 36px) 0 22px; }
.question-number { z-index: 0; font-size: clamp(64px, 8vw, 104px); color: rgba(33, 31, 25, .035); }
.question-label { margin-bottom: 16px; padding: 2px 8px; font-size: 9px; opacity: .9; }
.question-body h2 { position: relative; z-index: 1; max-width: none; margin-bottom: 34px; font-size: clamp(25px, 2.6vw, 34px); line-height: 1.65; }
.answer-options { position: relative; z-index: 1; gap: 16px; }
.answer-option { grid-template-columns: 44px minmax(0, 1fr) 32px; gap: 16px; min-height: 86px; padding: 18px 22px; }
.option-letter { width: 42px; height: 42px; font-size: 19px; }
.option-text { font-size: 16.5px; line-height: 1.75; color: var(--ink); }
.answer-seal { width: 30px; height: 30px; font-size: 15px; }
.question-actions { width: 100%; padding-top: 16px; }
.nav-button { min-height: 52px; padding: 0 26px; font-size: 13px; }
.nav-button.submit { padding: 0 34px; font-size: 14px; }
.question-actions > span { font-size: 9.5px; opacity: .85; }

@media (max-width: 760px) {
  .map-stage { padding: 12px 0 2px; }
  .map-path { height: 42px; }
  .plot { min-height: 46px; }
  .plot-field { width: min(36px, 92%); }
  .question-sheet { padding: 16px 16px 18px; }
  .question-body { padding: 22px 0 20px; }
  .question-body h2 { font-size: 22px; margin-bottom: 24px; }
  .answer-options { gap: 12px; }
  .answer-option { min-height: 72px; padding: 14px 16px; }
  .option-text { font-size: 15px; }
}
</style>
