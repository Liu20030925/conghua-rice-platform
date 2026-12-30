<template>
  <!-- 掌握度 / 周报 / 词云 / 学习画像收进同一纸本抽屉，首屏一屏读完档案 -->
  <StageDrawer :model-value="modelValue" @update:model-value="emit('update:modelValue', $event)" title="学习数据" kicker="LEARNING DATA · 数据" theme="paper-drawer" handle="学习数据" width="min(680px, 94vw)">
    <!-- AI 学习画像 -->
    <section class="learning-profile paper-sheet">
      <header class="sheet-heading profile-heading">
        <div><p class="paper-kicker">LEARNING PROFILE / 学习画像</p><h2>这一季，哪些知识已经抽穗</h2></div>
        <div class="profile-head-notes">
          <span v-if="isAdmin" class="inspect-chip">管理员巡检</span>
          <span class="mono">基于答题记录 · 千问大模型生成建议</span>
        </div>
      </header>

      <div v-if="profileLoading" class="p-loading" v-loading="true" element-loading-text="正在分析你的学习数据…" />
      <template v-else>
        <div v-if="!profile || profile.radar.length === 0" class="p-empty">
          <span class="empty-mark font-callig" aria-hidden="true">秧</span>
          <div><h3>画像还在等第一轮答题</h3><p>完成一册十题后，系统会按知识点生成掌握度画像和提升建议。</p><el-button type="primary" class="btn-ink" @click="$router.push('/quiz')">去答第一册 ↗</el-button></div>
        </div>

        <div v-else class="p-grid">
          <div class="p-radar"><EChart v-if="modelValue" :option="radarOption" height="300px" /></div>
          <div class="p-right">
            <div class="p-chips">
              <div class="chip-stat"><b class="font-display">{{ profile.totalAnswered }}</b><span>累计答题</span></div>
              <div class="chip-stat gold"><b class="font-display">{{ profile.accuracy }}%</b><span>正确率</span></div>
              <div class="chip-stat"><b class="font-display">{{ profile.qaCount }}</b><span>问答次数</span></div>
            </div>
            <div class="p-weak" v-if="profile.weakTags.length">
              <span class="weak-label mono">薄弱知识点 · 点一下去读档案</span>
              <div class="weak-chips">
                <button v-for="tag in profile.weakTags" :key="tag" type="button" class="weak-chip"
                  :title="`去档案里检索「${tag}」`" @click="router.push({ path: '/search', query: { q: tag } })">{{ tag }}<b aria-hidden="true">↗</b></button>
              </div>
              <div class="weak-path">
                <span class="path-label mono">补学路径 · 三步补上「{{ topWeak }}」</span>
                <div class="path-acts">
                  <button type="button" @click="router.push({ path: '/search', query: { q: topWeak } })"><em>一</em><span>读档案</span></button>
                  <button type="button" @click="router.push({ path: '/qa', query: { q: topWeak + '是什么？' } })"><em>二</em><span>问稻香</span></button>
                  <button type="button" @click="router.push('/quiz')"><em>三</em><span>练一轮</span></button>
                </div>
              </div>
            </div>
            <div class="p-advice" :class="{ degraded: !profile.adviceFromAi }">
              <span class="advice-badge">{{ profile.adviceFromAi ? 'AI 建议' : '通用建议' }}</span>
              <p>{{ profile.advice }}</p>
            </div>
          </div>
        </div>
      </template>
    </section>
    <el-card shadow="never" class="mastery-card fx-card">
      <template #header><div class="card-head"><span class="card-title font-display">掌握度 · 今天该练哪几个</span><span v-if="isAdmin" class="inspect-chip">管理员巡检</span><span class="head-sub">正确率 × 记忆衰减，计算每个知识点的复习时机</span></div></template>
      <div v-if="masteryLoading" class="p-loading" v-loading="true" element-loading-text="正在估算掌握度…" />
      <div v-else-if="!mastery.items || !mastery.items.length" class="m-empty">{{ mastery.note || '还没有答题记录，先练一轮再来看。' }}</div>
      <template v-else>
        <div class="m-stats">
          <div class="m-stat"><b class="font-display">{{ mastery.total }}</b><span>覆盖知识点</span></div>
          <div class="m-stat urgent"><b class="font-display">{{ mastery.dueToday }}</b><span>今天该复习</span></div>
          <div class="m-stat"><b class="font-display">{{ mastery.items[0].mastery }}</b><span>最弱一项 /100</span></div>
        </div>
        <ul class="m-list">
          <li v-for="item in mastery.items" :key="item.questionId">
            <span class="m-score" :class="{ low: item.mastery < 60 }">{{ item.mastery }}</span>
            <span class="m-bar"><i :style="{ width: item.mastery + '%' }" :class="{ low: item.mastery < 60 }"></i></span>
            <span class="m-stem" :title="item.stem">{{ item.stem }}</span>
            <span class="m-tag">{{ item.tag }}</span>
            <span class="m-due">{{ item.nextReviewInDays === 0 ? '今天' : item.nextReviewInDays + ' 天后' }}</span>
          </li>
        </ul>
        <p class="m-note">{{ mastery.model }}</p>
      </template>
    </el-card>

    <el-card shadow="never" class="weekly-card fx-card">
      <template #header><div class="card-head"><span class="card-title font-display">AI 学习周报</span><span v-if="isAdmin" class="inspect-chip">管理员巡检</span><span class="head-sub">{{ weekly.weekLabel || '本周' }}</span></div></template>
      <div v-if="weeklyLoading" class="p-loading" v-loading="true" element-loading-text="正在汇总本周数据…" />
      <template v-else>
        <div class="wk-stats">
          <div class="wk-stat"><b class="font-display">{{ weekly.stats?.answered ?? 0 }}</b><span>本周答题</span><i v-if="(weekly.stats?.delta ?? 0) !== 0" :class="weekly.stats.delta > 0 ? 'up' : 'down'">{{ weekly.stats.delta > 0 ? '↑' : '↓' }}{{ Math.abs(weekly.stats.delta) }} vs 上周</i></div>
          <div class="wk-stat gold"><b class="font-display">{{ weekly.stats?.accuracy ?? 0 }}%</b><span>正确率</span></div>
          <div class="wk-stat"><b class="font-display">{{ weekly.stats?.activeDays ?? 0 }}</b><span>活跃天数</span></div>
          <div class="wk-stat"><b class="font-display">{{ weekly.stats?.qaCount ?? 0 }}</b><span>提问次数</span></div>
        </div>
        <div class="wk-report" :class="{ degraded: !weekly.fromAi }"><span class="wk-badge">{{ weekly.fromAi ? 'AI 撰写' : '数据摘要' }}</span><p>{{ weekly.report || '暂无数据' }}</p></div>
      </template>
    </el-card>

    <el-card shadow="never" class="cloud-card fx-card">
      <template #header><div class="card-head"><span class="card-title font-display">我的稻米知识词云</span><span v-if="isAdmin" class="inspect-chip">管理员巡检</span><span class="head-sub">词越大越关心</span></div></template>
      <div v-if="cloudLoading" class="p-loading" v-loading="true" element-loading-text="正在分析你的兴趣…" />
      <EChart v-else-if="modelValue && cloudData.length" :option="cloudOption" height="250px" />
      <el-empty v-else-if="!cloudData.length" description="答题或提问后生成你的专属词云" :image-size="70" />
    </el-card>
  </StageDrawer>
</template>

<script setup>
import { computed, defineAsyncComponent } from 'vue'
import { useRouter } from 'vue-router'
import StageDrawer from './StageDrawer.vue'
/* ECharts（含词云扩展，见 EChart.vue）只在抽屉打开时才需要：异步组件 + v-if=modelValue 门控 */
const EChart = defineAsyncComponent(() => import('./EChart.vue'))

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  isAdmin: { type: Boolean, default: false },
  profile: { type: Object, default: null },
  profileLoading: { type: Boolean, default: false },
  mastery: { type: Object, default: () => ({ total: 0, dueToday: 0, items: [] }) },
  masteryLoading: { type: Boolean, default: false },
  weekly: { type: Object, default: () => ({}) },
  weeklyLoading: { type: Boolean, default: false },
  cloudData: { type: Array, default: () => [] },
  cloudLoading: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])
const router = useRouter()

const topWeak = computed(() => (props.profile?.weakTags || [])[0] || '')
const radarOption = computed(() => {
  const tags = props.profile?.radar || []
  return {
    tooltip: { confine: true },
    radar: {
      indicator: tags.map(tag => ({ name: tag.tag, max: 100 })),
      radius: '64%', splitNumber: 4,
      axisName: { color: '#443e30', fontSize: 12 },
      splitArea: { areaStyle: { color: ['rgba(91, 115, 83, .035)', 'rgba(143, 106, 44, .035)'] } },
      splitLine: { lineStyle: { color: 'rgba(33, 31, 25, .18)' } },
      axisLine: { lineStyle: { color: 'rgba(33, 31, 25, .18)' } }
    },
    series: [{
      type: 'radar', symbolSize: 5,
      data: [{
        value: tags.map(tag => tag.mastery), name: '掌握度',
        itemStyle: { color: '#a6331f' },
        lineStyle: { color: '#3d5138', width: 2 },
        areaStyle: { color: 'rgba(91, 115, 83, .2)' },
        label: { show: true, fontSize: 11, color: '#55401a', formatter: value => value.value + '%' }
      }]
    }]
  }
})

const cloudOption = computed(() => ({
  tooltip: { confine: true, formatter: item => `${item.name}：关注度 ${item.value}` },
  series: [{
    type: 'wordCloud', width: '96%', height: '92%', sizeRange: [13, 42],
    rotationRange: [-45, 45], rotationStep: 45, gridSize: 8,
    textStyle: {
      fontFamily: 'Noto Serif SC, serif',
      color: () => ['#3d5138', '#8f6a2c', '#a6331f', '#4a626b', '#55401a'][Math.floor(Math.random() * 5)]
    },
    data: props.cloudData
  }]
}))
</script>

<style scoped>
/* 与档案纸共用的纸面 / 标题样式（随模板一同搬入，原文照录） */
.paper-sheet { min-width: 0; padding: 22px 24px; background: rgba(253, 250, 241, .8); border: 1px solid var(--line); border-radius: 2px 12px 2px 12px; box-shadow: var(--shadow-soft); }
.sheet-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; padding-bottom: 14px; border-bottom: 2px solid var(--ink); }
.sheet-heading h2 { margin: 7px 0 0; color: var(--ink); font-family: var(--display); font-size: 20px; font-weight: 600; }
.sheet-heading > span { color: var(--muted); font-size: 9px; letter-spacing: .1em; }

/* ---------- 学习画像 ---------- */
.learning-profile { margin-top: 0; margin-bottom: 16px; }
.profile-heading { align-items: center; }
.profile-head-notes { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; justify-content: flex-end; }
.profile-head-notes > span { color: var(--muted); font-size: 9px; }
.inspect-chip { padding: 2px 8px; border: 1px solid var(--cinnabar); color: var(--cinnabar-deep) !important; font-size: 10px; white-space: nowrap; }
.p-loading { height: 260px; }
.p-empty { display: flex; align-items: center; justify-content: center; gap: 28px; min-height: 260px; padding: 28px; }
.empty-mark { display: grid; place-items: center; flex: none; width: 90px; height: 90px; border: 1px solid var(--line-strong); color: var(--green); font-size: 52px; transform: rotate(-3deg); }
.p-empty h3 { margin: 0; color: var(--ink); font-family: var(--display); font-size: 20px; }
.p-empty p { max-width: 520px; margin: 8px 0 18px; color: var(--muted); font-size: 13px; }
.p-grid { display: grid; grid-template-columns: minmax(0, 1.05fr) minmax(340px, .95fr); gap: 30px; align-items: center; padding-top: 20px; }
.p-radar { min-height: 300px; border-right: 1px solid var(--line); }
.p-right { display: flex; flex-direction: column; gap: 16px; }
.p-chips { display: grid; grid-template-columns: repeat(3, 1fr); border-block: 1px solid var(--line); }
.chip-stat { padding: 12px 8px; text-align: center; }
.chip-stat + .chip-stat { border-left: 1px solid var(--line); }
.chip-stat b { display: block; color: var(--green-deep); font-size: 24px; font-weight: 500; }
.chip-stat.gold b { color: var(--cinnabar-deep); }
.chip-stat span { color: var(--muted); font-size: 10px; }
.weak-label, .path-label { color: var(--muted); font-size: 9px; letter-spacing: .08em; }
.weak-chips { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 10px; }
.weak-chip { display: inline-flex; align-items: center; gap: 7px; min-height: 38px; padding: 0 12px; border: 1px solid rgba(166, 51, 31, .35); background: rgba(166, 51, 31, .04); color: var(--cinnabar-deep); font-size: 12px; cursor: pointer; }
.weak-chip:hover { background: var(--cinnabar); border-color: var(--cinnabar); color: var(--paper-warm); }
.weak-path { margin-top: 16px; padding-top: 14px; border-top: 1px dashed var(--line); }
.path-acts { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 10px; }
.path-acts button { display: inline-flex; align-items: center; gap: 7px; min-height: 40px; padding: 0 12px; border: 1px solid var(--line-strong); background: transparent; color: var(--ink); font-size: 11px; cursor: pointer; }
.path-acts button:hover { background: var(--ink); color: var(--paper-warm); }
.path-acts em { font-style: normal; color: var(--cinnabar); }
.p-advice, .wk-report { position: relative; padding: 17px 16px 13px; border: 1px solid rgba(143, 106, 44, .28); border-left: 3px solid var(--gold); background: rgba(241, 230, 203, .45); }
.advice-badge, .wk-badge { position: absolute; top: -10px; left: 12px; padding: 2px 9px; background: var(--gold-ink); color: var(--paper-warm); font-size: 9px; letter-spacing: .1em; }
.p-advice p, .wk-report p { margin: 4px 0 0; color: var(--ink-2); font-size: 12.5px; line-height: 1.85; white-space: pre-line; }
.p-advice.degraded, .wk-report.degraded { border-left-color: var(--muted); }
.p-advice.degraded .advice-badge, .wk-report.degraded .wk-badge { background: var(--green-deep); }

/* ---------- 抽屉里的掌握度 / 周报 / 词云 ---------- */
.card-head { display: flex; align-items: baseline; gap: 10px; flex-wrap: wrap; }
.card-title { color: var(--ink); font-size: 16px; }
.head-sub { color: var(--muted); font-size: 10px; }
.mastery-card, .weekly-card, .cloud-card { margin-bottom: 16px; }
.m-empty { padding: 24px 10px; color: var(--muted); text-align: center; }
.m-stats, .wk-stats { display: grid; grid-template-columns: repeat(3, 1fr); border-block: 1px solid var(--line); }
.wk-stats { grid-template-columns: repeat(4, 1fr); }
.m-stat, .wk-stat { padding: 12px 6px; text-align: center; }
.m-stat + .m-stat, .wk-stat + .wk-stat { border-left: 1px solid var(--line); }
.m-stat b, .wk-stat b { display: block; color: var(--green-deep); font-size: 23px; font-weight: 500; }
.m-stat.urgent b { color: var(--cinnabar-deep); }
.m-stat span, .wk-stat span { color: var(--muted); font-size: 9.5px; }
.wk-stat i { display: block; color: var(--muted); font-size: 9px; font-style: normal; }
.wk-stat i.up { color: var(--green-deep); }
.wk-stat i.down { color: var(--cinnabar-deep); }
.m-list { margin: 14px 0 0; padding: 0; list-style: none; }
.m-list li { display: grid; grid-template-columns: 36px 78px minmax(0, 1fr) auto auto; align-items: center; gap: 10px; min-height: 52px; border-bottom: 1px dashed var(--line); }
.m-score { color: var(--green-deep); font-family: var(--mono); }
.m-score.low { color: var(--cinnabar-deep); }
.m-bar { height: 3px; background: var(--line); }
.m-bar i { display: block; height: 100%; background: var(--green); transition: width .5s var(--ease-out); }
.m-bar i.low { background: var(--cinnabar); }
.m-stem { overflow: hidden; color: var(--ink-2); font-size: 11.5px; text-overflow: ellipsis; white-space: nowrap; }
.m-tag, .m-due { color: var(--muted); font-size: 9.5px; white-space: nowrap; }
.m-due { padding: 2px 6px; border: 1px solid var(--line); }
.m-note { margin: 12px 0 0; color: var(--muted); font-size: 10px; }
.wk-report { margin-top: 20px; }

@media (max-width: 1080px) {
  .p-grid { grid-template-columns: 1fr; }
  .p-radar { border-right: 0; border-bottom: 1px solid var(--line); }
}
@media (max-width: 680px) {
  .paper-kicker { justify-content: center; }
  .paper-sheet { padding: 18px 16px; }
  .sheet-heading, .profile-heading { flex-direction: column; }
  .profile-head-notes { justify-content: flex-start; }
  .p-empty { flex-direction: column; text-align: center; }
  .m-list li { grid-template-columns: 32px 58px minmax(0, 1fr); }
  .m-tag, .m-due { display: none; }
  .wk-stats { grid-template-columns: repeat(2, 1fr); }
}
@media (prefers-reduced-motion: reduce) {
  .empty-mark { transform: none; }
}

/* ===== 仓储账册（重设计追加）：双线账目 · 墨量条 · 补学签 ===== */
.paper-sheet,.mastery-card,.weekly-card,.cloud-card{position:relative;background:rgba(253,250,241,.94);border:1px solid var(--line-strong)}
.sheet-heading>span,.profile-head-notes>span{color:var(--ink-3);font-size:11px}
.head-sub{color:var(--ink-3);font-size:11.5px}
.p-chips,.m-stats,.wk-stats{border-block:3px double var(--line-strong);background:rgba(244,238,224,.65)}
.chip-stat span,.m-stat span,.wk-stat span{color:var(--ink-3);font-size:11px}
.wk-stat i{color:var(--ink-3);font-size:10.5px}
.weak-label,.path-label{color:var(--gold-ink);font-size:11px;font-weight:600}
.weak-chip{min-height:44px;background:var(--cinnabar-soft);font-weight:600}
.path-acts button{min-height:44px;font-size:12px;font-weight:600}
.path-acts em{color:var(--cinnabar-deep);font-weight:700}
.weak-chip:focus-visible,.path-acts button:focus-visible{outline:2px solid var(--cinnabar);outline-offset:2px}
.m-bar{height:10px;border:1px solid var(--ink-3);background:repeating-linear-gradient(90deg,transparent 0 calc(10% - 1px),rgba(33,31,25,.3) calc(10% - 1px) 10%),var(--paper-deep);overflow:hidden}
.m-bar i{background:linear-gradient(90deg,var(--green-deep),var(--gold-ink));transition:none}
.m-bar i.low{background:var(--cinnabar-deep)}
.m-stem{color:var(--ink-2);font-size:12.5px}
.m-tag,.m-due{color:var(--ink-3);font-size:11px}
.m-note{color:var(--ink-3);font-size:11.5px}
.empty-mark{color:var(--green-ink);border:2px solid var(--green-deep);background:var(--green-soft)}
.p-empty p{color:var(--ink-3)}
@media (prefers-reduced-motion:reduce){.m-bar i{transition:none}}

</style>
