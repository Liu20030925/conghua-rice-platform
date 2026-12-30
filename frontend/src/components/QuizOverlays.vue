<template>
  <StageDrawer :model-value="moreOpen" @update:model-value="emit('update:moreOpen', $event)" title="排行榜与锦囊" kicker="RANKING · 积分榜" theme="paper-drawer" handle="排行榜">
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

  <el-dialog append-to-body :model-value="resultDialog" @update:model-value="emit('update:resultDialog', $event)" title="本册答题结果" width="520px" class="quiz-result-dialog">
    <div class="result">
      <p class="paper-kicker">FIELD QUIZ / HARVEST · 丰收称粮</p>
      <!-- 杆秤：秤杆随得分倾斜，秤砣滑到斤两刻度 -->
      <div class="steelyard" aria-hidden="true">
        <svg viewBox="0 0 320 92">
          <path class="sy-post" d="M52 88V26M38 88h28" />
          <g class="sy-beam" :style="{ '--tilt': beamTilt + 'deg' }">
            <path class="sy-rod" d="M30 22H298" />
            <path class="sy-marks" d="M90 18v8M130 18v8M170 18v8M210 18v8M250 18v8" />
            <g class="sy-pan">
              <path class="sy-string" d="M52 22L34 52M52 22l18 30" />
              <path class="sy-dish" d="M28 52a24 9 0 0 0 48 0z" />
              <ellipse class="sy-grain" cx="52" cy="50" rx="17" ry="6" />
            </g>
            <g class="sy-weight" :style="{ transform: `translateX(${weightX}px)` }">
              <path class="sy-string" d="M0 22v14" />
              <path class="sy-bob" d="M-7 36h14l-3 16H-4z" />
            </g>
          </g>
        </svg>
        <span class="harvest-seal" aria-hidden="true">丰收</span>
      </div>
      <div class="score font-display">{{ result.totalScore }}<small>分</small></div>
      <p class="result-sub">答对 {{ result.correctCount }} / {{ result.totalCount }} 题 · 本局收粮 <b>{{ grainJin }} 斤</b>（每对一题一斤二两）</p>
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
      <el-button @click="emit('update:resultDialog', false)">查看本册</el-button>
      <el-button type="primary" @click="emit('reload')">再答一册</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed } from 'vue'
import StageDrawer from './StageDrawer.vue'

const props = defineProps({
  moreOpen: { type: Boolean, default: false },
  resultDialog: { type: Boolean, default: false },
  rank: { type: Array, default: () => [] },
  result: { type: Object, default: () => ({ items: [] }) },
  isAdmin: { type: Boolean, default: false }
})
/* 丰收称粮：每答对一题收一斤二两；秤砣位置与秤杆倾斜随正确率走 */
const grainJin = computed(() => ((props.result.correctCount || 0) * 1.2).toFixed(1).replace(/\.0$/, ''))
const ratio = computed(() => (props.result.totalCount ? (props.result.correctCount || 0) / props.result.totalCount : 0))
const weightX = computed(() => Math.round(96 + ratio.value * 176))
const beamTilt = computed(() => (2.5 - ratio.value * 5).toFixed(2))
const emit = defineEmits(['update:moreOpen', 'update:resultDialog', 'reload'])

const tips = [
  { title: '先读档案，再来作答', text: '题目围绕品种、农事、生态、加工与烹饪展开，日常阅读积累最有效。' },
  { title: '答错也有解析', text: '提交后会列出正确答案与解析，配合错题本继续复习。' },
  { title: '积分可以累计', text: '普通用户每次答题得分会累计并进入排行榜；管理员巡检不计分。' }
]
</script>

<style scoped>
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

/* ============================================================
   试田试炼场 · 判分落印：分数旁朱砂「判」印，逐题批注边栏
   ============================================================ */
.score { position: relative; display: table; margin-inline: auto; padding: 6px 34px 10px; border-bottom: 3px double var(--gold); }
.score-seal {
  position: absolute; top: 2px; right: -8px;
  display: grid; place-items: center; width: 34px; height: 34px;
  border: 2px solid var(--cinnabar); border-radius: 4px;
  color: var(--cinnabar-deep); background: rgba(246, 222, 210, .65);
  font-family: var(--serif); font-size: 17px; font-weight: 700;
  transform: rotate(7deg); box-shadow: inset 0 0 0 1px rgba(253, 250, 241, .8);
}
.result-sub { color: var(--ink-3); font-family: var(--serif); }
.result-item { padding-left: 12px; border-left: 3px solid var(--green); }
.result-item.wrong { border-left-color: var(--cinnabar); background: linear-gradient(90deg, rgba(166, 51, 31, .05), transparent 55%); }
.result-item-head b { padding: 2px 9px; border: 1px solid var(--green-deep); border-radius: 2px; background: var(--green-soft); }
.result-item.wrong .result-item-head b { border-color: var(--cinnabar); background: var(--cinnabar-soft); }
.result-item p { border-left-color: var(--gold); color: var(--ink-3); }

/* 排行榜牌：前三名次落印，锦囊步号朱砂签 */
.rank-item { min-height: 56px; }
.rank-item.top .rank-no {
  display: grid; place-items: center; width: 26px; height: 26px;
  border: 1.5px solid var(--cinnabar); border-radius: 3px;
  color: var(--cinnabar-deep); background: rgba(246, 222, 210, .6); transform: rotate(-3deg);
}
.rank-item:nth-child(1) .rank-no { border-color: var(--gold); color: var(--gold-ink); background: var(--gold-soft); }
.tip-row > b {
  display: grid; place-items: center; width: 24px; height: 24px; padding-top: 0;
  border: 1px solid var(--cinnabar); border-radius: 2px; color: var(--cinnabar-deep);
  background: rgba(246, 222, 210, .5); transform: rotate(-2deg);
}

/* 结果弹窗页脚按钮触控达标（弹窗挂 body，靠 :deep 穿透） */
:deep(.el-dialog__footer .el-button) { min-height: 44px; padding-inline: 20px; }

/* ===== 丰收称粮结算 ===== */
.steelyard { position: relative; margin: 10px auto 0; max-width: 360px; }
.steelyard svg { width: 100%; height: auto; display: block; overflow: visible; }
.sy-post { stroke: #55401a; stroke-width: 3; fill: none; stroke-linecap: round; }
.sy-beam { transform-origin: 52px 22px; animation: beam-settle 1.6s var(--ease-out) both; }
@keyframes beam-settle {
  0% { transform: rotate(calc(var(--tilt) * -2.2)); }
  45% { transform: rotate(calc(var(--tilt) * 1.7)); }
  72% { transform: rotate(calc(var(--tilt) * .6)); }
  100% { transform: rotate(var(--tilt)); }
}
.sy-rod { stroke: #8f6a2c; stroke-width: 3.5; stroke-linecap: round; }
.sy-marks { stroke: rgba(85, 64, 26, .55); stroke-width: 1.6; }
.sy-string { stroke: rgba(85, 64, 26, .7); stroke-width: 1.4; fill: none; }
.sy-dish { fill: #c9a45c; stroke: #8f6a2c; stroke-width: 1.4; }
.sy-grain { fill: #e8c476; }
.sy-weight { transition: transform 1.2s var(--ease-out); }
.sy-bob { fill: var(--cinnabar); stroke: var(--cinnabar-deep); stroke-width: 1.2; }
.harvest-seal {
  position: absolute; right: 2px; top: -4px;
  display: grid; place-items: center; width: 46px; height: 46px;
  border: 2.5px solid var(--cinnabar); border-radius: 5px;
  color: var(--cinnabar-deep); background: rgba(246, 222, 210, .75);
  font-family: var(--serif); font-size: 15px; font-weight: 700; line-height: 1.15;
  writing-mode: vertical-rl; letter-spacing: .12em;
  animation: harvest-stamp .55s var(--ease-out) .9s both;
}
@keyframes harvest-stamp {
  0% { transform: scale(2.4) rotate(-14deg); opacity: 0; }
  60% { transform: scale(.94) rotate(4deg); opacity: 1; }
  100% { transform: scale(1) rotate(6deg); opacity: 1; }
}
.result-sub b { color: var(--gold-ink); }
/* 逐题如粮袋签：对的金、错的朱砂批注 */
.result-item { border-radius: 3px; margin-bottom: 6px; }
@media (prefers-reduced-motion: reduce) {
  .sy-beam, .harvest-seal { animation: none; }
  .sy-weight { transition: none; }
}

/* ===== 层级收束：主角=称粮结果（秤+斤两大字）；解析列表退后 ===== */
.result .paper-kicker { font-size: 9px; letter-spacing: .16em; opacity: .8; }
.steelyard { max-width: 430px; margin-top: 14px; }
.harvest-seal { width: 52px; height: 52px; font-size: 17px; }
.score { margin-top: 8px; font-size: 88px; padding: 4px 40px 12px; }
.score small { font-size: 18px; }
.result-sub { margin: 12px 0 6px; font-size: 14px; }
.result-sub b { font-size: 22px; font-family: var(--display); }
.result-admin { font-size: 11px; margin-top: 10px; }
.result-list { margin-top: 22px; padding-top: 6px; border-top: 1px solid var(--line); }
.result-list::before {
  content: "逐题解析 · 批注"; display: block; margin-bottom: 4px;
  color: var(--muted); font-size: 10px; letter-spacing: .18em;
}
.result-item { padding: 8px 0 8px 10px; margin-bottom: 2px; opacity: .88; }
.result-item-head { gap: 9px; }
.result-item-head span { font-size: 9.5px; }
.result-item-head b { font-size: 10.5px; padding: 1px 7px; }
.result-item p { margin-top: 4px; font-size: 11.5px; line-height: 1.7; color: var(--muted); }
@media (max-width: 560px) {
  .score { font-size: 68px; }
  .steelyard { max-width: 320px; }
}
</style>
