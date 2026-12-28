<template>
  <div class="dashboard-page">
    <el-row :gutter="16">
      <el-col :span="4" v-for="c in cards" :key="c.label">
        <el-card class="stat">
          <div class="num">{{ c.value }}</div>
          <div class="label">{{ c.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card>
          <template #header>文章阅读 TOP10</template>
          <EChart :option="articleChartOption" height="360px" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>科普内容分类分布</template>
          <EChart :option="categoryChartOption" height="360px" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card>
          <template #header>近 7 天访问趋势</template>
          <EChart :option="visitChartOption" height="320px" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>答题正确率</template>
          <EChart :option="accuracyChartOption" height="320px" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import EChart from '../../components/EChart.vue'
import {
  adminDashboardOverview, adminDashboardArticleStats,
  adminDashboardCategoryStats, adminDashboardVisitTrend, adminDashboardQuizAccuracy
} from '../../api'

const overview = ref({})
const articles = ref([])
const categoryStats = ref([])
const visitTrend = ref([])
const accuracy = ref({})

const cards = computed(() => [
  { label: '用户数', value: overview.value.userCount ?? 0 },
  { label: '文章数', value: overview.value.articleCount ?? 0 },
  { label: '题目数', value: overview.value.questionCount ?? 0 },
  { label: '知识库文档', value: overview.value.kbDocumentCount ?? 0 },
  { label: '问答次数', value: overview.value.qaCount ?? 0 },
  { label: '今日访问', value: overview.value.todayVisit ?? 0 }
])

const articleChartOption = computed(() => ({
  grid: { left: 8, right: 40, top: 8, bottom: 8, containLabel: true },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  xAxis: { type: 'value' },
  yAxis: {
    type: 'category',
    inverse: true,
    data: articles.value.map(a => a.title),
    axisLabel: { width: 120, overflow: 'truncate' }
  },
  series: [{
    type: 'bar',
    data: articles.value.map(a => a.viewCount),
    itemStyle: { color: '#3a6b4f' },
    label: { show: true, position: 'right' }
  }]
}))

const categoryChartOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, type: 'scroll' },
  color: ['#3a6b4f', '#a8781f', '#3d5a66', '#c23b22', '#6a8f78', '#c3d6c9', '#97b3a1', '#6f5212'],
  series: [{
    type: 'pie',
    radius: ['40%', '65%'],
    center: ['50%', '44%'],
    data: categoryStats.value,
    label: { formatter: '{b}: {c}', overflow: 'break', width: 90 },
    labelLine: { length: 10, length2: 8 }
  }]
}))

const visitChartOption = computed(() => ({
  grid: { left: 8, right: 16, top: 24, bottom: 8, containLabel: true },
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: visitTrend.value.map(v => v.date.slice(5)) },
  yAxis: { type: 'value', minInterval: 1 },
  series: [{
    type: 'line',
    smooth: true,
    data: visitTrend.value.map(v => v.count),
    areaStyle: { opacity: 0.2 },
    itemStyle: { color: '#3a6b4f' }
  }]
}))

const accuracyChartOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0 },
  series: [{
    type: 'pie',
    radius: '60%',
    data: [
      { name: '正确', value: accuracy.value.correct ?? 0 },
      { name: '错误', value: accuracy.value.wrong ?? 0 }
    ],
    color: ['#3a6b4f', '#9c2c15']
  }]
}))

onMounted(async () => {
  overview.value = await adminDashboardOverview()
  articles.value = await adminDashboardArticleStats()
  categoryStats.value = await adminDashboardCategoryStats()
  visitTrend.value = await adminDashboardVisitTrend()
  accuracy.value = await adminDashboardQuizAccuracy()
})
</script>

<style scoped>
/* 统计卡：直角 + mono 大数字 + 轻阶梯错位（管理端唯一允许的版式花活） */
.stat { text-align: center; animation: rise-in 260ms var(--ease-out) both; }
.stat :deep(.num), .num {
  font-family: var(--mono);
  font-size: 32px; font-weight: 600;
  font-variant-numeric: tabular-nums;
  color: var(--ink-strong); letter-spacing: .02em;
}
.label { color: var(--muted); font-size: 12px; margin-top: 6px; white-space: nowrap; letter-spacing: .06em; }
/* 第二列轻阶梯 */
.el-row :deep(.el-col:nth-child(even)) .stat { margin-top: 24px; }
.stat:nth-child(1) { animation-delay: 0ms; }
.el-row :deep(.el-col:nth-child(2)) .stat { animation-delay: 20ms; }
.el-row :deep(.el-col:nth-child(3)) .stat { animation-delay: 40ms; }
.el-row :deep(.el-col:nth-child(4)) .stat { animation-delay: 60ms; }
.el-row :deep(.el-col:nth-child(5)) .stat { animation-delay: 60ms; }
.el-row :deep(.el-col:nth-child(6)) .stat { animation-delay: 80ms; }

@media (max-width: 1000px) {
  .dashboard-page > .el-row:first-child :deep(.el-col) { flex: 0 0 33.3333%; max-width: 33.3333%; margin-bottom: 16px; }
  .dashboard-page > .el-row:not(:first-child) :deep(.el-col) { flex: 0 0 100%; max-width: 100%; }
}
@media (max-width: 640px) {
  .dashboard-page > .el-row:first-child :deep(.el-col) { flex: 0 0 100%; max-width: 100%; }
  .el-row :deep(.el-col:nth-child(even)) .stat { margin-top: 0; }
}
</style>
