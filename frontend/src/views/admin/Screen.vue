<template>
  <div class="screen">
    <header class="sc-head">
      <div class="sc-title">
        <span class="sc-kicker">CONGHUA RICE · OPERATION SCREEN</span>
        <h1 class="font-display">从化香米 · 运营总览</h1>
      </div>
      <div class="sc-meta">
        <span>{{ today }}</span>
        <button type="button" class="sc-refresh" :class="{ busy: loading }" @click="load">刷新</button>
      </div>
    </header>

    <section class="sc-kpis">
      <div v-for="k in kpis" :key="k.label" class="kpi">
        <b class="font-display">{{ k.value }}</b>
        <span>{{ k.label }}</span>
        <em>{{ k.note }}</em>
      </div>
    </section>

    <section class="sc-grid">
      <div class="panel wide">
        <div class="panel-head"><span>近 7 天访问趋势</span><em>VISIT</em></div>
        <EChart :option="visitOption" height="246px" />
      </div>
      <div class="panel">
        <div class="panel-head"><span>答题正确率</span><em>QUIZ</em></div>
        <EChart :option="accuracyOption" height="246px" />
      </div>
      <div class="panel">
        <div class="panel-head"><span>内容分类分布</span><em>CONTENT</em></div>
        <EChart :option="categoryOption" height="246px" />
      </div>
      <div class="panel wide">
        <div class="panel-head">
          <span>知识缺口 TOP</span>
          <em>GAP · 共 {{ gaps.gapCount ?? 0 }} 条</em>
        </div>
        <EChart :option="gapOption" height="246px" />
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import EChart from '../../components/EChart.vue'
import {
  adminDashboardOverview, adminDashboardCategoryStats,
  adminDashboardVisitTrend, adminDashboardQuizAccuracy, adminQaGaps
} from '../../api'

const overview = ref({})
const visitTrend = ref([])
const accuracy = ref({})
const categoryStats = ref([])
const gaps = ref({})
const loading = ref(false)

const today = computed(() => {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()} / ${pad(d.getMonth() + 1)} / ${pad(d.getDate())}`
})

const kpis = computed(() => [
  { label: '注册用户', value: overview.value.userCount ?? 0, note: 'USERS' },
  { label: '科普文章', value: overview.value.articleCount ?? 0, note: 'ARTICLES' },
  { label: '题库题目', value: overview.value.questionCount ?? 0, note: 'QUESTIONS' },
  { label: '知识库文档', value: overview.value.kbDocumentCount ?? 0, note: 'KB DOCS' },
  { label: '累计问答', value: overview.value.qaCount ?? 0, note: 'QA' },
  { label: '今日访问', value: overview.value.todayVisit ?? 0, note: 'VISIT TODAY' }
])

const axisStyle = {
  axisLine: { lineStyle: { color: 'rgba(242,236,221,.28)' } },
  axisLabel: { color: 'rgba(242,236,221,.72)', fontSize: 11 },
  splitLine: { lineStyle: { color: 'rgba(242,236,221,.1)' } }
}

const visitOption = computed(() => ({
  grid: { left: 8, right: 16, top: 18, bottom: 8, containLabel: true },
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: visitTrend.value.map(v => String(v.date).slice(5)), ...axisStyle },
  yAxis: { type: 'value', minInterval: 1, ...axisStyle },
  series: [{
    type: 'line',
    smooth: true,
    symbolSize: 5,
    data: visitTrend.value.map(v => v.count),
    lineStyle: { color: '#c9a35e', width: 2 },
    itemStyle: { color: '#c9a35e' },
    areaStyle: {
      color: {
        type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
        colorStops: [{ offset: 0, color: 'rgba(201,163,94,.32)' }, { offset: 1, color: 'rgba(201,163,94,0)' }]
      }
    }
  }]
}))

const accuracyOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, textStyle: { color: 'rgba(242,236,221,.72)' }, itemWidth: 10, itemHeight: 10 },
  series: [{
    type: 'pie',
    radius: ['46%', '68%'],
    center: ['50%', '44%'],
    label: { color: 'rgba(242,236,221,.9)', formatter: '{d}%' },
    labelLine: { lineStyle: { color: 'rgba(242,236,221,.4)' } },
    data: [
      { name: '正确', value: accuracy.value.correct ?? 0 },
      { name: '错误', value: accuracy.value.wrong ?? 0 }
    ],
    color: ['#7fa88c', '#c0553a']
  }]
}))

const categoryOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, type: 'scroll', textStyle: { color: 'rgba(242,236,221,.72)' }, itemWidth: 10, itemHeight: 10 },
  color: ['#7fa88c', '#c9a35e', '#6d8b99', '#c0553a', '#a2c2ac', '#e3d6b6'],
  series: [{
    type: 'pie',
    radius: ['38%', '62%'],
    center: ['50%', '42%'],
    data: categoryStats.value,
    label: { color: 'rgba(242,236,221,.9)', formatter: '{b} {c}', overflow: 'break', width: 76 },
    labelLine: { length: 8, length2: 6, lineStyle: { color: 'rgba(242,236,221,.35)' } }
  }]
}))

const gapOption = computed(() => {
  const rows = (gaps.value.gaps || []).slice(0, 6)
  return {
    grid: { left: 8, right: 32, top: 12, bottom: 8, containLabel: true },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'value', minInterval: 1, ...axisStyle },
    yAxis: {
      type: 'category',
      inverse: true,
      data: rows.map(r => r.question),
      ...axisStyle,
      axisLabel: { color: 'rgba(242,236,221,.72)', fontSize: 11, width: 150, overflow: 'truncate' }
    },
    series: [{
      type: 'bar',
      barWidth: 10,
      data: rows.map(r => r.count),
      itemStyle: { color: '#c0553a', borderRadius: [0, 4, 4, 0] },
      label: { show: true, position: 'right', color: 'rgba(242,236,221,.8)', fontSize: 11 }
    }]
  }
})

const load = async () => {
  loading.value = true
  try {
    const [ov, vt, ac, cs, gp] = await Promise.all([
      adminDashboardOverview(),
      adminDashboardVisitTrend(),
      adminDashboardQuizAccuracy(),
      adminDashboardCategoryStats(),
      adminQaGaps()
    ])
    overview.value = ov
    visitTrend.value = vt
    accuracy.value = ac
    categoryStats.value = cs
    gaps.value = gp
  } catch { /* request 已提示 */ }
  loading.value = false
}

onMounted(load)
</script>

<style scoped>
.screen {
  min-height: calc(100vh - 40px);
  padding: 22px 24px 26px;
  background: radial-gradient(60rem 30rem at 50% -10%, rgba(201, 163, 94, .14), transparent 70%),
    linear-gradient(180deg, #1b1912, #141309 70%);
  border: 1px solid rgba(201, 163, 94, .22);
  color: #f2ecdd;
}
.sc-head { display: flex; align-items: flex-end; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.sc-kicker { font-family: var(--mono); font-size: 10.5px; letter-spacing: .24em; color: rgba(242, 236, 221, .55); }
.sc-title h1 { margin: 6px 0 0; font-size: 30px; line-height: 1.2; color: #f7f2e4; letter-spacing: .04em; }
.sc-meta { display: flex; align-items: center; gap: 14px; font-family: var(--mono); font-size: 12px; color: rgba(242, 236, 221, .7); }
.sc-refresh {
  min-height: 34px; padding: 0 14px; cursor: pointer;
  border: 1px solid rgba(201, 163, 94, .5); background: transparent; color: #c9a35e;
  font-family: var(--mono); font-size: 11px; letter-spacing: .1em; transition: background-color var(--dur-hover), border-color var(--dur-hover), color var(--dur-hover);
}
.sc-refresh:hover { background: rgba(201, 163, 94, .14); }
.sc-refresh.busy { opacity: .5; }

.sc-kpis {
  margin-top: 18px; display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px;
}
.kpi {
  padding: 14px 14px 12px; border: 1px solid rgba(201, 163, 94, .22);
  background: rgba(242, 236, 221, .04); position: relative;
}
.kpi b { display: block; font-family: var(--mono); font-size: 26px; color: #f7f2e4; line-height: 1.15; }
.kpi span { display: block; margin-top: 4px; font-size: 12px; color: rgba(242, 236, 221, .78); }
.kpi em { display: block; margin-top: 6px; font-style: normal; font-family: var(--mono); font-size: 9.5px; letter-spacing: .16em; color: rgba(242, 236, 221, .42); }

.sc-grid { margin-top: 16px; display: grid; grid-template-columns: 1.5fr 1fr; gap: 14px; }
.panel { border: 1px solid rgba(201, 163, 94, .22); background: rgba(242, 236, 221, .03); padding: 12px 12px 6px; }
.panel.wide { grid-column: span 1; }
.panel-head {
  display: flex; align-items: baseline; justify-content: space-between;
  padding-bottom: 8px; margin-bottom: 4px;
  border-bottom: 1px dashed rgba(242, 236, 221, .18);
}
.panel-head span { font-size: 13.5px; color: #f2ecdd; letter-spacing: .04em; }
.panel-head em { font-style: normal; font-family: var(--mono); font-size: 9.5px; letter-spacing: .16em; color: rgba(242, 236, 221, .45); }

@media (max-width: 1200px) {
  .sc-kpis { grid-template-columns: repeat(3, 1fr); }
  .sc-grid { grid-template-columns: 1fr; }
}
@media (max-width: 640px) {
  .sc-kpis { grid-template-columns: repeat(2, 1fr); }
  .screen { padding: 16px; }
}
</style>
