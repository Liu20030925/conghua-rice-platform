<template>
  <div class="page-container adaptive-page paper-page" v-fit>
    <ChapterRail no="03" title="试田" />

    <PageBar kicker="ADAPTIVE AI · 智能出题" title="AI 自适应出题官" mark="智"
      v-gather="{ dir: 'down', fx: 'fly' }">
      <template #desc>按薄弱知识点实时出题 · 答对变难、答错变简单</template>
      <template #tools>
        <button class="st-btn" @click="moreOpen = true">难度与建议 ▸</button>
      </template>
    </PageBar>

    <!-- 开始页：顶部「谁来得定档」开关 + 三张玻璃难度卡（中间一张抬起） -->
    <el-card shadow="never" v-if="phase === 'start'" class="ad-card fx-card ad-start" v-gather="{ dir: 'left', fx: 'fly', delay: 80 }">
      <div class="start-panel">
        <div class="mode-switch" role="tablist" aria-label="定档方式">
          <button type="button" role="tab" :aria-selected="!picking" :class="{ on: !picking }" @click="setAuto">
            <i class="sw-dot" aria-hidden="true"></i>AI 智能定档
          </button>
          <button type="button" role="tab" :aria-selected="picking" :class="{ on: picking }" @click="setPick">
            我来选档<i class="sw-dot" aria-hidden="true"></i>
          </button>
        </div>
        <p class="start-desc">
          先读你的答题记录，找出错得最多的知识点，再按难度抽 5 道题。<br />
          每轮结束，AI 按正确率建议下一轮升档还是降档。
        </p>
        <!-- 农时历节气刻度（纯装饰）：档位如农时标记，顺节气而进 -->
        <div class="solar-strip" aria-hidden="true">
          <span>立春</span><span>雨水</span><span>惊蛰</span><span>春分</span>
          <span>清明</span><span>谷雨</span><span>立夏</span><span>小满</span>
        </div>

        <div class="tier-row" :class="{ 'mode-auto': !picking }" role="radiogroup" aria-label="难度选择">
          <button v-for="(d, i) in tiers" :key="d.key" type="button" role="radio" class="tier-card" v-tilt="{ max: 6, lift: 8 }"
            :class="['c-' + d.key, { on: picking && diff === d.key }]" :aria-checked="picking && diff === d.key"
            :tabindex="picking ? 0 : -1" @click="choose(d.key)">
            <span class="tier-sheen" aria-hidden="true"></span>
            <span class="tier-no mono">TIER 0{{ i + 1 }}</span>
            <span class="tier-mark font-callig" aria-hidden="true">{{ d.mark }}</span>
            <b class="tier-name font-display" data-depth style="--depth:24px">{{ d.label }}</b>
            <span class="tier-tag">{{ d.desc }}</span>
            <span class="tier-body">{{ d.body }}</span>
            <span class="tier-foot mono">{{ !picking ? 'AI 会在这三档之间为你选' : (diff === d.key ? '● 已选这一档' : '点一下选它') }}</span>
          </button>
        </div>

        <div class="go-row">
          <el-button size="large" class="go-btn" :loading="generating" @click="start">
            {{ generating ? 'AI 正在为你出题…' : (picking ? `按「${diffLabel(diff)}」出题` : '让 AI 出题') }}
          </el-button>
          <p v-if="genError" class="gen-error">{{ genError }}</p>
        </div>
      </div>
    </el-card>

    <!-- 答题页：题量多时在卡内滚动，提交按钮始终在卡底 -->
    <el-card v-else-if="phase === 'quiz'" class="ad-card fx-card" v-gather="{ dir: 'right', fx: 'fly', delay: 80 }">
      <div class="ad-scroll" data-fit-cap="380">
        <div class="meta-row">
          <span class="diff-badge" :class="'c-' + difficulty">{{ difficultyLabel }}</span>
          <span v-for="t in weakTags" :key="t" class="weak-chip">重点：{{ t }}</span>
        </div>
        <div v-for="q in questions" :key="q.no" class="q-item">
          <div class="q-stem"><span class="q-no">{{ q.no }}</span>{{ q.stem }}</div>
          <el-radio-group v-model="answers[q.no]" class="q-opts">
            <el-radio v-for="opt in q.options" :key="opt" :value="optLetter(opt)" class="q-opt">{{ opt }}</el-radio>
          </el-radio-group>
        </div>
      </div>
      <div class="submit-row">
        <span class="mono submit-note">已答 {{ answered }} / {{ questions.length }}</span>
        <el-button size="large" class="go-btn" :loading="grading" @click="grade">提交答案</el-button>
        <el-button size="large" text @click="phase = 'start'">换一组题</el-button>
      </div>
    </el-card>

    <!-- 结果页：分数与建议固定在上，逐题解析在卡内滚动 -->
    <el-card v-else class="ad-card fx-card" v-gather="{ dir: 'up', fx: 'zoom', delay: 120 }">
      <div class="result-head">
        <div class="score-ring" v-tilt="{ max: 8, base: -2, lift: 6 }" :class="scoreClass">
          <b class="font-display">{{ result.correctCount }}/{{ result.totalCount }}</b>
          <span>答对题数</span>
        </div>
        <div class="score-meta">
          <div class="score-points" v-if="!isAdmin">+{{ result.totalScore }} 积分</div>
          <div class="score-points inspect" v-else>管理员巡检 · 本次不计积分</div>
          <p class="next-diff">
            AI 建议：下一轮
            <button class="next-chip" :class="'c-' + result.nextDifficulty" @click="diff = result.nextDifficulty; picking = false; start()">
              {{ diffLabel(result.nextDifficulty) }} → 再来一轮
            </button>
          </p>
          <p class="mistake-hint">答错的题已自动进入「错题本」，AI 会为你讲解错因</p>
        </div>
      </div>
      <div class="ad-scroll r-scroll" data-fit-cap="330">
        <div v-for="it in result.items" :key="it.no" class="r-item" :class="it.correct ? 'ok' : 'bad'">
          <div class="r-stem">
            <span class="r-mark" aria-hidden="true">{{ it.correct ? '✓' : '✗' }}</span>{{ it.stem }}
          </div>
          <div class="r-ans">
            <span :class="it.correct ? 'ok-a' : 'bad-a'">你的答案：{{ it.userAnswer }}</span>
            <span v-if="!it.correct" class="ok-a">正确答案：{{ it.correctAnswer }}</span>
          </div>
          <p class="r-analysis">{{ it.analysis }}</p>
        </div>
      </div>
    </el-card>

    <!-- 覆盖式侧栏：难度说明 + 练习建议 -->
    <StageDrawer v-model="moreOpen" title="难度与建议" kicker="ADAPTIVE GUIDE · 说明" theme="paper-drawer" handle="难度说明">
      <section class="sd-sec">
        <p class="sd-sec-t">三档难度 <b>点一下即选中</b></p>
        <button v-for="(d, i) in tiers" :key="d.key" type="button" class="sd-row" :class="{ on: picking && diff === d.key }"
          @click="choose(d.key); phase = 'start'; moreOpen = false">
          <b>{{ String(i + 1).padStart(2, '0') }}</b><span><strong>{{ d.label }}</strong><em style="font-style:normal;opacity:.75">{{ d.desc }}</em></span>
        </button>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">它是怎么出题的</p>
        <p class="sd-note">先读你的答题记录，找出错得最多的知识点；再按你选的难度，从题库里抽相关知识点组成 5 道题。提交后按正确率给出下一轮建议：答得好就升一档，答得不稳就降一档。答错的题自动进错题本。</p>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">继续练</p>
        <button class="st-btn gold" @click="$router.push('/mistakes')">看错题本 →</button>
        <button class="st-btn" @click="$router.push('/quiz')">去答题闯关 →</button>
      </section>
    </StageDrawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { adaptiveQuiz, adaptiveGrade } from '../api'
import StageDrawer from '../components/StageDrawer.vue'

const moreOpen = ref(false)
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'

const tiers = [
  { key: 'easy', label: '基础巩固', desc: '打好根基', mark: '基', body: '品种、产地、口感——先把这些常识答踏实' },
  { key: 'medium', label: '进阶提升', desc: '适量挑战', mark: '进', body: '种植时序、加工工艺与营养，开始考运用' },
  { key: 'hard', label: '高阶挑战', desc: '细节与原理', mark: '高', body: '病虫防治、储存变化，追问背后的原理' }
]

const phase = ref('start')
// 定档方式：picking=false → AI 定档（diff='auto'）；picking=true → 自己在三张卡里选
const picking = ref(false)
const diff = ref('auto')
const setAuto = () => { picking.value = false; diff.value = 'auto' }
const setPick = () => { if (!picking.value) { picking.value = true; diff.value = 'medium' } }
const choose = (key) => { picking.value = true; diff.value = key }
const answered = computed(() => questions.value.filter(q => answers[q.no]).length)
const generating = ref(false)
const grading = ref(false)
const genError = ref('')
const sessionId = ref('')
const questions = ref([])
const answers = reactive({})
const result = ref(null)
const difficulty = ref('')
const difficultyLabel = ref('')
const weakTags = ref([])

// 管理员巡检：可答题验证功能，不计积分（后端同步隔离）
const isAdmin = (() => {
  const u = JSON.parse(localStorage.getItem('user') || 'null')
  return !!u && u.userType === 1
})()

const diffLabel = (k) => ({ easy: '基础巩固', medium: '进阶提升', hard: '高阶挑战' }[k] || '智能难度')
const scoreClass = computed(() => {
  if (!result.value) return ''
  const r = result.value.correctCount / Math.max(result.value.totalCount, 1)
  return r >= 0.8 ? 'gold' : r >= 0.5 ? 'silver' : 'bronze'
})

const optLetter = (opt) => {
  const m = /^\s*([A-D])[.、．]/.exec(opt)
  return m ? m[1] : opt
}

const start = async () => {
  generating.value = true
  genError.value = ''
  try {
    const res = await adaptiveQuiz(diff.value === 'auto' ? '' : diff.value)
    sessionId.value = res.sessionId
    questions.value = res.questions
    difficulty.value = res.difficulty
    difficultyLabel.value = res.difficultyLabel
    weakTags.value = res.weakTags || []
    Object.keys(answers).forEach(k => delete answers[k])
    phase.value = 'quiz'
  } catch (e) {
    genError.value = e?.message || 'AI 出题繁忙，请稍后再试'
  } finally {
    generating.value = false
  }
}

const grade = async () => {
  const list = questions.value.filter(q => answers[q.no]).map(q => ({ no: q.no, answer: answers[q.no] }))
  if (list.length === 0) return
  grading.value = true
  try {
    result.value = await adaptiveGrade(sessionId.value, list)
    phase.value = 'result'
  } finally {
    grading.value = false
  }
}
</script>

<style scoped>
/* ============ AI 自适应出题官 ============ */
/* 内容区内部滚动；矮屏由 v-fit 整体等比缩小，不按视口高度逐项去挤 */
.ad-scroll { flex: 1; min-height: 0; overflow-y: auto; margin-right: -8px; padding-right: 8px; scrollbar-width: thin; }

/* 开始页 */
.mode-switch {
  align-self: center; display: inline-flex; gap: 2px; padding: 3px;
  border: 1px solid var(--st-line-2); border-radius: 999px; background: rgba(255, 255, 255, .04);
}
.mode-switch button {
  display: inline-flex; align-items: center; gap: 8px; min-height: 34px; padding: 0 18px;
  border: 0; border-radius: 999px; background: transparent; color: var(--st-mut);
  font-family: var(--serif); font-size: 12.5px; letter-spacing: .12em; cursor: pointer;
  transition: background-color .18s ease, color .18s ease;
}
.mode-switch button:hover { color: var(--st-ink); }
.mode-switch button.on { background: var(--st-a); color: #0d0a18; font-weight: 600; }
.sw-dot { width: 6px; height: 6px; border-radius: 50%; background: currentColor; opacity: .8; }
.start-desc { margin: 18px auto 0; max-width: 640px; color: var(--st-mut); font-family: var(--serif); font-size: 13px; line-height: 1.9; text-align: center; }

/* 三张玻璃难度卡：中缝一道高光，顶上一条本档颜色的光线 */
.tier-row { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px; align-items: end; margin: 30px 0 26px; padding: 0 6px; }
.tier-card {
  --tc: var(--st-b);
  position: relative; isolation: isolate; overflow: hidden;
  display: flex; flex-direction: column; align-items: flex-start; gap: 6px;
  min-height: 236px; padding: 20px 20px 14px;
  border: 1px solid var(--st-line); border-radius: 4px; text-align: left; cursor: pointer;
  background:
    linear-gradient(165deg, rgba(255, 255, 255, .07), transparent 42%),
    var(--st-card);
  -webkit-backdrop-filter: blur(14px); backdrop-filter: blur(14px);
  box-shadow: 0 1px 0 rgba(255, 255, 255, .06) inset, 0 30px 50px -34px rgba(0, 0, 0, 1);
  transition: transform var(--dur-block, 220ms) var(--ease-out), opacity var(--dur-fast) var(--ease-out);
}
.tier-card.c-easy { --tc: var(--green-deep); }
.tier-card.c-medium { --tc: var(--gold-ink); }
.tier-card.c-hard { --tc: var(--cinnabar); }
.tier-card::before { content: ""; position: absolute; inset: 0 auto 0 0; width: 100%; height: 2px; background: linear-gradient(90deg, transparent, var(--tc), transparent); opacity: .55; transition: opacity var(--dur-fast) var(--ease-out); }
.tier-sheen { position: absolute; inset: 0; z-index: -1; background: radial-gradient(120% 80% at 50% 120%, color-mix(in srgb, var(--tc) 16%, transparent), transparent 60%); opacity: 0; transition: opacity .18s ease; }
.tier-card:hover { border-color: var(--st-line-2); box-shadow: 0 1px 0 rgba(255, 255, 255, .08) inset, 0 36px 60px -34px rgba(0, 0, 0, 1); }
.tier-card:hover .tier-sheen { opacity: .6; }
/* 抬起：AI 定档时中间那张抬着（最常见落点）；自己选档时谁被选谁抬 */
.tier-row.mode-auto .tier-card:nth-child(2),
.tier-row:not(.mode-auto) .tier-card.on { transform: translateY(-2px); }
.tier-row.mode-auto .tier-card:nth-child(2)::before { opacity: 1; }
.tier-card.on { border-color: var(--tc); }
.tier-card.on::before { opacity: 1; }
.tier-card.on .tier-sheen { opacity: 1; }
.tier-no { color: var(--st-mut); font-size: 9px; letter-spacing: .24em; }
.tier-mark {
  position: absolute; right: 14px; top: 22px;
  display: grid; place-items: center; width: 44px; height: 44px;
  border: 1px solid var(--tc); border-radius: 3px; color: var(--tc); font-size: 24px; line-height: 1;
  transform: rotate(5deg); opacity: .5; transition: opacity .18s ease, transform .2s var(--ease-out);
}
.tier-card.on .tier-mark { opacity: 1; transform: rotate(-3deg) scale(1.08); }
.tier-name { margin-top: 6px; color: var(--st-ink); font-size: 24px; font-weight: 500; letter-spacing: .06em; line-height: 1.2; }
.tier-tag { color: var(--tc); font-size: 11px; letter-spacing: .2em; }
.tier-body { margin-top: 8px; color: var(--st-ink-3); font-family: var(--serif); font-size: 12.5px; line-height: 1.8; }
.tier-foot { margin-top: auto; padding-top: 10px; border-top: 1px solid var(--st-line); color: var(--st-mut); font-size: 9px; letter-spacing: .1em; }
.tier-card.on .tier-foot { color: var(--tc); }
.tier-card:focus-visible { outline: 2px solid var(--st-a); outline-offset: 4px; }

.go-row { display: flex; flex-direction: column; align-items: center; gap: 8px; }
.go-btn.el-button {
  position: relative; isolation: isolate; overflow: hidden;
  min-width: 260px; height: 52px; padding: 0 36px;
  border: 1px solid var(--st-b); border-radius: 2px;
  background: transparent; color: var(--st-b);
  font-family: var(--serif); font-size: 15px; letter-spacing: .22em; font-weight: 600;
  transition: color .28s ease, transform .18s ease;
}
.go-btn.el-button::before { content: ""; position: absolute; inset: 0; z-index: -1; background: var(--st-b); transform: scaleY(0); transform-origin: center bottom; transition: transform .18s var(--ease-out); }
.go-btn.el-button:hover:not(.is-disabled) { color: #1a1208; transform: translateY(-1px); }
.go-btn.el-button:hover:not(.is-disabled)::before { transform: scaleY(1); }
.go-btn.el-button:active { transform: translateY(0); }
.gen-error { color: #ff9f8a; font-family: var(--mono); font-size: 12px; letter-spacing: .04em; margin: 0; }

/* 答题页 */
.meta-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 16px; }
.diff-badge {
  font-family: var(--mono); font-size: 11px; letter-spacing: .1em; font-weight: 600;
  border: 1px solid var(--line); border-radius: var(--radius-sm); padding: 3px 12px;
  background: var(--paper); color: var(--ink);
}
.diff-badge.c-easy { background: var(--gold-soft); color: var(--gold-ink); }
.diff-badge.c-medium { background: var(--qing-soft); color: var(--qing-deep); }
.diff-badge.c-hard { background: var(--cinnabar-soft); color: var(--cinnabar-deep); }
.weak-chip {
  font-family: var(--mono); font-size: 11px; letter-spacing: .04em; color: var(--gold-ink);
  border: 1px dashed var(--gold); border-radius: var(--radius-sm); padding: 3px 10px; background: var(--paper);
}

.q-item { padding: 12px 0; border-top: 1px dashed var(--line-strong); }
.q-item:first-of-type { border-top: none; }
.q-stem { font-size: 14.5px; color: var(--ink); line-height: 1.6; font-weight: 600; margin-bottom: 8px; text-align: left; }
.q-opts { align-items: stretch; }
.q-opt { margin-right: 0; min-height: 30px; }
.q-no {
  display: inline-flex; align-items: center; justify-content: center;
  width: 22px; height: 22px; border-radius: var(--radius-sm); margin-right: 8px;
  border: 1px solid var(--green-deep); background: var(--green); color: var(--paper);
  font-family: var(--mono); font-size: 12px;
}
.q-opts { display: flex; flex-direction: column; gap: 6px; align-items: flex-start; }
.q-opt { margin-right: 0; }
.q-opts :deep(.el-radio__inner) { border: 1.5px solid var(--line-strong); }
.q-opts :deep(.el-radio__input.is-checked .el-radio__inner) { border-color: var(--green); background: var(--green); }
.q-opts :deep(.el-radio__input.is-checked + .el-radio__label) { color: var(--green-deep); font-weight: 600; }
.submit-row { display: grid; grid-template-columns: 1fr auto 1fr; align-items: center; gap: 14px; margin-top: 16px; padding-top: 16px; border-top: 1px solid var(--st-line); }
.submit-row > .el-button:last-child { justify-self: end; }
.submit-note { color: var(--st-mut); font-size: 10px; letter-spacing: .12em; }

/* 结果页：等宽分数 + 印章式对错标记 */
.result-head { display: flex; align-items: center; gap: 22px; padding: 6px 0 16px; }
.score-ring {
  flex: none; width: 104px; height: 104px; border-radius: var(--radius-sm);
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  border: 2px solid var(--ink); background: var(--gold-soft); color: var(--ink);
  box-shadow: var(--shadow-soft);
}
.score-ring b { font-family: var(--mono); font-size: 28px; line-height: 1.1; letter-spacing: .02em; }
.score-ring span { font-family: var(--mono); font-size: 10.5px; color: var(--gold-ink); letter-spacing: .12em; }
.score-ring.gold { border-color: var(--gold-ink); }
.score-ring.silver { border-color: var(--qing); background: var(--qing-soft); }
.score-ring.silver b { color: var(--qing-deep); }
.score-ring.bronze { border-color: var(--cinnabar); background: var(--cinnabar-soft); }
.score-points { font-family: var(--mono); font-size: 16px; color: var(--gold-ink); font-weight: 700; margin-bottom: 6px; }
.score-points.inspect { color: var(--muted); font-weight: 500; font-size: 13px; }
.next-diff { margin: 0 0 6px; font-size: 13px; color: var(--ink); }
.next-chip {
  border: 1px solid var(--line); background: var(--gold-soft); color: var(--gold-ink);
  border-radius: var(--radius-sm); padding: 4px 14px; font-size: 12.5px; font-weight: 600;
  cursor: pointer; font-family: var(--sans); box-shadow: var(--shadow-soft);
  transition: transform var(--dur-fast), box-shadow var(--dur-fast);
}
.next-chip:hover { border-color: var(--green); color: var(--green-deep); }
.mistake-hint { margin: 0; font-size: 12px; color: var(--muted); }

.r-scroll { padding-bottom: 4px; }
.r-item { border-top: 1px dashed var(--line-strong); padding: 12px 0; }
.r-stem { font-size: 14px; color: var(--ink); line-height: 1.6; font-weight: 500; }
.r-mark {
  display: inline-flex; align-items: center; justify-content: center;
  width: 20px; height: 20px; border-radius: var(--radius-sm); margin-right: 8px;
  font-family: var(--mono); font-size: 12px; font-weight: 700;
  border: 1.5px solid currentColor;
}
.r-item.ok .r-mark { color: var(--green-deep); background: var(--green-soft); }
.r-item.bad .r-mark { color: var(--cinnabar-deep); background: var(--cinnabar-soft); }
.r-ans { display: flex; gap: 12px; margin-top: 6px; font-family: var(--mono); font-size: 12px; flex-wrap: wrap; }
.ok-a { color: var(--green-deep); }
.bad-a { color: var(--cinnabar-deep); }
.r-analysis { margin: 6px 0 0; font-size: 12.5px; color: var(--muted); line-height: 1.7; }

.el-button.is-round { border-radius: var(--radius-sm); }

@media (max-width: 900px) {
  .tier-row { grid-template-columns: 1fr; margin: 22px 0 20px; }
  .tier-card { min-height: 0; }
  .tier-row.mode-auto .tier-card:nth-child(2), .tier-card.on { transform: none; }
  .submit-row { grid-template-columns: 1fr 1fr; }
  .submit-note { grid-column: 1 / -1; grid-row: 1; text-align: center; }
  .result-head { flex-direction: column; text-align: center; }
}
@media (prefers-reduced-motion: reduce) {
  .tier-card, .tier-mark, .mode-switch button, .go-btn.el-button, .go-btn.el-button::before { transition: none; }
}

/* ============================================================
   农时历：节气刻度、历页档位、历书结果页
   并修复纸境下三处对比度事故（深字压深底 / 浅粉字压宣纸）
   ============================================================ */
/* 定档开关：选中态墨绿底须配纸色字（原深字压深底仅 2.3:1） */
.mode-switch { border-color: var(--line-strong); background: rgba(253, 250, 241, .8); }
.mode-switch button { min-height: 44px; color: var(--muted); }
.mode-switch button:hover { color: var(--ink); }
.mode-switch button.on { background: var(--green-deep); color: var(--paper-warm); }
.mode-switch button:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.start-desc { color: var(--ink-3); }

/* 节气刻度条：历书页眉的时令标尺 */
.solar-strip {
  display: flex; justify-content: space-between; gap: 4px;
  max-width: 720px; margin: 20px auto 0; padding-top: 10px;
  border-top: 1px solid var(--line-strong);
  background: repeating-linear-gradient(90deg, var(--line-strong) 0 1px, transparent 1px 12.5%)
    top left / 100% 7px no-repeat;
}
.solar-strip span {
  flex: 1; text-align: center; color: var(--muted);
  font-family: var(--serif); font-size: 11px; letter-spacing: .22em;
}
.solar-strip span:nth-child(4) { color: var(--cinnabar-deep); font-weight: 700; }

/* 档位历页：宣纸格线 + 顶沿节气刻度 + 档字印 */
.tier-card {
  background:
    repeating-linear-gradient(180deg, transparent 0 27px, rgba(61, 81, 56, .07) 27px 28px),
    linear-gradient(165deg, var(--paper-warm), var(--paper) 78%);
  border-color: var(--line-strong);
  box-shadow: 0 16px 32px -26px rgba(33, 31, 25, .65);
}
.tier-card::before {
  height: 7px; opacity: 1;
  background: repeating-linear-gradient(90deg, var(--tc) 0 1.5px, transparent 1.5px 14px);
  -webkit-mask-image: linear-gradient(180deg, #000, transparent);
  mask-image: linear-gradient(180deg, #000, transparent);
}
.tier-card:hover { border-color: var(--tc); }
.tier-card.on { box-shadow: inset 0 0 0 1px var(--tc), 0 20px 38px -26px rgba(33, 31, 25, .7); }
.tier-no { color: var(--muted); }
.tier-name { color: var(--ink); }
.tier-body { color: var(--ink-3); }
.tier-foot { border-top-color: var(--line); color: var(--muted); }
.tier-mark { background: rgba(253, 250, 241, .75); }
.tier-card:focus-visible { outline-color: var(--cinnabar); }

/* 出题按钮：稻金墨字，浸染后纸色字（原深字压金墨仅 1.9:1） */
.go-btn.el-button { border-color: var(--gold-ink); color: var(--gold-ink); background: rgba(253, 250, 241, .6); }
.go-btn.el-button::before { background: var(--gold-ink); }
.go-btn.el-button:hover:not(.is-disabled) { color: var(--paper-warm); }
.go-btn.el-button:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
/* 报错：朱砂批注签（原浅粉字压宣纸仅 1.8:1） */
.gen-error {
  color: var(--cinnabar-deep); background: var(--cinnabar-soft);
  border: 1px dashed var(--cinnabar); border-radius: 2px; padding: 6px 14px;
}

/* 答题历页：题号如历日签，选项整行可点 */
.q-item { border-top: 1px solid var(--line); padding: 16px 4px; }
.q-no { background: var(--green-deep); color: var(--paper-warm); transform: rotate(-2deg); }
.diff-badge, .weak-chip { padding: 5px 12px; }
.q-opts { gap: 8px; width: 100%; }
.q-opt {
  width: 100%; min-height: 48px; margin-right: 0; padding: 6px 14px;
  border: 1px solid var(--line); border-radius: 2px; background: rgba(253, 250, 241, .65);
  transition: transform var(--dur-fast) var(--ease-out), opacity var(--dur-fast);
}
.q-opt:hover { transform: translateX(3px); border-color: var(--green); }
.q-opts :deep(.el-radio.is-checked) { border-color: var(--green-deep); background: var(--green-soft); box-shadow: inset 3px 0 0 var(--green-deep); }
.q-opts :deep(.el-radio__label) { color: var(--ink-2); font-family: var(--serif); line-height: 1.7; white-space: normal; }
.submit-row { border-top: 3px double var(--line-strong); }
.submit-note { color: var(--muted); }
.submit-row .el-button { min-height: 48px; }

/* 结果历书页：分数印 + 逐题历条 */
.score-ring { border: 2px solid var(--gold-ink); outline: 1px solid rgba(143, 106, 44, .45); outline-offset: 3px; transform: rotate(-2deg); }
.next-chip { min-height: 44px; padding: 0 18px; }
.next-chip:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.r-item { border-top: 1px solid var(--line); padding: 14px 4px 14px 14px; border-left: 3px solid var(--green); }
.r-item.bad { border-left-color: var(--cinnabar); background: linear-gradient(90deg, rgba(166, 51, 31, .05), transparent 55%); }
.r-mark { transform: rotate(-3deg); }
.r-analysis { margin-left: 28px; padding-left: 10px; border-left: 2px solid var(--gold); color: var(--ink-3); }

@media (max-width: 640px) {
  .solar-strip span { font-size: 10px; letter-spacing: .08em; }
  .solar-strip span:nth-child(even) { display: none; }
  .r-analysis { margin-left: 0; }
  .go-btn.el-button { min-width: min(260px, 100%); }
}
@media (prefers-reduced-motion: reduce) {
  .q-opt { transition: none; }
  .q-opt:hover { transform: none; }
}

/* ============================================================
   梯田分级 3D：三档如梯田台阶逐级升高，卡面等高线，
   选中档朱砂/稻金光晕脉冲，开关稻粒点亮
   ============================================================ */
.tier-row { perspective: 1300px; padding-bottom: 8px; }
/* 台阶：基础档在田脚，进阶抬一阶，高阶再抬一阶（margin 不与 tilt transform 打架） */
.tier-card:nth-child(1) { margin-bottom: 0; }
.tier-card:nth-child(2) { margin-bottom: 20px; }
.tier-card:nth-child(3) { margin-bottom: 40px; }
.tier-card {
  transform-style: preserve-3d;
  /* 等高线纹理：同心弧线从卡底漫上来，像俯瞰梯田 */
  background:
    repeating-radial-gradient(ellipse 160% 84% at 50% 124%,
      transparent 0 20px,
      color-mix(in srgb, var(--tc) 15%, transparent) 20px 21.5px,
      transparent 21.5px 42px,
      color-mix(in srgb, var(--tc) 10%, transparent) 42px 43.5px),
    repeating-linear-gradient(180deg, transparent 0 27px, rgba(61, 81, 56, .07) 27px 28px),
    linear-gradient(165deg, var(--paper-warm), var(--paper) 78%);
  /* 台阶立面：底部多层硬影，像田埂的土层 */
  box-shadow:
    0 4px 0 color-mix(in srgb, var(--tc) 34%, rgba(85, 64, 26, .5)),
    0 9px 0 rgba(85, 64, 26, .16),
    0 26px 40px -26px rgba(33, 31, 25, .7);
}
.tier-card:hover {
  box-shadow:
    0 4px 0 color-mix(in srgb, var(--tc) 45%, rgba(85, 64, 26, .5)),
    0 10px 0 rgba(85, 64, 26, .14),
    0 0 0 1px color-mix(in srgb, var(--tc) 55%, transparent),
    0 36px 52px -26px rgba(33, 31, 25, .75);
}
.tier-card.on {
  animation: tier-glow 2s ease-in-out infinite;
}
@keyframes tier-glow {
  0%, 100% {
    box-shadow:
      inset 0 0 0 1.5px var(--tc),
      0 4px 0 color-mix(in srgb, var(--tc) 45%, rgba(85, 64, 26, .5)),
      0 0 0 0 color-mix(in srgb, var(--tc) 42%, transparent),
      0 28px 44px -24px rgba(33, 31, 25, .75);
  }
  50% {
    box-shadow:
      inset 0 0 0 1.5px var(--tc),
      0 4px 0 color-mix(in srgb, var(--tc) 45%, rgba(85, 64, 26, .5)),
      0 0 26px 3px color-mix(in srgb, var(--tc) 38%, transparent),
      0 28px 44px -24px rgba(33, 31, 25, .75);
  }
}
.tier-card.on .tier-mark {
  box-shadow: 0 8px 18px -8px color-mix(in srgb, var(--tc) 80%, transparent);
}
/* 定档开关：选中侧稻粒点发光脉冲 */
.mode-switch button { transition: background-color .18s ease, color .18s ease, box-shadow var(--dur-fast), transform var(--dur-fast); }
.mode-switch button.on { box-shadow: 0 10px 20px -12px rgba(61, 81, 56, .9); }
.sw-dot { transition: transform var(--dur-fast) var(--ease-out), box-shadow var(--dur-fast), background var(--dur-fast); }
.mode-switch button.on .sw-dot {
  background: #e8c476;
  box-shadow: 0 0 9px rgba(232, 196, 118, .95);
  animation: sw-grain 1.7s ease-in-out infinite;
}
@keyframes sw-grain {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.55); }
}
/* 出题按钮：金光扫过 */
.go-btn.el-button:hover:not(.is-disabled) {
  box-shadow: 0 16px 30px -14px rgba(143, 106, 44, .85), 0 0 18px rgba(208, 165, 95, .4);
}
/* 答题选项：田埂牌 3D 侧翻浮起，选中镀金 */
.q-opts { perspective: 1000px; }
.q-opt {
  background:
    repeating-linear-gradient(180deg, transparent 0 9px, rgba(91, 115, 83, .06) 9px 10px),
    rgba(253, 250, 241, .72);
  box-shadow: 0 3px 0 rgba(85, 64, 26, .12);
}
.q-opt:hover {
  transform: perspective(800px) rotateY(-3.5deg) translateX(6px);
  border-color: var(--gold);
  box-shadow: 0 16px 28px -18px rgba(143, 106, 44, .8);
}
.q-opts :deep(.el-radio.is-checked) {
  border-color: var(--gold);
  background:
    repeating-linear-gradient(180deg, transparent 0 9px, rgba(208, 165, 95, .13) 9px 10px),
    linear-gradient(165deg, rgba(250, 238, 205, .95), rgba(238, 220, 175, .75));
  box-shadow: inset 3px 0 0 var(--cinnabar), 0 14px 26px -16px rgba(143, 106, 44, .85);
}
/* 结果：分数印浮起，逐题历条 hover 抬起，对错印章感 */
.score-ring { transform-style: preserve-3d; }
.r-item { transition: transform var(--dur-fast) var(--ease-out), box-shadow var(--dur-fast), background var(--dur-fast); }
.r-item:hover {
  transform: translateY(-2px);
  background: linear-gradient(90deg, rgba(250, 238, 205, .75), transparent 65%);
  box-shadow: 0 16px 28px -22px rgba(33, 31, 25, .8);
}
.r-item:hover .r-mark { transform: rotate(2deg) scale(1.18); }
.r-mark { transition: transform var(--dur-fast) var(--ease-out); }
.next-chip:hover { transform: translateY(-2px); box-shadow: 0 14px 24px -14px rgba(143, 106, 44, .85); }

@media (max-width: 900px) {
  .tier-card:nth-child(2), .tier-card:nth-child(3) { margin-bottom: 0; }
}
@media (prefers-reduced-motion: reduce) {
  .tier-card.on, .mode-switch button.on .sw-dot { animation: none; }
  .q-opt:hover, .r-item:hover, .next-chip:hover { transform: none; }
  .r-item, .r-mark, .mode-switch button, .sw-dot { transition: none; }
}

</style>
