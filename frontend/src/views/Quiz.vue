<template>
  <div class="page-container quiz-page paper-page" v-fit>
    <ChapterRail no="03" title="试田" />
    <SceneBackdrop variant="dawn" />

    <PageBar kicker="FIELD QUIZ · 田野小测" title="答题闯关" mark="闯" :note="quizNote"
      v-gather="{ dir: 'down', fx: 'fly' }">
      <template #desc>从稻田到餐桌，十道题为一册；答完看解析，把知识真正留下来。</template>
      <template #tools>
        <button class="paper-tool" type="button" @click="moreOpen = true">排行榜与锦囊 <span aria-hidden="true">↗</span></button>
        <button class="paper-tool" type="button" @click="$router.push('/adaptive')">AI 自适应练习</button>
        <button class="paper-tool" type="button" @click="$router.push('/mistakes')">错题本</button>
      </template>
    </PageBar>

    <!-- 开始态：左边讲规则、给出唯一主行动；右边一摞题签说明题册收了哪几类题。 -->
    <section v-if="questions.length === 0" class="quiz-start" aria-labelledby="quiz-start-title">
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
          <button type="button" class="quiz-start-btn" :disabled="starting" @click="start">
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
          <div class="rank-brief-head"><span class="mono">当前榜首</span><button type="button" @click="moreOpen = true">完整榜单 →</button></div>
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

    <!-- 作答态：左题号轨道，右当前题。所有题号都可直接到达，也能返回修改。 -->
    <section v-else class="quiz-workspace" aria-label="答题区">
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
            @click="goToQuestion(index)">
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
          <button type="button" class="nav-button" :disabled="current === 0" @click="goToQuestion(current - 1)">← 上一题</button>
          <span class="mono">{{ answeredCount === questions.length ? '本册已答完，可以交卷' : `还有 ${questions.length - answeredCount} 题未答` }}</span>
          <button v-if="current < questions.length - 1" type="button" class="nav-button next" @click="goToQuestion(current + 1)">下一题 →</button>
          <button v-else type="button" class="nav-button submit" :disabled="submitting" @click="submit">{{ submitting ? '正在判分…' : '交卷并看解析 ↗' }}</button>
        </footer>
      </article>
    </section>

    <StageDrawer v-model="moreOpen" title="排行榜与锦囊" kicker="RANKING · 积分榜" theme="paper-drawer" handle="排行榜">
      <section class="sd-sec">
        <p class="sd-sec-t">积分排行榜 <b>按累计积分</b></p>
        <el-empty v-if="rank.length === 0" description="暂无上榜，等你来答" :image-size="72" />
        <div v-else class="rank-list">
          <div v-for="(item, index) in rank" :key="item.userId" class="rank-item" :class="{ top: index < 3 }">
            <span class="rank-no font-display">{{ String(index + 1).padStart(2, '0') }}</span>
            <el-avatar :size="34" :src="item.avatar || undefined" class="rank-avatar">{{ (item.nickname || '?').slice(0, 1) }}</el-avatar>
            <span class="rank-name">{{ item.nickname }}</span>
            <span class="rank-score font-display">{{ item.score }}<i>分</i></span>
          </div>
        </div>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">答题锦囊 <b>先读再答</b></p>
        <div v-for="(tip, index) in tips" :key="tip.title" class="tip-row">
          <b class="mono">{{ String(index + 1).padStart(2, '0') }}</b>
          <div><strong>{{ tip.title }}</strong><p>{{ tip.text }}</p></div>
        </div>
      </section>
    </StageDrawer>

    <el-dialog append-to-body v-model="resultDialog" title="本册答题结果" width="520px" class="quiz-result-dialog">
      <div class="result">
        <p class="paper-kicker">FIELD QUIZ / RESULT</p>
        <div class="score font-display">{{ result.totalScore }}<small>分</small></div>
        <p class="result-sub">答对 {{ result.correctCount }} / {{ result.totalCount }} 题</p>
        <p v-if="isAdmin" class="result-admin">管理员巡检：本次成绩不计入积分、排行榜与统计</p>
        <div class="result-list">
          <div v-for="(item, index) in result.items" :key="index" class="result-item" :class="{ wrong: !item.correct }">
            <div class="result-item-head">
              <span class="mono">第 {{ index + 1 }} 题</span>
              <b>{{ item.correct ? '回答正确' : `正确答案 ${item.correctAnswer}` }}</b>
            </div>
            <p v-if="item.analysis">{{ item.analysis }}</p>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="resultDialog = false">查看本册</el-button>
        <el-button type="primary" @click="reload">再答一册</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { ElMessageBox } from 'element-plus/es/components/message-box/index'
import gsap from 'gsap'
import { quizRandom, quizSubmit, quizRank } from '../api'
import SceneBackdrop from '../components/SceneBackdrop.vue'
import StageDrawer from '../components/StageDrawer.vue'
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'

const moreOpen = ref(false)
const flow = [
  { name: '抽题', desc: '从题库随机抽取 10 道，每册组合不同。' },
  { name: '作答', desc: '每题单选，可返回检查，不计时。' },
  { name: '复盘', desc: '交卷查看正确答案与逐题解析。' }
]
const topics = ['品种特性', '种植农事', '产地生态', '加工储存', '烹饪营养']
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
  clearPickTimer()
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
const tips = [
  { title: '先读档案，再来作答', text: '题目围绕品种、农事、生态、加工与烹饪展开，日常阅读积累最有效。' },
  { title: '答错也有解析', text: '提交后会列出正确答案与解析，配合错题本继续复习。' },
  { title: '积分可以累计', text: '普通用户每次答题得分会累计并进入排行榜；管理员巡检不计分。' }
]

const questions = ref([])
const answers = reactive({})
const rank = ref([])
const result = ref({ items: [] })
const resultDialog = ref(false)
const current = ref(0)
const starting = ref(false)
const submitting = ref(false)
let pickTimer = 0
const meterEl = ref(null)
const questionBodyEl = ref(null)
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const quizNote = computed(() => {
  const base = `题库范围：${topics.join(' · ')}`
  return isAdmin
    ? `${base}　｜　管理员巡检：本次作答不计入积分、排行榜与正确率统计`
    : base
})
const answeredCount = computed(() => questions.value.filter((question) => answers[question.id]).length)
const tags = computed(() => [
  { k: '本册题数', v: 10 },
  { k: '知识范围', v: `${topics.length} 类` },
  { k: '当前上榜', v: `${rank.value.length} 人` }
])

const extractLetter = (option) => option.split('.')[0]
const optionText = (option) => option.slice(option.indexOf('.') + 1).trim()
const loadRank = async () => { rank.value = await quizRank() }
const clearPickTimer = () => { clearTimeout(pickTimer); pickTimer = 0 }
const goToQuestion = (index) => {
  clearPickTimer()
  current.value = Math.max(0, Math.min(index, questions.value.length - 1))
}
const choose = (questionId, letter) => {
  answers[questionId] = letter
  clearPickTimer()
  nextTick(() => {
    const seal = questionBodyEl.value?.querySelector('.answer-option.selected .answer-seal')
    if (!seal) return
    if (reduced) gsap.set(seal, { autoAlpha: 1, scale: 1, rotation: 0 })
    else gsap.fromTo(seal, { scale: 1.9, rotation: -10, autoAlpha: 0 }, { scale: 1, rotation: 0, autoAlpha: 1, duration: 0.34, ease: 'back.out(2)' })
  })
  if (current.value < questions.value.length - 1) {
    pickTimer = setTimeout(() => { current.value++ }, 520)
  }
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
watch(answeredCount, (n) => {
  if (!meterEl.value) return
  const to = { scaleX: n / questions.value.length }
  if (reduced) gsap.set(meterEl.value, to)
  else gsap.to(meterEl.value, { ...to, duration: 0.4, ease: 'expo.out' })
})

const start = async () => {
  clearPickTimer()
  starting.value = true
  try {
    const list = await quizRandom(10)
    Object.keys(answers).forEach((key) => delete answers[key])
    current.value = 0
    questions.value = list
  } finally {
    starting.value = false
  }
}

const submit = async () => {
  clearPickTimer()
  const blank = questions.value.length - answeredCount.value
  if (blank > 0) {
    try {
      await ElMessageBox.confirm(`还有 ${blank} 题未作答，未答的题按错误计。确定交卷吗？`, '交卷', {
        type: 'warning', confirmButtonText: '交卷', cancelButtonText: '回去补答'
      })
    } catch { return }
  }
  submitting.value = true
  try {
    const list = questions.value.map((question) => ({ questionId: question.id, answer: answers[question.id] || '' }))
    result.value = await quizSubmit(list)
    resultDialog.value = true
    loadRank()
  } finally {
    submitting.value = false
  }
}

const reload = async () => {
  resultDialog.value = false
  questions.value = []
  await start()
}

const isAdmin = (() => {
  const user = JSON.parse(localStorage.getItem('user') || 'null')
  return !!user && user.userType === 1
})()

onMounted(loadRank)
onBeforeUnmount(() => {
  clearPickTimer()
  clearTimeout(swapTimer)
  cancelAnimationFrame(enterFrame)
})
</script>

<style scoped>
.quiz-page { --field-accent: var(--green-deep); }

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

/* ---------- 一屏：整页由 v-fit 等比缩放，这里只决定「谁吃掉剩余高度」 ---------- */
.quiz-start { min-height: 0; }
.quiz-workspace { flex: 1; min-height: 520px; }
.question-sheet { padding-top: 18px; }
.paper-page { padding-bottom: 14px; }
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

/* ---------- 抽屉与结果 ---------- */
.rank-list { display: flex; flex-direction: column; }
.rank-item { display: flex; align-items: center; gap: 11px; min-height: 54px; border-bottom: 1px dashed var(--line); }
.rank-item.top { background: linear-gradient(90deg, rgba(143, 106, 44, .07), transparent); }
.rank-no { width: 30px; color: var(--cinnabar); font-size: 13px; text-align: center; }
.rank-avatar { flex: none; background: var(--green-soft); color: var(--green-deep); }
.rank-name { flex: 1; min-width: 0; overflow: hidden; color: var(--ink); font-size: 13px; text-overflow: ellipsis; white-space: nowrap; }
.rank-score { color: var(--gold-ink); font-size: 17px; }
.rank-score i { margin-left: 3px; color: var(--muted); font-size: 10px; font-style: normal; }
.tip-row { display: flex; gap: 14px; padding: 14px 0; border-bottom: 1px dashed var(--line); }
.tip-row > b { flex: none; padding-top: 3px; color: var(--cinnabar); font-size: 10px; font-weight: 400; }
.tip-row strong { color: var(--ink); font-family: var(--display); font-size: 14px; }
.tip-row p { margin: 4px 0 0; color: var(--muted); font-size: 12px; line-height: 1.8; }
.result { max-height: 60vh; overflow-y: auto; }
.result .paper-kicker { justify-content: center; }
.score { margin-top: 16px; color: var(--green-deep); font-size: 64px; line-height: 1; text-align: center; }
.score small { margin-left: 6px; color: var(--muted); font-family: var(--serif); font-size: 16px; }
.result-sub { margin: 10px 0 20px; color: var(--muted); text-align: center; }
.result-admin { padding: 8px 12px; border: 1px dashed var(--cinnabar); color: var(--cinnabar-deep); font-size: 12px; }
.result-item { padding: 13px 0; border-top: 1px solid var(--line); }
.result-item-head { display: flex; gap: 12px; align-items: center; }
.result-item-head span { color: var(--muted); font-size: 10px; }
.result-item-head b { color: var(--green-deep); font-size: 12px; }
.result-item.wrong .result-item-head b { color: var(--cinnabar-deep); }
.result-item p { margin: 6px 0 0; padding-left: 10px; border-left: 2px solid var(--line-strong); color: var(--muted); font-size: 12px; line-height: 1.8; }

@media (max-width: 980px) {
  .quiz-start { grid-template-columns: 1fr; min-height: 0; }
  /* 窄一档：签堆占左，读数与榜首靠右 */
  .quiz-side { display: grid; grid-template-columns: minmax(250px, .9fr) 1fr; gap: 16px 20px; align-items: start; }
  .q-deck { grid-row: 1 / 3; }
  .quiz-ledger, .quiz-rank-brief { grid-column: 2; margin-top: 0; }
  .quiz-ledger { grid-row: 1; }
  .quiz-rank-brief { grid-row: 2; }
  .quiz-workspace { grid-template-columns: 170px minmax(0, 1fr); }
  .answer-options { grid-template-columns: 1fr; }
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
@media (prefers-reduced-motion: reduce) {
  .qd-card { transition: none; }
  .qd-card.leaving { transition: none; }
  .quiz-start-btn::before { transition: none; }
}
</style>
