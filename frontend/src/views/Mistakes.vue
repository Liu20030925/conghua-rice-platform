<template>
  <div class="page-container mistakes-page paper-page" v-fit>
    <ChapterRail no="03" title="订正" />

    <PageBar kicker="MISTAKE BOOK · 错题本" title="错题本" mark="错"
      v-gather="{ dir: 'down', fx: 'fly' }">
      <template #desc>答错的题自动归档 · AI 讲透错因 · 订正后自动移出</template>
      <template #tools>
        <template v-if="total > 0">
          <button class="st-btn" @click="moreOpen = true">错情统计 ▸</button>
          <button class="mk-btn" @click="$router.push('/adaptive')">AI 自适应重练 →</button>
          <button class="mk-btn ghost" @click="$router.push('/qa')">问稻香 AI →</button>
        </template>
      </template>
    </PageBar>

    <template v-if="!loading && total > 0">
      <!-- 聚光签牌：按知识点排成一排，当前那张站在光下放大，两侧依次缩小退后 -->
      <div class="st-stats mk-stats" v-gather="{ dir: 'up', fx: 'fly' }">
        <div class="st-stat" v-tilt="{ max: 7, lift: 6 }"><b class="font-display" data-depth style="--depth:22px">{{ total }}</b><span>待订正的错题</span></div>
        <div class="st-stat" v-tilt="{ max: 7, lift: 6 }"><b class="font-display" data-depth style="--depth:22px">{{ groups.length }}</b><span>涉及知识点</span></div>
        <div class="st-stat" v-tilt="{ max: 7, lift: 6 }"><b class="font-display" data-depth style="--depth:22px">{{ groups[0]?.tag || '—' }}</b><span>错得最多的知识点</span></div>
      </div>

      <div class="spot-stage" role="tablist" aria-label="按知识点选择错题" v-gather="{ dir: 'up', fx: 'fly', delay: 80 }">
        <span class="spot-beam" aria-hidden="true"></span>
        <button v-for="(g, i) in groups" :key="g.tag" type="button" role="tab" class="spot-tag"
          :class="{ on: i === cur, edge: slot(i).off > 2 }" :style="slot(i).style" :aria-selected="i === cur" :tabindex="i === cur ? 0 : -1"
          :disabled="slot(i).off > 2" @click="cur = i" @keydown.left.prevent="prev" @keydown.right.prevent="next">
          <span class="sp-no mono">{{ String(i + 1).padStart(2, '0') }}</span>
          <b class="sp-name">{{ g.tag }}</b>
          <span class="sp-count mono">{{ g.count }} 题</span>
          <span class="sp-meter" aria-hidden="true"><i :style="{ width: Math.round(g.count / total * 100) + '%' }"></i></span>
        </button>
        <button type="button" class="spot-arrow left" aria-label="上一个知识点" :disabled="groups.length < 2" @click="prev">←</button>
        <button type="button" class="spot-arrow right" aria-label="下一个知识点" :disabled="groups.length < 2" @click="next">→</button>
        <span class="spot-pager mono">{{ cur + 1 }} / {{ groups.length }}</span>
      </div>

      <!-- 当前知识点的错题：卡内滚动，页脚始终留在屏内 -->
      <section class="mk-panel fx-card" aria-live="polite" v-gather="{ dir: 'up', fx: 'fly', delay: 140 }">
        <header class="mg-head">
          <span class="mg-seal" aria-hidden="true">批</span>
          <span class="mg-tag">{{ current.tag }}</span>
          <span class="mg-count">{{ current.count }} 题</span>
          <span class="mg-note">在闯关或自适应里答对同一题，它会自动移出错题本</span>
        </header>
        <div class="mk-scroll" data-fit-cap="270">
          <div v-for="m in current.items" :key="m.questionId" class="mk-item">
            <div class="mk-stem">{{ m.stem }}</div>
            <div class="mk-answers">
              <span class="ans wrong">你的答案：{{ m.userAnswer || '未记录' }}</span>
              <span class="ans right">正确答案：{{ m.correctAnswer }}</span>
              <span class="mk-time">{{ m.time }}</span>
            </div>
            <p v-if="m.analysis" class="mk-analysis">{{ m.analysis }}</p>
            <div class="mk-foot">
              <button class="ai-exp-btn" :class="{ open: opened[m.questionId] }" @click="toggleExplain(m)">
                {{ opened[m.questionId] ? '收起 AI 讲解' : 'AI 讲解错因' }}
                <span class="exp-arrow" aria-hidden="true">{{ opened[m.questionId] ? '▲' : '▼' }}</span>
              </button>
            </div>
            <div v-if="opened[m.questionId]" class="explain-box">
              <span class="exp-tag" v-if="explains[m.questionId]?.fromAi">AI 讲解</span>
              <p v-if="explains[m.questionId]">{{ explains[m.questionId].explanation }}</p>
              <span v-else class="exp-loading">AI 正在分析你的错因…</span>
            </div>
          </div>
        </div>
      </section>
    </template>

    <el-empty v-else-if="!loading" :description="loadError ? '错题本暂时取不到，请稍后重试' : '暂无错题，太棒了！去答题闯关检验一下吧'" :image-size="110">
      <el-button v-if="loadError" type="primary" round @click="loadMistakes">重新加载</el-button>
      <el-button v-else type="primary" round @click="$router.push('/quiz')">去答题闯关</el-button>
    </el-empty>

    <!-- 覆盖式侧栏：按知识点错情统计（ECharts 横向柱）+ 练习入口 -->
    <StageDrawer v-model="moreOpen" title="错情统计" kicker="ERROR ANALYSIS · 错情" theme="paper-drawer" handle="错情统计">
      <section class="sd-sec">
        <p class="sd-sec-t">按知识点分布 <b>共 {{ total }} 题</b></p>
        <EChart v-if="moreOpen && groups.length" :option="tagOption" :height="Math.max(120, groups.length * 34 + 30) + 'px'" />
        <p v-else-if="!groups.length" class="sd-note">还没有错题记录。</p>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">按知识点浏览 <b>点击展开讲解</b></p>
        <button v-for="(g, i) in groups" :key="g.tag" type="button" class="sd-row" @click="moreOpen = false; focusGroup(g.tag)">
          <b>{{ String(i + 1).padStart(2, '0') }}</b><span>{{ g.tag }}</span><em>{{ g.count }} 题</em>
        </button>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">怎么用错题本</p>
        <p class="sd-note">每道错题点「AI 讲解错因」会生成针对你这次作答的讲解；在答题闯关或自适应出题里答对同一题后，它会自动从错题本移出。建议先看错得最多的知识点，用「AI 自适应重练」针对性补一轮。</p>
      </section>
      <section class="sd-sec">
        <button class="st-btn gold" @click="$router.push('/adaptive')">AI 自适应重练 →</button>
        <button class="st-btn" @click="$router.push('/qa')">问稻香 AI →</button>
      </section>
    </StageDrawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, defineAsyncComponent, onMounted, watch } from 'vue'
import { mistakeList, mistakeExplain } from '../api'
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'
import StageDrawer from '../components/StageDrawer.vue'
/* ECharts 只在侧栏打开时才需要：异步组件 + v-if=moreOpen 门控 */
const EChart = defineAsyncComponent(() => import('../components/EChart.vue'))

const moreOpen = ref(false)
/* 侧栏：按知识点错情（横向柱，数据就是分组结果） */
const tagOption = computed(() => ({
  backgroundColor: 'transparent',
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, backgroundColor: '#fdfaf1', borderColor: '#a6331f', textStyle: { color: '#211f19', fontSize: 12 } },
  grid: { left: 8, right: 36, top: 4, bottom: 4, containLabel: true },
  xAxis: { type: 'value', minInterval: 1, show: false, max: (v) => Math.max(v.max + 0, 1) },
  yAxis: {
    type: 'category', inverse: true, data: groups.value.map((g) => g.tag),
    axisLine: { show: false }, axisTick: { show: false },
    axisLabel: { color: '#443e30', fontSize: 11, width: 120, overflow: 'truncate', formatter: (v) => v.length > 9 ? v.slice(0, 9) + '…' : v }
  },
  series: [{
    type: 'bar', barWidth: 10, data: groups.value.map((g) => g.count),
    label: { show: true, position: 'right', color: '#8f6a2c', fontSize: 11, formatter: '{c} 题' },
    itemStyle: { borderRadius: 2, color: { type: 'linear', x: 0, y: 0, x2: 1, y2: 0, colorStops: [{ offset: 0, color: '#702315' }, { offset: 1, color: '#a6331f' }] } },
    emphasis: { itemStyle: { color: '#8f6a2c' } }
  }],
  animationDuration: 260, animationEasing: 'cubicOut'
}))
const groups = ref([])
const loading = ref(true)
const loadError = ref(false)
const opened = reactive({})
const explains = reactive({})
const total = computed(() => groups.value.reduce((s, g) => s + g.count, 0))

/* 聚光签牌轮播：cur 是站在光下的那张；其余按与它的距离排开 */
const cur = ref(0)
const current = computed(() => groups.value[cur.value] || { tag: '', count: 0, items: [] })
const prev = () => { if (groups.value.length) cur.value = (cur.value - 1 + groups.value.length) % groups.value.length }
const next = () => { if (groups.value.length) cur.value = (cur.value + 1) % groups.value.length }
/* 第 i 张：off = 离光心的张数（0 就是在光下），style 直接写内联位移与缩放 */
const slot = (i) => {
  const sign = i - cur.value
  const off = Math.abs(sign)
  return {
    off,
    style: {
      transform: `translate(-50%, -50%) translate(${sign * 172}px, ${off * 12}px) scale(${Math.max(0.62, 1 - off * 0.12)})`,
      opacity: off > 2 ? 0 : 1 - off * 0.26,
      zIndex: 20 - off
    }
  }
}
watch(groups, () => { cur.value = 0 })

/* 从侧栏点某知识点：把它转到光下，并顺手展开第一题的讲解 */
const focusGroup = (tag) => {
  const i = groups.value.findIndex((g) => g.tag === tag)
  if (i < 0) return
  cur.value = i
  const first = groups.value[i]?.items?.[0]
  if (first && !opened[first.questionId]) toggleExplain(first)
}

const toggleExplain = async (m) => {
  const id = m.questionId
  opened[id] = !opened[id]
  if (opened[id] && !explains[id]) {
    explains[id] = null
    try {
      explains[id] = await mistakeExplain(id)
    } catch {
      explains[id] = { explanation: 'AI 讲解暂时不可用，可先看解析或到问答页追问。', fromAi: false }
    }
  }
}

const loadMistakes = async () => {
  loading.value = true
  loadError.value = false
  try {
    groups.value = await mistakeList()
  } catch {
    loadError.value = true
  } finally {
    loading.value = false
  }
}
onMounted(loadMistakes)
</script>

<style scoped>
/* ============ 错题本：聚光签牌轮播 + 当前知识点的错题卡 ============ */
/* 一屏：签牌一排 + 一张错题卡；卡内滚动，页脚始终在屏内。矮屏由 v-fit 整体等比缩小 */
.mk-stats { flex: none; margin: 2px 0 6px; }
.spot-stage { position: relative; flex: none; display: flex; align-items: center; justify-content: center; height: 176px; margin: 0 auto 8px; max-width: 980px; }
/* 顶上打下来的一束光 + 脚下一条台面线 */
.spot-beam { position: absolute; inset: -10px 0 0; pointer-events: none;
  background:
    radial-gradient(ellipse 22% 100% at 50% 0, rgba(255, 208, 160, .26), transparent 72%),
    radial-gradient(ellipse 46% 60% at 50% 100%, rgba(255, 159, 138, .12), transparent 70%); }
.spot-stage::after { content: ""; position: absolute; left: 8%; right: 8%; bottom: 10px; height: 1px; background: linear-gradient(90deg, transparent, var(--st-line-2), transparent); }
.spot-tag {
  position: absolute; left: 50%; top: 50%;
  display: flex; flex-direction: column; align-items: flex-start; gap: 4px;
  width: 168px; height: 104px; padding: 12px 14px 12px;
  border: 1px solid var(--st-line); border-radius: 4px; text-align: left; cursor: pointer;
  background:
    linear-gradient(165deg, rgba(255, 255, 255, .07), transparent 46%),
    var(--st-card);
  -webkit-backdrop-filter: blur(12px); backdrop-filter: blur(12px);
  box-shadow: 0 1px 0 rgba(255, 255, 255, .05) inset, 0 30px 50px -34px rgba(0, 0, 0, 1);
  transition: transform .2s var(--ease-out), opacity .2s ease, border-color .18s ease, box-shadow .2s ease;
}
.spot-tag.on { border-color: var(--st-a); box-shadow: 0 1px 0 rgba(255, 255, 255, .08) inset, 0 0 0 1px rgba(255, 159, 138, .25), 0 34px 56px -30px rgba(0, 0, 0, 1); }
.spot-tag.edge { pointer-events: none; }
.spot-tag:focus-visible { outline: 2px solid var(--st-a); outline-offset: 4px; }
.sp-no { color: var(--st-mut); font-size: 9px; letter-spacing: .24em; }
.spot-tag.on .sp-no { color: var(--st-a); }
.sp-name { max-width: 100%; color: var(--st-ink); font-family: var(--display); font-size: 17px; font-weight: 600; line-height: 1.25; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sp-count { margin-left: auto; color: var(--st-b); font-size: 10px; }
.sp-meter { align-self: stretch; height: 2px; margin-top: 4px; background: var(--st-line); }
.sp-meter i { display: block; height: 100%; background: var(--st-a); }
.spot-arrow {
  position: absolute; top: 50%; z-index: 30; display: grid; place-items: center;
  width: 36px; height: 36px; margin-top: -18px;
  border: 1px solid var(--st-line-2); border-radius: 50%; background: rgba(9, 18, 28, .7); color: var(--st-ink-2);
  font-family: var(--mono); font-size: 14px; cursor: pointer;
  transition: border-color var(--dur-fast), color var(--dur-fast), transform var(--dur-fast);
}
.spot-arrow.left { left: calc(50% - 300px); }
.spot-arrow.right { right: calc(50% - 300px); }
.spot-arrow:hover:not(:disabled) { border-color: var(--st-a); color: var(--st-ink); transform: scale(1.06); }
.spot-arrow:disabled { opacity: .3; cursor: not-allowed; }
.spot-pager { position: absolute; right: 0; bottom: 6px; color: var(--st-mut); font-size: 10px; letter-spacing: .16em; }

/* 当前知识点的错题卡 */
.mk-panel { flex: 1; min-height: 0; display: flex; flex-direction: column; padding: 14px 20px 6px; border: 1px solid var(--st-line); border-radius: 4px;
  background: var(--st-card); -webkit-backdrop-filter: blur(12px); backdrop-filter: blur(12px); }
.mk-scroll { flex: 1; min-height: 0; overflow-y: auto; margin-right: -10px; padding-right: 10px; scrollbar-width: thin; }
.mg-head { display: flex; align-items: center; gap: 10px; margin-bottom: 6px; }
.mg-tag { font-family: var(--sans); font-size: 12px; font-weight: 600; letter-spacing: .06em; color: var(--st-b); background: rgba(255, 208, 160, .08); border: 1px solid var(--st-line-2); border-radius: 2px; padding: 3px 14px; }
.mg-count { font-family: var(--mono); font-size: 11px; color: var(--st-b); border: 1px solid var(--st-line); border-radius: 2px; padding: 3px 10px; }
.mg-note { margin-left: auto; color: var(--st-mut); font-family: var(--serif); font-size: 11.5px; }

.mk-stats .st-stat b { font-size: 22px; }

.mk-btn {
  border: 1.5px solid var(--ink); background: var(--paper); color: var(--ink);
  border-radius: var(--radius-sm); padding: 7px 16px; font-size: 13px; font-weight: 500;
  cursor: pointer; font-family: var(--sans); box-shadow: var(--shadow-soft);
  transition: transform var(--dur-fast), box-shadow var(--dur-fast), background var(--dur-fast);
}
.mk-btn:hover { background: var(--green-soft); border-color: var(--green); }
.mk-btn:active { transform: translateY(1px); }
.mk-btn.ghost { border-color: var(--line-strong); background: transparent; box-shadow: none; }
.mk-btn.ghost:hover { border-color: var(--green); background: var(--green-soft); }
.mg-head { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.mg-tag {
  font-family: var(--sans); font-size: 12px; font-weight: 600; letter-spacing: .06em;
  color: var(--green-deep); background: var(--green-soft);
  border: 1px solid var(--line); border-radius: var(--radius-sm); padding: 3px 14px;
}
.mg-count { font-family: var(--mono); font-size: 11px; color: var(--gold-ink); background: var(--gold-soft); border: 1px solid var(--line-strong); border-radius: var(--radius-sm); padding: 3px 10px; }

.mk-item { border-top: 1px dashed var(--line-strong); padding: 14px 2px; }
.mk-stem { font-size: 14.5px; color: var(--ink); line-height: 1.6; font-weight: 600; }
.mk-answers { display: flex; gap: 10px; flex-wrap: wrap; margin-top: 8px; align-items: center; }
.ans { font-family: var(--mono); font-size: 12px; border-radius: var(--radius-sm); padding: 3px 10px; border: 1px solid var(--line); }
.ans.wrong { background: var(--cinnabar-soft); color: var(--cinnabar-deep); text-decoration: line-through; text-decoration-color: rgba(194, 59, 34, .6); }
.ans.right { background: var(--green-soft); color: var(--green-deep); }
.mk-time { font-family: var(--mono); font-size: 11.5px; color: var(--muted); margin-left: auto; }
.mk-analysis { margin: 8px 0 0; font-size: 12.5px; color: var(--muted); line-height: 1.7; }
.mk-foot { margin-top: 10px; }
.ai-exp-btn {
  background: none; border: none; cursor: pointer; padding: 2px 0;
  font-size: 13px; color: var(--green-deep); font-family: var(--sans); font-weight: 600; letter-spacing: .04em;
  display: inline-flex; align-items: center; gap: 6px;
  border-bottom: 1px solid var(--green);
  transition: color var(--dur-fast), border-color var(--dur-fast);
}
.ai-exp-btn:hover { color: var(--green); border-color: var(--green); }
.exp-arrow { font-size: 10px; }

/* AI 讲解：纸底 + 朱红竖线 + 等宽标签 */
.explain-box {
  margin-top: 10px; background: var(--paper);
  border: 1px solid var(--line); border-left: 3px solid var(--gold);
  border-radius: var(--radius-sm); box-shadow: var(--shadow-soft); padding: 12px 14px;
  animation: exp-in .24s var(--ease-out);
}
@keyframes exp-in { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: none; } }
.exp-tag {
  display: inline-block; font-family: var(--sans); font-size: 10px; font-weight: 700;
  letter-spacing: .18em; color: var(--qing-deep);
  border: 1px solid var(--qing); border-radius: var(--radius-sm);
  padding: 1px 8px; margin-bottom: 6px;
}
.explain-box p { margin: 0; font-size: 13px; color: var(--ink); line-height: 1.8; white-space: pre-wrap; }
.exp-loading { font-family: var(--mono); font-size: 12px; color: var(--muted); letter-spacing: .1em; }

.el-button.is-round { border-radius: var(--radius-sm); }

@media (max-width: 900px) {
  .spot-stage { height: 150px; }
  .spot-tag { width: 142px; height: 96px; }
  .spot-arrow.left { left: 0; }
  .spot-arrow.right { right: 0; }
  .mg-note { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .spot-tag, .spot-arrow, .sp-meter i { transition: none; }
}

/* ============================================================
   批注本：朱批红、订正痕、批注边栏、批改作业纸
   ============================================================ */
/* 统计读数：待订正数落朱砂 */
.mk-stats .st-stat:first-child b { color: var(--cinnabar-deep); }
.mk-stats .st-stat span { color: var(--muted); }

/* 聚光签牌 → 批注签：顶沿朱批线，当前签落「错」印；光晕改稻金/朱砂 */
.spot-beam {
  background:
    radial-gradient(ellipse 22% 100% at 50% 0, rgba(227, 200, 148, .34), transparent 72%),
    radial-gradient(ellipse 46% 60% at 50% 100%, rgba(166, 51, 31, .1), transparent 70%);
}
.spot-tag { border-top: 3px solid rgba(166, 51, 31, .45); background: var(--paper-warm); }
.spot-tag.on { border-color: var(--cinnabar); border-top-color: var(--cinnabar); box-shadow: 0 0 0 1px rgba(166, 51, 31, .25), 0 24px 40px -28px rgba(127, 36, 20, .7); }
.spot-tag.on::after {
  content: "错"; position: absolute; right: 10px; bottom: 10px;
  display: grid; place-items: center; width: 24px; height: 24px;
  border: 1.5px solid var(--cinnabar); border-radius: 3px;
  color: var(--cinnabar-deep); background: rgba(246, 222, 210, .65);
  font-family: var(--serif); font-size: 12px; font-weight: 700; transform: rotate(6deg);
}
.sp-no { color: var(--muted); }
.spot-tag.on .sp-no { color: var(--cinnabar-deep); font-weight: 700; }
.sp-name { color: var(--ink); }
.sp-count { color: var(--gold-ink); font-weight: 700; }
.sp-meter { background: var(--line); }
.sp-meter i { background: linear-gradient(90deg, var(--gold), var(--cinnabar)); }
.spot-arrow { width: 44px; height: 44px; margin-top: -22px; background: var(--paper-warm); color: var(--ink-2); border-color: var(--line-strong); }
.spot-arrow:hover:not(:disabled) { border-color: var(--cinnabar); color: var(--cinnabar-deep); }
.spot-arrow:focus-visible, .spot-tag:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.spot-pager { color: var(--muted); }

/* 错题面板 = 批改作业纸：横格线 + 左沿朱批双线 */
.mk-panel {
  border-color: var(--line-strong);
  background:
    linear-gradient(90deg, transparent 0 34px, rgba(166, 51, 31, .4) 34px 35px, transparent 35px 39px, rgba(166, 51, 31, .18) 39px 40px, transparent 40px),
    repeating-linear-gradient(180deg, transparent 0 31px, rgba(52, 71, 79, .08) 31px 32px),
    var(--paper-warm);
  padding-left: 52px;
}
.mg-seal {
  flex: none; display: grid; place-items: center; width: 28px; height: 28px;
  border: 1.5px solid var(--cinnabar); border-radius: 3px;
  color: var(--cinnabar-deep); background: rgba(246, 222, 210, .65);
  font-family: var(--serif); font-size: 14px; font-weight: 700; transform: rotate(-4deg);
}
.mg-tag { color: var(--cinnabar-deep); background: var(--cinnabar-soft); border-color: rgba(166, 51, 31, .4); }
.mg-note { color: var(--muted); }

/* 每题：订正痕——错答朱砂划线、正答墨绿印签、解析入批注边栏 */
.mk-item { position: relative; border-top: 1px dashed rgba(166, 51, 31, .35); }
.mk-item::before {
  content: "✗"; position: absolute; left: -34px; top: 12px;
  color: rgba(166, 51, 31, .55); font-family: var(--serif); font-size: 17px; font-weight: 700;
  transform: rotate(-6deg); pointer-events: none;
}
.ans { padding: 5px 12px; font-weight: 600; }
.ans.wrong { border-color: rgba(166, 51, 31, .45); text-decoration-thickness: 2px; text-decoration-color: var(--cinnabar); }
.ans.right { border-color: rgba(61, 81, 56, .45); box-shadow: inset 0 0 0 1px rgba(61, 81, 56, .18); }
.mk-analysis {
  margin-left: 14px; padding: 8px 12px;
  border-left: 2px solid var(--cinnabar);
  background: linear-gradient(90deg, rgba(166, 51, 31, .05), transparent 60%);
  color: var(--ink-3); font-family: var(--serif); font-size: 12.5px;
}
.ai-exp-btn {
  min-height: 44px; padding: 0 4px; color: var(--cinnabar-deep);
  border-bottom: 1.5px solid var(--cinnabar); text-underline-offset: 4px;
}
.ai-exp-btn:hover { color: var(--cinnabar); border-color: var(--cinnabar-deep); }
.ai-exp-btn:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
.explain-box { border-left: 3px solid var(--cinnabar); background: var(--paper); }
.exp-tag { color: var(--cinnabar-deep); border-color: var(--cinnabar); background: rgba(246, 222, 210, .55); }
.mk-btn { min-height: 44px; }
.mk-btn:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }

@media (max-width: 700px) {
  .mk-panel { padding-left: 40px; background-position: -12px 0, 0 0, 0 0; }
  .mk-item::before { left: -26px; }
  .mk-analysis { margin-left: 0; }
  .mg-seal { width: 24px; height: 24px; font-size: 12px; }
}
@media (prefers-reduced-motion: reduce) {
  .explain-box { animation: none; }
  .ai-exp-btn, .mk-btn { transition: none; }
}

/* ============================================================
   朱砂批注 3D：错题卡堆叠如批改作业纸，签牌带稻穗书签，
   「错」印落章，统计牌倾斜浮起
   ============================================================ */
.mk-stats .st-stat { transform-style: preserve-3d; }
.mk-stats .st-stat b { display: inline-block; }

/* 聚光签牌 = 批注签 + 书签带：顶沿朱砂带 + 稻粒点阵 */
.spot-tag {
  background:
    radial-gradient(circle at 16px 14px, rgba(208, 165, 95, .55) 2.2px, transparent 3px),
    radial-gradient(circle at 28px 10px, rgba(208, 165, 95, .4) 1.8px, transparent 2.6px),
    radial-gradient(circle at 38px 16px, rgba(143, 106, 44, .4) 1.6px, transparent 2.4px),
    linear-gradient(165deg, var(--paper-warm), rgba(242, 232, 210, .92));
  box-shadow:
    0 3px 0 rgba(166, 51, 31, .22),
    0 22px 38px -26px rgba(33, 31, 25, .75);
}
.spot-tag:hover { filter: brightness(1.03); }
.spot-tag.on {
  box-shadow:
    0 3px 0 rgba(166, 51, 31, .4),
    0 0 22px rgba(208, 165, 95, .38),
    0 30px 48px -26px rgba(127, 36, 20, .75);
}
.spot-tag.on::after { animation: stamp-in .42s var(--ease-out); }
@keyframes stamp-in {
  0% { transform: rotate(16deg) scale(1.9); opacity: 0; }
  60% { transform: rotate(4deg) scale(.94); opacity: 1; }
  100% { transform: rotate(6deg) scale(1); opacity: 1; }
}
.sp-meter { height: 4px; border-radius: 2px; overflow: hidden; }
.sp-meter i { box-shadow: 0 0 8px rgba(166, 51, 31, .55); transition: width .45s var(--ease-out); }

/* 错题面板：多层纸堆叠影（底下还压着几张批改纸） */
.mk-panel {
  box-shadow:
    0 5px 0 -2px rgba(250, 246, 234, .9),
    0 6px 0 -1px rgba(166, 51, 31, .18),
    0 11px 0 -4px rgba(242, 232, 210, .85),
    0 12px 0 -3px rgba(166, 51, 31, .12),
    0 34px 52px -34px rgba(33, 31, 25, .8);
}
.mg-seal { box-shadow: 0 6px 14px -8px rgba(127, 36, 20, .85); transition: transform var(--dur-fast) var(--ease-out); }
.mk-panel:hover .mg-seal { transform: rotate(2deg) scale(1.1); }

/* 每道错题：一张微斜的批注纸片，hover 扶正浮起 */
.mk-scroll { perspective: 1200px; }
.mk-item {
  margin: 12px 6px 14px 2px;
  padding: 16px 16px 14px 18px;
  border: 1px solid rgba(166, 51, 31, .22);
  border-left: 3px solid rgba(166, 51, 31, .5);
  border-radius: 2px;
  background:
    radial-gradient(circle at calc(100% - 18px) 16px, rgba(208, 165, 95, .35) 2px, transparent 3px),
    radial-gradient(circle at calc(100% - 30px) 11px, rgba(208, 165, 95, .28) 1.6px, transparent 2.6px),
    linear-gradient(168deg, rgba(253, 250, 241, .96), rgba(246, 236, 216, .88));
  box-shadow:
    0 3px 0 rgba(166, 51, 31, .14),
    0 18px 30px -24px rgba(33, 31, 25, .75);
  transform: rotate(-.32deg);
  transition: transform var(--dur-fast) var(--ease-out), box-shadow var(--dur-fast), border-color var(--dur-fast);
}
.mk-item:nth-child(even) { transform: rotate(.3deg); }
.mk-item:hover {
  transform: rotate(0deg) translateY(-4px);
  border-color: rgba(166, 51, 31, .45);
  box-shadow:
    0 4px 0 rgba(166, 51, 31, .2),
    0 0 0 1px rgba(208, 165, 95, .35),
    0 28px 42px -24px rgba(127, 36, 20, .65);
}
.mk-item::before {
  left: -30px; top: 14px; font-size: 21px;
  text-shadow: 0 2px 0 rgba(246, 222, 210, .9);
  transition: transform var(--dur-fast) var(--ease-out), color var(--dur-fast);
}
.mk-item:hover::before { transform: rotate(3deg) scale(1.3); color: var(--cinnabar); }
.ans { transition: transform var(--dur-fast) var(--ease-out), box-shadow var(--dur-fast); }
.ans.wrong { transform: rotate(-1.2deg); box-shadow: 0 8px 16px -12px rgba(127, 36, 20, .8); }
.ans.right { transform: rotate(.8deg); }
.mk-item:hover .ans.wrong { transform: rotate(0deg) translateY(-1px); }
.mk-item:hover .ans.right {
  transform: rotate(0deg) translateY(-1px);
  box-shadow: 0 0 14px rgba(208, 165, 95, .45);
}
/* AI 讲解：批注页翻开 */
.explain-box {
  transform-origin: 50% 0;
  box-shadow: 0 20px 34px -24px rgba(33, 31, 25, .8);
  animation: exp-flip .38s var(--ease-out);
}
@keyframes exp-flip {
  from { opacity: 0; transform: perspective(900px) rotateX(-14deg) translateY(8px); }
  to { opacity: 1; transform: none; }
}
.ai-exp-btn .exp-arrow { display: inline-block; transition: transform var(--dur-fast) var(--ease-out); }
.ai-exp-btn:hover .exp-arrow { transform: translateY(2px); }
.ai-exp-btn.open .exp-arrow { transform: rotate(180deg); }
.mk-btn:hover { transform: translateY(-2px); box-shadow: 0 14px 24px -16px rgba(33, 31, 25, .8); }

@media (prefers-reduced-motion: reduce) {
  .spot-tag.on::after, .explain-box { animation: none; }
  .mk-item, .mk-item:nth-child(even), .mk-item:hover { transform: none; }
  .mk-item, .mk-item::before, .ans, .mg-seal, .sp-meter i, .ai-exp-btn .exp-arrow { transition: none; }
  .mk-btn:hover { transform: none; }
}

</style>
