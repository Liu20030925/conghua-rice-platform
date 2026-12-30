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
      <p class="paper-kicker">FIELD QUIZ / RESULT</p>
      <div class="score font-display">{{ result.totalScore }}<small>分</small><span class="score-seal" aria-hidden="true">判</span></div>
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
      <el-button @click="emit('update:resultDialog', false)">查看本册</el-button>
      <el-button type="primary" @click="emit('reload')">再答一册</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import StageDrawer from './StageDrawer.vue'

defineProps({
  moreOpen: { type: Boolean, default: false },
  resultDialog: { type: Boolean, default: false },
  rank: { type: Array, default: () => [] },
  result: { type: Object, default: () => ({ items: [] }) },
  isAdmin: { type: Boolean, default: false }
})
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
</style>
