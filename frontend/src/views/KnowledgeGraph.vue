<template>
  <div class="page-container graph-page stage st-graph" v-fit>
    <PageBar kicker="KNOWLEDGE UNIVERSE · 知识星图" title="稻米知识宇宙" mark="星"
      note="星图构成：主题星球 · 科普分类 · 知识点 · 热门文章　｜　点任一节点即可顺着线索走"
      v-gather="{ dir: 'left', fx: 'fly' }">
      <template #desc>知识点、科普文章与分类串联成星图 · 点击节点即可探索</template>
      <template #tools>
        <button type="button" class="st-btn" @click="moreOpen = true">星图导览 ▸</button>
      </template>
    </PageBar>

    <div ref="cardEl" class="graph-card fx-card shape-scroll" v-gather="{ dir: 'up', fx: 'zoom', delay: 80 }">
      <!-- 观星台取景框：四角铜勾（纯装饰） -->
      <span class="obs-corner tl" aria-hidden="true"></span><span class="obs-corner tr" aria-hidden="true"></span>
      <span class="obs-corner bl" aria-hidden="true"></span><span class="obs-corner br" aria-hidden="true"></span>
      <div class="mode-switch" role="tablist" aria-label="星图视图切换">
        <button :class="{ on: mode === '3d' }" @click="mode = '3d'">✦ 3D 星空</button>
        <button :class="{ on: mode === '2d' }" @click="mode = '2d'">平面星图</button>
      </div>
      <div v-show="mode === '2d'" ref="chartEl" class="chart" data-fit-cap="360"></div>
      <div v-show="mode === '3d'" ref="chart3dEl" class="chart chart3d" data-fit-cap="360">
        <div v-if="webglFailed" class="webgl-fallback">当前环境不支持 3D 渲染，已切换为平面星图</div>
      </div>
      <div class="legend-hint" :class="{ dark: mode === '3d' }">
        <span class="dot c-root"></span>主题
        <span class="dot c-cat"></span>科普分类
        <span class="dot c-tag"></span>知识点
        <span class="dot c-art"></span>科普文章
        <span class="dot c-gold"></span>已掌握
        <span class="dot c-weak"></span>薄弱
        <span class="dot c-unseen"></span>未探索
        <em>{{ mode === '3d' ? '拖拽空白旋转视角 / 拖动星球 / 滚轮缩放 / 点击星球跳转 · 悬停点亮邻接星轨' : '拖拽节点 / 滚轮缩放 / 点击跳转' }} · 登录后按你的掌握度着色</em>
      </div>
      <div v-if="loading" class="graph-loading">星图绘制中…</div>
      <div v-else-if="loadError" class="graph-loading">星图暂时取不到，请稍后刷新重试</div>
    </div>

    <!-- 星图之下：一行数字说明这张网有多大；入口与说明收进覆盖式侧栏 -->
    <div class="st-stats" v-gather="{ dir: 'up', fx: 'fly' }">
      <div class="st-stat"><b class="font-display">{{ stats.nodes }}</b><span>星图节点</span></div>
      <div class="st-stat"><b class="font-display">{{ stats.links }}</b><span>知识关联</span></div>
      <div class="st-stat"><b class="font-display">{{ stats.tags }}</b><span>知识点星球</span></div>
      <div class="st-stat wide"><span>每条连线都是一条可以走的探索路径</span></div>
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
        <p class="sd-note">中心是“从化香米”主题星球；绕着它转的是五个科普分类；分类外层是来自题库的真实知识点星球；最外层是热门文章。星球之间的连线就是一条可以走的路径——点分类星球进对应栏目，点知识点星球直达该知识点的闯关，点文章星球读全文。</p>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">星球颜色</p>
        <div class="sd-row static"><b>●</b><span>主题 / 分类 / 知识点 / 文章各有固定色</span></div>
        <div class="sd-row static"><b>●</b><span>登录后按你的掌握度着色：金为已掌握，红为薄弱，灰为未探索</span></div>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">操作</p>
        <p class="sd-note">3D：拖拽空白处旋转视角，拖动星球改变位置，滚轮缩放，悬停点亮相邻星轨。平面：拖拽节点、滚轮缩放，点击任意节点跳转。</p>
      </section>
    </StageDrawer>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import echarts from '../utils/echarts'
import { graphData, learningProfile } from '../api'
import PageBar from '../components/PageBar.vue'
import StageDrawer from '../components/StageDrawer.vue'

const moreOpen = ref(false)

const router = useRouter()
const chartEl = ref(null)
const cardEl = ref(null)
const chart3dEl = ref(null)
const loading = ref(true)
const loadError = ref(false)
const mode = ref('3d')          // 默认 3D 星空；WebGL 不可用时自动回退 2D
const webglFailed = ref(false)
const stats = reactive({ nodes: 0, links: 0, tags: 0 })

let chart = null        // 2D echarts 实例
let star = null         // 3D starMap 实例
let sizeObserver = null // 画框尺寸观察：画框随页面高度变化时重绘
let graphNodes = []
let graphLinks = []
let masteryMap = null

const resize = () => {
  chart && chart.resize()
  star && star.resize()
}

/* 2D 平面星图 */
function init2D() {
  if (!chartEl.value || chart) return
  chart = echarts.init(chartEl.value)
  chart.setOption({
    tooltip: {
      formatter: (p) => p.dataType === 'node' && p.data.tip
        ? `<b>${p.data.name}</b><br/>${p.data.tip}` : p.data.name
    },
    legend: [{ data: ['主题', '科普分类', '知识点', '科普文章'], bottom: 8, textStyle: { color: '#6b6558' } }],
    series: [{
      type: 'graph',
      layout: 'force',
      roam: true,
      draggable: true,
      categories: [
        { name: '主题', itemStyle: { color: '#5b7353' } },
        { name: '科普分类', itemStyle: { color: '#9a7635' } },
        { name: '知识点', itemStyle: { color: '#a6331f' } },
        { name: '科普文章', itemStyle: { color: '#4a626b' } }
      ],
      force: { repulsion: 340, edgeLength: [55, 150], gravity: 0.08, friction: 0.25 },
      label: { show: true, fontSize: 11.5, color: '#2b2924' },
      lineStyle: { color: 'rgba(61, 90, 102, .3)', width: 1.2, curveness: 0.16 },
      emphasis: {
        focus: 'adjacency',
        lineStyle: { width: 3, color: '#9a7635' },
        label: { fontSize: 13, fontWeight: 600 }
      },
      scaleLimit: { min: 0.6, max: 3 },
      data: graphNodes,
      links: graphLinks
    }]
  })
  chart.on('click', (p) => {
    if (p.dataType !== 'node') return
    navigateNode(p.data)
  })
}

/* 3D 星空 */
async function init3D() {
  if (!chart3dEl.value || star) return
  try {
    const { createStarMap } = await import('../utils/starMap')
    star = createStarMap(chart3dEl.value, {
      nodes: graphNodes,
      links: graphLinks,
      masteryMap,
      onNavigate: (path) => router.push(path)   // starMap 回调给的是已解析好的路径
    })
  } catch {
    // WebGL 不可用 → 回退平面
    star = null
    webglFailed.value = true
    mode.value = '2d'
  }
}

function disposeViews() {
  if (chart) { chart.dispose(); chart = null }
  if (star) { star.dispose(); star = null }
}

function navigateNode(d) {
  if (d.articleId) router.push(`/article/${d.articleId}`)
  else if (d.tag) router.push('/quiz')
  else if (d.id.startsWith('cat-')) router.push(`/articles?categoryId=${d.id.slice(4)}`)
}

watch(mode, async (m) => {
  disposeViews()
  await nextTick()
  if (m === '2d') init2D()
  else init3D()
  resize()
})

onMounted(async () => {
  window.addEventListener('resize', resize)
  // 星图画框现在随页面高度伸缩（v-fit 把整页装进一屏）：画框尺寸一变就重绘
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

    /* 登录用户：按学习画像为知识点节点着色（已掌握金色 / 薄弱朱砂 / 未探索暗灰）。
       游客直接跳过：画像接口要求登录，硬调会触发 401 拦截器把游客踢去登录页 */
    try {
      const profile = localStorage.getItem('token') ? await learningProfile() : null
      if (profile?.radar?.length) {
        masteryMap = {}
        profile.radar.forEach(t => { masteryMap[t.tag] = t.mastery })
        graphNodes.forEach(n => {
          if (n.category !== 2 || !n.tag) return
          const m = masteryMap[n.tag]
          if (m === undefined) {
            n.itemStyle = { color: '#B4B0A4' }
            n.tip = n.tip + '（尚未探索）'
          } else if (m >= 80) {
            n.itemStyle = { color: '#9a7635', borderColor: '#6f5212', borderWidth: 2 }
            n.tip = n.tip + `（掌握度 ${m}%）`
          } else if (m < 60) {
            n.itemStyle = { color: '#a6331f', borderColor: '#9c2c15', borderWidth: 2 }
            n.tip = n.tip + `（薄弱，掌握度 ${m}%）`
          } else {
            n.itemStyle = { color: '#9c2c15' }
            n.tip = n.tip + `（掌握度 ${m}%）`
          }
        })
      }
    } catch { /* 未登录或画像缺失，保持默认配色 */ }

    if (mode.value === '3d') await init3D()
    else init2D()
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
.graph-page { max-width: 1200px; }

/* 星图面板：深色舞台上的一块玻璃画框，2D 平面星图仍用宣纸底保证可读 */
.graph-card {
  position: relative;
  background: rgba(8, 14, 24, .55);
  border: 1px solid rgba(143, 214, 255, .22);
  border-radius: var(--radius-md);
  box-shadow: 0 30px 60px -40px #000;
  overflow: hidden;
  -webkit-backdrop-filter: blur(6px); backdrop-filter: blur(6px);
}
.graph-page .chart:not(.chart3d) { background: #f3ecd8; }
.graph-page .webgl-fallback { color: #6f6652; }

/* 3D / 2D 切换 */
.mode-switch {
  position: absolute; top: 12px; right: 14px; z-index: 5;
  display: flex; gap: 0;
  border: 1px solid rgba(143, 214, 255, .3); border-radius: var(--radius-sm);
  overflow: hidden; background: rgba(8, 14, 24, .7);
}
.mode-switch button {
  border: none; background: transparent; cursor: pointer;
  padding: 6px 14px; font-size: 12px; font-weight: 600;
  color: rgba(238, 246, 251, .72); font-family: var(--sans);
  transition: background var(--dur-fast), color var(--dur-fast);
}
.mode-switch button + button { border-left: 1px solid rgba(143, 214, 255, .3); }
.mode-switch button.on { background: #eef6fb; color: #0b1220; }

/* 3D 星空画布：深空渐变底 */
.chart3d {
  background:
    radial-gradient(ellipse 120% 90% at 50% 108%, rgba(154, 118, 53, .16), transparent 55%),
    radial-gradient(ellipse 90% 70% at 50% -10%, rgba(127, 166, 201, .12), transparent 60%),
    linear-gradient(180deg, #0a0f1e 0%, #0d1322 55%, #11131f 100%);
  position: relative;
}
/* .star3d-canvas / .star3d-labels 的定位样式在 starMap.js 内联（JS 元素无 scoped 属性） */
:deep(.star3d-label) {
  font-family: var(--sans); font-size: 11px; color: rgba(216, 210, 196, .78);
  text-shadow: 0 0 6px rgba(0, 0, 0, .95), 0 1px 4px rgba(0, 0, 0, .9);
  white-space: nowrap; transform: translate(-50%, 0);
  pointer-events: none; transition: color var(--dur-fast);
}
:deep(.star3d-label.major) {
  font-size: 13px; font-weight: 600; color: #ecdfb8;
  letter-spacing: .06em;
  text-shadow: 0 0 10px rgba(0, 0, 0, .98), 0 0 4px rgba(0, 0, 0, .95), 0 1px 4px rgba(0, 0, 0, .9);
}
/* 根球体标签：最大最亮，且 zIndex 已强制置顶，保证不被其它标签盖住 */
:deep(.star3d-label.root) {
  font-size: 15.5px; font-weight: 700; color: #f4d06f;
  letter-spacing: .14em;
  text-shadow: 0 0 14px rgba(0, 0, 0, 1), 0 0 6px rgba(0, 0, 0, .98), 0 2px 6px rgba(0, 0, 0, .95);
}
/* 镜头拉近、球上方放不下时，标签贴到球心，做成黑金徽章保证可读 */
:deep(.star3d-label.root.on-sphere) {
  color: #ffe9b0;
  background: rgba(18, 14, 6, .82);
  padding: 3px 12px; border-radius: 999px;
  border: 1px solid rgba(230, 184, 76, .55);
  text-shadow: none; letter-spacing: .1em;
}
:deep(.star3d-label.hot) { color: #f4d06f; }
:deep(.star3d-tip) {
  position: absolute; z-index: 6; display: none; pointer-events: none;
  max-width: 200px; padding: 8px 11px;
  background: rgba(13, 19, 34, .92); border: 1px solid rgba(230, 184, 76, .45);
  border-radius: 6px; color: #e8e2d2; font-size: 12px; line-height: 1.5;
  backdrop-filter: blur(4px);
}
.star3d-tip b { display: block; color: #f4d06f; font-size: 12.5px; margin-bottom: 2px; }
.star3d-tip span { color: rgba(216, 210, 196, .8); }
.webgl-fallback {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center;
  color: var(--muted); font-size: 13px;
}
.chart3d .graph-loading { background: transparent; color: #9a8f75; }

/* 一屏：画框吃掉书眉以下的全部高度，星图跟着画框伸缩；矮屏由 v-fit 整体等比缩小。
   原先按视口高度算一个固定值，减数少了书眉与数字条，三档视口都恒超出屏外 */
.graph-card { flex: 1; min-height: 0; display: flex; flex-direction: column; }
.chart { flex: 1; height: auto; min-height: 320px; }
.legend-hint {
  display: flex; align-items: center; justify-content: center; gap: 14px; flex-wrap: wrap;
  padding: 10px 16px 14px; font-size: 12.5px; color: rgba(238, 246, 251, .66);
  border-top: 1px solid rgba(143, 214, 255, .16); background: rgba(8, 14, 24, .55);
}
.legend-hint .dot {
  display: inline-block; width: 10px; height: 10px; border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, .25);
  margin-left: 12px; vertical-align: -1px;
}
.legend-hint .dot:first-child { margin-left: 0; }
/* 图例星点依次点亮（本页唯一签名动效，只动 transform / opacity） */
.legend-hint .dot { animation: sig-dot .24s var(--ease-out) both; }
.legend-hint .dot:nth-of-type(1) { animation-delay: .14s; }
.legend-hint .dot:nth-of-type(2) { animation-delay: .20s; }
.legend-hint .dot:nth-of-type(3) { animation-delay: .26s; }
.legend-hint .dot:nth-of-type(4) { animation-delay: .32s; }
.legend-hint .dot:nth-of-type(5) { animation-delay: .38s; }
.legend-hint .dot:nth-of-type(6) { animation-delay: .44s; }
/* 与 script 中 echarts 节点色保持一致，勿改 */
.c-root { background: #5b7353; }
.c-cat { background: #9a7635; }
.c-tag { background: #a6331f; }
.c-art { background: #4a626b; }
.c-gold { background: #9a7635; }
.c-weak { background: #a6331f; }
.c-unseen { background: #B4B0A4; }
.legend-hint em { font-style: normal; color: rgba(238, 246, 251, .5); margin-left: 14px; }
.legend-hint.dark { background: rgba(8, 14, 24, .55); border-top-color: rgba(143, 214, 255, .16); color: #8a8578; }
.graph-loading {
  position: absolute; inset: 0 0 44px; display: flex; align-items: center; justify-content: center;
  background: transparent; color: rgba(238, 246, 251, .6);
  font-family: var(--mono); font-size: 13px; letter-spacing: .3em;
}

/* 星图之下：一行数字（侧栏里的入口按钮沿用旧的 .jump 样式） */
.st-stats { grid-template-columns: repeat(3, auto) 1fr; gap: 12px 36px; margin-top: 16px; }
.st-stats .st-stat.wide { align-self: end; justify-self: end; text-align: right; }
.st-stats .st-stat.wide span { line-height: 1.7; }
@media (max-width: 600px) {
  .st-stats { grid-template-columns: repeat(3, 1fr); }
  .st-stats .st-stat.wide { grid-column: 1 / -1; justify-self: start; text-align: left; }
}
.jump {
  display: flex; align-items: center; width: 100%; text-align: left; margin-bottom: 8px;
  background: transparent; border: 1px solid rgba(143, 214, 255, .3); border-radius: var(--radius-sm);
  padding: 10px 12px; cursor: pointer; box-sizing: border-box;
  font-size: 13px; font-weight: 600; color: #eef6fb; font-family: var(--sans);
  box-shadow: none;
  transition: background var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast), transform var(--dur-fast);
}
.jump:hover { background: rgba(143, 214, 255, .12); border-color: #8fd6ff; color: #fff; transform: translateX(4px); }
.jump:active { transform: translateX(4px) translateY(1px); }
.sd-row.static { cursor: default; }
.sd-row.static:hover { background: transparent; transform: none; }

@media (max-width: 992px) {
  .chart { min-height: 420px; }
}
@media (max-width: 600px) {
  .chart { min-height: 340px; }
}

/* ============================================================
   知识星图 · 观星台（墨田长卷夜境）
   深空墨底 + 稻金铜勾取景框；所有深底文字 ≥4.5:1，触控 ≥44px
   ============================================================ */
/* 页签小印在夜底上原为朱砂（2.8:1 看不清）→ 提亮为朱砂浅晕 */
.graph-page :deep(.pb-mark) {
  color: #eda58d; border-color: rgba(237, 165, 141, .75);
  background: rgba(166, 51, 31, .22);
}
.graph-page .st-btn { min-height: 44px; padding: 0 16px; color: #f2eee2; border-color: rgba(208, 165, 95, .45); }
.graph-page .st-btn:hover { border-color: #d0a55f; color: #fffdf7; }
.graph-page .st-btn:focus-visible, .mode-switch button:focus-visible, .jump:focus-visible {
  outline: 2px solid #d0a55f; outline-offset: 3px;
}

/* 星图画框：墨青深空 + 稻金细框 + 内衬一圈观星台签边 */
.graph-card {
  background: linear-gradient(180deg, #0b1117, #101a21 58%, #0d141b);
  border-color: rgba(208, 165, 95, .34);
  box-shadow: inset 0 0 0 1px rgba(11, 17, 23, .9), inset 0 0 0 5px rgba(208, 165, 95, .07),
    0 34px 64px -42px #000;
}
.obs-corner {
  position: absolute; z-index: 6; width: 22px; height: 22px; pointer-events: none;
  border: 0 solid rgba(208, 165, 95, .85);
}
.obs-corner.tl { top: 8px; left: 8px; border-top-width: 2px; border-left-width: 2px; }
.obs-corner.tr { top: 8px; right: 8px; border-top-width: 2px; border-right-width: 2px; }
.obs-corner.bl { bottom: 8px; left: 8px; border-bottom-width: 2px; border-left-width: 2px; }
.obs-corner.br { bottom: 8px; right: 8px; border-bottom-width: 2px; border-right-width: 2px; }

/* 深空底：黛青天光 + 稻金地平晕 + 静态星点（不占动画预算） */
.chart3d {
  background:
    radial-gradient(circle 1.2px at 12% 22%, rgba(242, 238, 226, .8) 98%, transparent),
    radial-gradient(circle 1px at 28% 64%, rgba(208, 165, 95, .75) 98%, transparent),
    radial-gradient(circle 1.4px at 44% 14%, rgba(242, 238, 226, .65) 98%, transparent),
    radial-gradient(circle 1px at 63% 38%, rgba(127, 166, 178, .8) 98%, transparent),
    radial-gradient(circle 1.2px at 78% 18%, rgba(242, 238, 226, .7) 98%, transparent),
    radial-gradient(circle 1px at 88% 56%, rgba(208, 165, 95, .65) 98%, transparent),
    radial-gradient(circle 1px at 7% 78%, rgba(127, 166, 178, .6) 98%, transparent),
    radial-gradient(circle 1.3px at 93% 84%, rgba(242, 238, 226, .55) 98%, transparent),
    radial-gradient(ellipse 120% 90% at 50% 112%, rgba(143, 106, 44, .2), transparent 55%),
    radial-gradient(ellipse 90% 70% at 50% -12%, rgba(52, 71, 79, .55), transparent 62%),
    linear-gradient(180deg, #0a1016 0%, #0d161d 55%, #10161c 100%);
}
:deep(.star3d-label) { color: rgba(242, 238, 226, .9); }

/* 视图切换：台签式铜框，选中态稻金底墨字 */
.mode-switch { border-color: rgba(208, 165, 95, .45); background: rgba(11, 17, 23, .88); }
.mode-switch button { min-height: 44px; padding: 0 18px; color: #d5dedb; }
.mode-switch button + button { border-left-color: rgba(208, 165, 95, .35); }
.mode-switch button:hover { color: #fffdf7; }
.mode-switch button.on { background: #d0a55f; color: #1d1505; }

/* 图例台签：亮字 + 星点辉光（色值与 script 节点色一致，只加光晕） */
.legend-hint, .legend-hint.dark {
  color: #e6e2d4; background: rgba(11, 17, 23, .82);
  border-top: 1px solid rgba(208, 165, 95, .28);
}
.legend-hint em { color: #b9c4c2; }
.legend-hint .dot { box-shadow: 0 0 7px 1px rgba(242, 238, 226, .28); }
.graph-loading { color: #d0a55f; }
.chart3d .webgl-fallback { color: #d5dedb; }

/* 星图之下数字：观星台签——稻金界栏 + 亮色读数 */
.st-stats { border-top: 1px solid rgba(208, 165, 95, .35); padding-top: 14px; }
.st-stats .st-stat b { color: #f2eee2; }
.st-stats .st-stat span { color: #b9c4c2; }
.st-stats .st-stat.wide span { font-family: var(--serif); color: #d5dedb; }

/* 侧栏入口：台签按钮，触控达标 */
.jump { min-height: 48px; border-color: rgba(208, 165, 95, .4); color: #f2eee2; }
.jump:hover { background: rgba(208, 165, 95, .14); border-color: #d0a55f; color: #fffdf7; }

@media (max-width: 600px) {
  .mode-switch { top: 8px; right: 8px; }
  .mode-switch button { padding: 0 13px; }
  .legend-hint { gap: 8px 10px; padding: 10px 12px 12px; }
  .legend-hint .dot { margin-left: 6px; }
  .legend-hint em { margin-left: 0; }
}
@media (prefers-reduced-motion: reduce) {
  .legend-hint .dot { animation: none; }
  .jump { transition: none; }
}
</style>
