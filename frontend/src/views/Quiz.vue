<template>
  <div class="page-container quiz-page paper-page">
    <!-- 卷轴轴杆：试田试炼场的卷面两端（纯装饰） -->
    <span class="scroll-rod rod-l" aria-hidden="true"></span>
    <span class="scroll-rod rod-r" aria-hidden="true"></span>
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

    <QuizStartPanel v-if="questions.length === 0" :starting="starting" :is-admin="isAdmin" :tags="tags"
      :rank="rank" @start="start" @open-rank="moreOpen = true" @clear-pick-timer="clearPickTimer" />

    <QuizWorkspace v-else :questions="questions" :answers="answers" :current="current"
      :answered-count="answeredCount" :submitting="submitting" @choose="choose" @go-to="goToQuestion"
      @submit="submit" />

    <QuizOverlays v-model:more-open="moreOpen" v-model:result-dialog="resultDialog" :rank="rank"
      :result="result" :is-admin="isAdmin" @reload="reload" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus/es/components/message-box/index'
import { quizRandom, quizSubmit, quizRank } from '../api'
import SceneBackdrop from '../components/SceneBackdrop.vue'
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'
import QuizStartPanel from '../components/QuizStartPanel.vue'
import QuizWorkspace from '../components/QuizWorkspace.vue'
import QuizOverlays from '../components/QuizOverlays.vue'

const moreOpen = ref(false)
const topics = ['品种特性', '种植农事', '产地生态', '加工储存', '烹饪营养']

const questions = ref([])
const answers = reactive({})
const rank = ref([])
const result = ref({ items: [] })
const resultDialog = ref(false)
const current = ref(0)
const starting = ref(false)
const submitting = ref(false)
let pickTimer = 0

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

const loadRank = async () => { rank.value = await quizRank() }
const clearPickTimer = () => { clearTimeout(pickTimer); pickTimer = 0 }
const goToQuestion = (index) => {
  clearPickTimer()
  current.value = Math.max(0, Math.min(index, questions.value.length - 1))
}
const choose = (questionId, letter) => {
  answers[questionId] = letter
  clearPickTimer()
  if (current.value < questions.value.length - 1) {
    pickTimer = setTimeout(() => { current.value++ }, 520)
  }
}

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
onBeforeUnmount(clearPickTimer)
</script>

<style scoped>
.quiz-page {
  --field-accent: var(--green-deep); position: relative;
  width: 100%; max-width: none;
  min-height: calc(100dvh - var(--nav-h, 56px) - 14px);
  padding-inline: 20px;
}
.paper-page { padding-bottom: 14px; }
/* 内容填满一屏：面板吃掉剩余高度均匀分布，不再顶部挤团底部大空 */
.quiz-page > .quiz-start,
.quiz-page > .quiz-workspace { flex: 1; min-height: 0; }

/* 试田试炼场：整页是一幅展开的卷轴——两侧轴杆 + 稻金轴头 */
.scroll-rod {
  position: absolute; top: 6px; bottom: 6px; width: 7px; z-index: 1;
  pointer-events: none; border-radius: 4px;
  background: linear-gradient(90deg, #4a3820, #8f6a2c 42%, #c9a45c 55%, #55401a);
  box-shadow: 0 10px 24px -14px rgba(33, 31, 25, .8);
}
.scroll-rod::before, .scroll-rod::after {
  content: ""; position: absolute; left: 50%; width: 15px; height: 15px;
  border-radius: 50%; transform: translateX(-50%);
  background: radial-gradient(circle at 36% 32%, #e3c894, #8f6a2c 62%, #55401a);
  box-shadow: 0 2px 6px rgba(33, 31, 25, .45);
}
.scroll-rod::before { top: -6px; }
.scroll-rod::after { bottom: -6px; }
.rod-l { left: 2px; }
.rod-r { right: 2px; }
@media (max-width: 1240px) { .scroll-rod { display: none; } .quiz-page { padding-inline: 0; } }

/* 书眉工具位：触控 ≥44px，键盘焦点可见 */
.quiz-page .paper-tool { min-height: 44px; }
.quiz-page .paper-tool:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
</style>
