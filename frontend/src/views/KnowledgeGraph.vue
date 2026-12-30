<template>
  <div class="page-container graph-page stage st-graph" v-fit>
    <!-- 顶部台签：一行标题 + 读数 + 切换，画布全宽让给星图 -->
    <header class="graph-head" v-gather="{ dir: 'left', fx: 'fly' }">
      <div class="head-main">
        <p class="head-kicker mono">KNOWLEDGE UNIVERSE · 知识星图</p>
        <h1 class="head-title font-callig">稻米知识宇宙</h1>
        <p class="head-note">中心是「从化香米」，五大分类如行星环绕，文章簇拥其侧，知识点散布内层——每条流光星轨都是一条可以走的探索路径。</p>
      </div>
      <div class="head-side">
        <div class="head-stats">
          <div><b class="font-display">{{ stats.nodes }}</b><span>节点</span></div>
          <div><b class="font-display">{{ stats.links }}</b><span>关联</span></div>
          <div><b class="font-display">{{ stats.tags }}</b><span>知识点</span></div>
        </div>
        <div class="head-tools">
          <button type="button" class="guide-btn" @click="moreOpen = true">星图导览 ▸</button>
        </div>
      </div>
    </header>

    <!-- 星图画布 -->
    <div ref="cardEl" class="graph-card" v-gather="{ dir: 'up', fx: 'zoom', delay: 80 }">
      <span class="obs-corner tl" aria-hidden="true"></span><span class="obs-corner tr" aria-hidden="true"></span>
      <span class="obs-corner bl" aria-hidden="true"></span><span class="obs-corner br" aria-hidden="true"></span>

      <div ref="chart3dEl" class="chart chart3d" data-fit-cap="360">
        <div v-if="webglFailed" class="webgl-fallback">当前浏览器不支持 3D 渲染，请换用新版 Edge / Chrome 打开星图</div>
      </div>

      <!-- 图例与操作提示：画布内底部一条，不占画布外空间 -->
      <div class="canvas-bar">
        <ul class="canvas-legend" aria-label="星球图例">
          <li><i class="dot" style="--c:#e8c476"></i>主题</li>
          <li><i class="dot" style="--c:#86b58a"></i>分类</li>
          <li><i class="dot" style="--c:#a89c84"></i>知识点</li>
          <li><i class="dot" style="--c:#93b4c4"></i>文章</li>
          <template v-if="loggedIn">
            <li class="sep" aria-hidden="true"></li>
            <li><i class="dot" style="--c:#e6b84c"></i>已掌握</li>
            <li><i class="dot" style="--c:#e05a3a"></i>薄弱</li>
          </template>
        </ul>
        <p class="canvas-hint mono">拖拽旋转 · 滚轮缩放 · 悬停点亮星轨 · 点击聚焦 · 双击进入</p>
      </div>
      <button type="button" class="reset-view mono" @click="resetView">⌂ 复位视角</button>

      <transition name="pick">
        <article v-if="selected" class="pick-card">
          <button type="button" class="pick-close" aria-label="关闭" @click="clearSelected">✕</button>
          <p class="pick-kind mono">{{ kindLabel(selected) }}</p>
          <h2 class="font-display">{{ selected.name }}</h2>
          <p v-if="selected.tip" class="pick-tip">{{ selected.tip }}</p>
          <button v-if="selectedAction(selected)" type="button" class="pick-go" @click="navigateNode(selected)">
            {{ selectedAction(selected) }} →
          </button>
        </article>
      </transition>

      <div v-if="loading" class="graph-loading">星图绘制中…</div>
      <div v-else-if="loadError" class="graph-loading">星图暂时取不到，请稍后刷新重试</div>
    </div>

    <StageDrawer v-model="moreOpen" title="星图导览" kicker="STAR MAP GUIDE · 导览" theme="st-graph" handle="星图导览">
      <section class="sd-sec">
        <p class="sd-sec-t">顺着星图去学习</p>
        <button class="jump" @click="$router.push('/quiz')">去答题闯关 →</button>
        <button class="jump" @click="$router.push('/qa')">问稻香 AI →</button>
        <button class="jump" @click="$router.push('/articles')">浏览百科 →</button>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">这张图怎么看</p>
        <p class="sd-note">中心金星是「从化香米」主题星，环绕它的五颗行星是科普分类，簇拥在行星周围的是热门文章，内层散布的是题库里的真实知识点。星球之间的金线就是一条可以走的路径——点分类星进对应栏目，点知识点星直达闯关，点文章星读全文。</p>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">星球颜色</p>
        <div class="sd-row static"><b>●</b><span>主题金、分类各有其色、知识点暖灰、文章黛青</span></div>
        <div class="sd-row static"><b>●</b><span>登录后知识点按掌握度着色：金为已掌握，朱砂为薄弱，灰为未探索</span></div>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">操作</p>
        <p class="sd-note">拖拽空白处旋转视角，拖动星球牵动邻居，滚轮缩放；悬停点亮相邻星轨、其余退暗；单击星球聚焦并打开信息卡，双击直接进入。</p>
      </section>
    </StageDrawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { graphData, learningProfile } from '../api'
import StageDrawer from '../components/StageDrawer.vue'

const moreOpen = ref(false)
const router = useRouter()
const cardEl = ref(null)
const chart3dEl = ref(null)
const loading = ref(true)
const loadError = ref(false)
const webglFailed = ref(false)
const selected = ref(null)
const loggedIn = ref(!!localStorage.getItem('token'))
const stats = reactive({ nodes: 0, links: 0, tags: 0 })

let star = null
let sizeObserver = null
let graphNodes = []
let graphLinks = []
let masteryMap = null

const resize = () => {
  star && star.resize()
}

const kindLabel = (nd) => ['主题星', '科普分类', '知识点', '科普文章'][nd.category] || '节点'
const selectedAction = (nd) => {
  if (nd.articleId) return '阅读全文'
  if (nd.tag) return '去闯关练这题'
  if (nd.id.startsWith('cat-')) return '进入这个栏目'
  return ''
}
const clearSelected = () => {
  selected.value = null
  star?.resetView()
}
const resetView = () => {
  selected.value = null
  star?.resetView()
}

async function init3D() {
  if (!chart3dEl.value || star) return
  try {
    const { createStarMap } = await import('../utils/starMap')
    star = createStarMap(chart3dEl.value, {
      nodes: graphNodes,
      links: graphLinks,
      masteryMap,
      onNavigate: (path) => router.push(path),
      onSelect: (nd) => { selected.value = nd }
    })
  } catch {
    star = null
    webglFailed.value = true
  }
}

function disposeViews() {
  if (star) { star.dispose(); star = null }
}

function navigateNode(d) {
  if (d.articleId) router.push(`/article/${d.articleId}`)
  else if (d.tag) router.push('/quiz')
  else if (d.id.startsWith('cat-')) router.push(`/articles?categoryId=${d.id.slice(4)}`)
}

onMounted(async () => {
  window.addEventListener('resize', resize)
  sizeObserver = new ResizeObserver(() => resize())
  sizeObserver.observe(cardEl.value)
  try {
    const res = await graphData()
    graphNodes = res.nodes || []
    graphLinks = res.links || []
    stats.nodes = graphNodes.length
    stats.links = graphLinks.length
    stats.tags = graphNodes.filter(n => n.category === 2).length
    loading.value = false

    /* 登录用户按掌握度着色；游客跳过，避免 401 把人踢去登录页 */
    try {
      const profile = localStorage.getItem('token') ? await learningProfile() : null
      if (profile?.radar?.length) {
        masteryMap = {}
        profile.radar.forEach(t => { masteryMap[t.tag] = t.mastery })
        graphNodes.forEach(n => {
          if (n.category !== 2 || !n.tag) return
          const m = masteryMap[n.tag]
          if (m === undefined) {
            n.itemStyle = { color: '#a89c84' }
            n.tip = n.tip + '（尚未探索）'
          } else if (m >= 80) {
            n.itemStyle = { color: '#e6b84c' }
            n.tip = n.tip + `（掌握度 ${m}%）`
          } else if (m < 60) {
            n.itemStyle = { color: '#e05a3a' }
            n.tip = n.tip + `（薄弱，掌握度 ${m}%）`
          } else {
            n.itemStyle = { color: '#d07a4e' }
            n.tip = n.tip + `（掌握度 ${m}%）`
          }
        })
      }
    } catch { /* 未登录或画像缺失，保持默认配色 */ }

    await init3D()
  } catch {
    loading.value = false
    loadError.value = true
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  sizeObserver?.disconnect()
  disposeViews()
})
</script>

<style scoped>
/* ============================================================
   知识星图 · 观星台（上下布局）
   顶部紧凑台签 + 全宽浑天仪画布；暖墨夜空与墨田长卷同源。
   深底文字均 ≥4.5:1，触控 ≥44px。
   ============================================================ */
.graph-page {
  --gold-line: rgba(208, 165, 95, .34);
  --gold-bright: #e8c476;
  --paper-ink: #f2eee2;
  --paper-ink-2: #d8d2c0;
  --paper-mut: #b3ab97;
  max-width: 1240px;
}

/* ---------- 顶部台签 ---------- */
.graph-head {
  display: flex; align-items: flex-end; justify-content: space-between;
  gap: 18px 44px; flex-wrap: wrap;
  padding: 4px 2px 16px;
  border-top: 2px solid rgba(208, 165, 95, .55);
}
.head-kicker { margin: 10px 0 0; color: var(--gold-bright); font-size: 9.5px; letter-spacing: .26em; }
.head-title {
  margin: 8px 0 0;
  font-weight: 400; font-size: clamp(34px, 3.4vw, 46px);
  line-height: 1.15; letter-spacing: .05em;
  color: var(--paper-ink);
}
.head-note {
  margin: 9px 0 0; max-width: 560px;
  color: var(--paper-ink-2);
  font-family: var(--serif); font-size: 13.5px; line-height: 1.85;
}
.head-side { display: flex; flex-direction: column; align-items: flex-end; gap: 14px; }
.head-stats { display: flex; gap: 34px; }
.head-stats div { text-align: right; }
.head-stats b {
  display: block; font-size: 26px; font-weight: 400; line-height: 1.1;
  color: var(--gold-bright);
}
.head-stats span { display: block; margin-top: 3px; color: var(--paper-mut); font-size: 11px; letter-spacing: .1em; }
.head-tools { display: flex; gap: 10px; align-items: stretch; }

.guide-btn {
  min-height: 46px; padding: 0 16px;
  border: 1px solid var(--gold-line); border-radius: 3px;
  background: transparent; cursor: pointer;
  color: var(--paper-ink-2); font-family: var(--sans);
  font-size: 13px; font-weight: 600; letter-spacing: .06em;
  transition: color var(--dur-fast), border-color var(--dur-fast);
}
.guide-btn:hover { color: var(--gold-bright); border-color: rgba(208, 165, 95, .7); }
.guide-btn:focus-visible {
  outline: 2px solid var(--gold-bright); outline-offset: 2px;
}

/* ---------- 画布 ---------- */
.graph-card {
  position: relative;
  flex: 1; min-height: 0;
  display: flex; flex-direction: column;
  border: 1px solid var(--gold-line);
  border-radius: 4px;
  background:
    radial-gradient(ellipse 90% 62% at 50% -8%, rgba(208, 165, 95, .13), transparent 60%),
    radial-gradient(ellipse 110% 80% at 50% 112%, rgba(91, 115, 83, .16), transparent 56%),
    linear-gradient(180deg, #191510 0%, #14110c 52%, #171410 100%);
  box-shadow: inset 0 0 0 5px rgba(208, 165, 95, .05), 0 36px 66px -44px #000;
  overflow: hidden;
}
.obs-corner {
  position: absolute; z-index: 6; width: 22px; height: 22px; pointer-events: none;
  border: 0 solid rgba(208, 165, 95, .8);
}
.obs-corner.tl { top: 9px; left: 9px; border-top-width: 2px; border-left-width: 2px; }
.obs-corner.tr { top: 9px; right: 9px; border-top-width: 2px; border-right-width: 2px; }
.obs-corner.bl { bottom: 9px; left: 9px; border-bottom-width: 2px; border-left-width: 2px; }
.obs-corner.br { bottom: 9px; right: 9px; border-bottom-width: 2px; border-right-width: 2px; }

.chart { flex: 1; min-height: 400px; position: relative; }
.chart3d { background: transparent; }

/* 画布底部条：图例左、提示右，一行收完 */
.canvas-bar {
  position: absolute; left: 0; right: 0; bottom: 0; z-index: 5;
  display: flex; align-items: center; justify-content: space-between;
  gap: 12px 28px; flex-wrap: wrap;
  padding: 12px 20px 14px;
  background: linear-gradient(180deg, transparent, rgba(18, 15, 10, .82) 42%);
  pointer-events: none;
}
.canvas-legend {
  display: flex; align-items: center; flex-wrap: wrap; gap: 6px 16px;
  margin: 0; padding: 0; list-style: none;
}
.canvas-legend li {
  display: inline-flex; align-items: center; gap: 7px;
  color: var(--paper-ink-2); font-size: 12.5px;
}
.canvas-legend .dot {
  width: 10px; height: 10px; border-radius: 50%;
  background: var(--c);
  box-shadow: 0 0 8px 1px color-mix(in srgb, var(--c) 55%, transparent);
}
.canvas-legend .sep { width: 1px; height: 14px; background: var(--gold-line); }
.canvas-hint {
  margin: 0;
  color: rgba(216, 210, 192, .78);
  font-size: 10.5px; letter-spacing: .12em;
}
.reset-view {
  position: absolute; right: 16px; top: 14px; z-index: 5;
  min-height: 40px; padding: 0 14px;
  border: 1px solid var(--gold-line); border-radius: 3px;
  background: rgba(22, 19, 13, .78); cursor: pointer;
  color: var(--paper-ink-2); font-size: 11.5px; letter-spacing: .1em;
  transition: color var(--dur-fast), border-color var(--dur-fast);
}
.reset-view:hover { color: var(--gold-bright); border-color: rgba(208, 165, 95, .7); }
.reset-view:focus-visible { outline: 2px solid var(--gold-bright); outline-offset: 2px; }

/* 点选信息卡 */
.pick-card {
  position: absolute; right: 18px; bottom: 64px; z-index: 7;
  width: min(300px, calc(100% - 36px));
  padding: 18px 20px 16px;
  border: 1px solid rgba(208, 165, 95, .5);
  border-radius: 4px;
  background: rgba(24, 20, 14, .92);
  box-shadow: 0 26px 48px -26px #000;
  backdrop-filter: blur(8px);
}
.pick-close {
  position: absolute; top: 6px; right: 6px;
  width: 36px; height: 36px;
  border: none; background: transparent; cursor: pointer;
  color: var(--paper-mut); font-size: 13px;
}
.pick-close:hover { color: var(--gold-bright); }
.pick-kind { margin: 0; color: var(--gold-bright); font-size: 9.5px; letter-spacing: .26em; }
.pick-card h2 {
  margin: 9px 26px 0 0;
  font-weight: 400; font-size: 21px; line-height: 1.4;
  color: var(--paper-ink);
}
.pick-tip { margin: 9px 0 0; color: var(--paper-ink-2); font-size: 13px; line-height: 1.8; }
.pick-go {
  margin-top: 15px; min-height: 44px; padding: 0 18px;
  border: 1px solid #d0a55f; border-radius: 3px;
  background: #d0a55f; cursor: pointer;
  color: #1d1505; font-family: var(--sans); font-size: 13px; font-weight: 700;
  letter-spacing: .06em;
  transition: background var(--dur-fast), transform var(--dur-fast);
}
.pick-go:hover { background: #e0b96f; transform: translateY(-1px); }
.pick-go:focus-visible, .pick-close:focus-visible { outline: 2px solid var(--gold-bright); outline-offset: 2px; }
.pick-enter-active, .pick-leave-active { transition: opacity .32s var(--ease-out), transform .32s var(--ease-out); }
.pick-enter-from, .pick-leave-to { opacity: 0; transform: translateY(14px); }

/* 侧栏入口 */
.jump {
  display: flex; align-items: center; width: 100%; text-align: left; margin-bottom: 8px;
  background: transparent; border: 1px solid rgba(208, 165, 95, .4); border-radius: 3px;
  padding: 10px 12px; min-height: 48px; cursor: pointer; box-sizing: border-box;
  font-size: 13px; font-weight: 600; color: #f2eee2; font-family: var(--sans);
  transition: background var(--dur-fast), border-color var(--dur-fast), transform var(--dur-fast);
}
.jump:hover { background: rgba(208, 165, 95, .14); border-color: #d0a55f; transform: translateX(4px); }
.jump:focus-visible { outline: 2px solid #d0a55f; outline-offset: 2px; }
.sd-row.static { cursor: default; }
.sd-row.static:hover { background: transparent; transform: none; }

/* ---------- 3D 标签与提示 ---------- */
:deep(.star3d-label) {
  font-family: var(--sans); font-size: 11px; color: rgba(242, 238, 226, .88);
  text-shadow: 0 0 7px rgba(0, 0, 0, .95), 0 1px 4px rgba(0, 0, 0, .9);
  white-space: nowrap; pointer-events: none;
  transition: color var(--dur-fast), opacity var(--dur-fast);
}
:deep(.star3d-label.minor) { font-size: 10.5px; color: rgba(226, 219, 200, .72); }
:deep(.star3d-label.major) {
  font-size: 13.5px; font-weight: 600; color: #f2e7c8; letter-spacing: .08em;
}
:deep(.star3d-label.root) {
  font-size: 16px; font-weight: 700; color: #f4d06f; letter-spacing: .16em;
}
:deep(.star3d-label.hot) { color: #f4d06f; opacity: 1 !important; }
:deep(.star3d-tip) {
  position: absolute; z-index: 8; display: none; pointer-events: none;
  max-width: 210px; padding: 9px 12px;
  background: rgba(24, 20, 14, .94); border: 1px solid rgba(208, 165, 95, .5);
  border-radius: 4px; color: #e8e2d2; font-size: 12px; line-height: 1.55;
  backdrop-filter: blur(4px);
}
:deep(.star3d-tip b) { display: block; color: #f4d06f; font-size: 12.5px; margin-bottom: 2px; }
:deep(.star3d-tip span) { display: block; color: rgba(226, 219, 200, .85); }
:deep(.star3d-tip i) {
  display: block; margin-top: 5px; font-style: normal;
  color: rgba(179, 171, 151, .9); font-size: 10.5px; letter-spacing: .08em;
}
.webgl-fallback {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center;
  color: var(--paper-ink-2); font-size: 13px;
}
.graph-loading {
  position: absolute; inset: 0; z-index: 6;
  display: flex; align-items: center; justify-content: center;
  color: var(--gold-bright);
  font-family: var(--mono); font-size: 13px; letter-spacing: .3em;
  pointer-events: none;
}

@media (max-width: 820px) {
  .graph-head { align-items: flex-start; }
  .head-side { align-items: flex-start; }
  .head-stats div { text-align: left; }
  .chart { min-height: 460px; }
  .canvas-hint { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .pick-enter-active, .pick-leave-active { transition: none; }
  .jump, .pick-go { transition: none; }
}
</style>
