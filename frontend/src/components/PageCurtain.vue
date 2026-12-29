<template>
  <!-- 换页过渡 v10：过渡 = 加载遮罩。
       导航开始即整幅盖住，等新页面真正就绪（接口安静 + 挂载绘制 +
       首屏图片/loading 指示消失）才揭开；时长由真实加载决定，
       最短展示 500ms 防闪烁，最长 3000ms 强制揭开防锁死。
       例外：管理员控制台（/admin）主打高效，不盖幕布、即时切换。 -->
  <div
    v-if="visible"
    class="page-gate"
    :class="[`m-${meta.motion}`, `is-${phase}`]"
    role="status"
    :aria-label="`${meta.label || '页面'}加载中`"
  >
    <div class="pg-paper" aria-hidden="true"></div>
    <div class="pg-center" aria-hidden="true">
      <span class="pg-seal">{{ meta.seal }}</span>
      <p class="pg-no mono">{{ meta.no }}</p>
      <h2 class="pg-label">{{ meta.label }}</h2>
      <div class="pg-track"><span :style="{ transform: `scaleX(${progress})` }"></span></div>
      <p class="pg-hint">{{ phase === 'opening' ? '入卷' : '展卷中' }}</p>
    </div>
    <div class="pg-edge" aria-hidden="true"></div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { gate } from '../utils/pageGate'

/* 就绪判定分层（.js 里的 gate 改不了，在组件层叠加）：
   1. gate.opening —— 路由完成 + 接口请求安静（gate 内 trackStart/trackEnd
      跟踪在途请求，最短 580ms、上限 1300ms 后置 opening）；
   2. nextTick + 双 rAF —— 新页面挂载并完成首帧绘制；
   3. 首屏图片 load/complete + 页面 loading 指示消失（轮询检测）；
   全部满足且展示满 MIN_MS 才揭开；超过 MAX_MS 无条件揭开。
   检测边界：未走统一 api 拦截器的请求、canvas/WebGL 内部加载、
   背景图（CSS background）无法感知，靠 MAX_MS 兜底。 */
const MIN_MS = 500
const MAX_MS = 3000
const REVEAL_MS = 460

const visible = ref(false)
const phase = ref('enter') // enter → closed（等待就绪）→ opening（揭开）
const progress = ref(0)
const meta = ref({ no: '00', label: '', seal: '卷', motion: 'scroll' })

let token = 0
let startedAt = 0
let gateReady = false
let timers = []
let rafIds = []
let pollTimer = 0
let progressTimer = 0
let savedOverflow = null
let firstCycle = true

const later = (fn, ms) => {
  const id = setTimeout(fn, ms)
  timers.push(id)
  return id
}
const clearTimers = () => {
  timers.forEach(clearTimeout)
  timers = []
  rafIds.forEach(cancelAnimationFrame)
  rafIds = []
  clearTimeout(pollTimer)
  clearInterval(progressTimer)
}
const sleep = (ms) => new Promise((r) => later(r, ms))
const twoFrames = () =>
  new Promise((r) => {
    rafIds.push(requestAnimationFrame(() => rafIds.push(requestAnimationFrame(r))))
  })

const lockScroll = () => {
  if (savedOverflow !== null) return
  savedOverflow = document.documentElement.style.overflow
  document.documentElement.style.overflow = 'hidden'
  document.documentElement.classList.add('page-covered')
}
const unlockScroll = () => {
  if (savedOverflow === null) return
  document.documentElement.style.overflow = savedOverflow
  savedOverflow = null
  document.documentElement.classList.remove('page-covered')
}

/* 等待期金线：不确定进度，缓生到约 72% 后呼吸停滞，就绪时补满 */
const runProgress = (mine) => {
  clearInterval(progressTimer)
  progressTimer = setInterval(() => {
    if (mine !== token || phase.value === 'opening') return
    const elapsed = performance.now() - startedAt
    const target = Math.min(0.72, 0.12 + (elapsed / 1600) * 0.6)
    progress.value += (target - progress.value) * 0.16
  }, 50)
}

/* 首屏未就绪信号：可见的 loading 遮罩/骨架 + 视口内未加载完的图片 */
const pendingSignals = () => {
  const root = document.querySelector('main') || document.body
  const loaders = root.querySelectorAll(
    '.el-loading-mask, .el-skeleton, [aria-busy="true"]'
  )
  for (const el of loaders) {
    if (el.offsetParent !== null || el.getClientRects().length) return true
  }
  const vh = window.innerHeight || 800
  for (const img of root.querySelectorAll('img')) {
    if (img.complete) continue
    if (img.loading === 'lazy') continue
    const r = img.getBoundingClientRect()
    if (r.bottom > 0 && r.top < vh * 1.15 && r.width > 0) return true
  }
  return false
}

const waitPageReady = async (mine) => {
  await nextTick()
  await twoFrames()
  /* 轮询图片/loading 指示，直到消失或逼近总上限；
     数据请求已由 gate 跟踪，这里只补 gate 看不见的部分 */
  while (mine === token) {
    if (!pendingSignals()) return
    if (performance.now() - startedAt >= MAX_MS - REVEAL_MS) return
    await sleep(70)
  }
}

const reveal = (mine) => {
  if (mine !== token || phase.value === 'opening') return
  clearInterval(progressTimer)
  progress.value = 1
  /* 金线补满一瞬再揭开，让「加载完成」可感知 */
  later(() => {
    if (mine !== token) return
    phase.value = 'opening'
    unlockScroll()
    later(() => {
      if (mine !== token) return
      visible.value = false
      phase.value = 'enter'
      progress.value = 0
    }, REVEAL_MS + 40)
  }, 170)
}

const tryReveal = async (mine) => {
  if (!gateReady) return
  await waitPageReady(mine)
  if (mine !== token) return
  const rest = MIN_MS - (performance.now() - startedAt)
  if (rest > 0) await sleep(rest)
  reveal(mine)
}

/* 管理员控制台识别：路由 meta.curtain 为 { no:'管', label:'后台 · 管理台' }，
   子路由继承父级 meta，故 /admin/* 全部命中；.js 路由层不改，在组件层跳过 */
const isAdminGate = () => gate.no === '管' || (gate.label || '').startsWith('后台')

/* 跳过幕布时作废当前周期：清定时器/轮询、解锁滚动、不残留不拦截点击 */
const cancelCurtain = () => {
  token += 1
  clearTimers()
  gateReady = false
  visible.value = false
  phase.value = 'enter'
  progress.value = 0
  unlockScroll()
}

const start = () => {
  /* 进入后台 / 后台内部切换：不盖幕布、不等待，即时切换；
     若前台幕布还盖着（如快速连点进后台），立即撤掉。
     从后台返回前台时目标是前台路由，恢复正常加载遮罩。 */
  if (isAdminGate()) {
    firstCycle = false
    cancelCurtain()
    return
  }
  /* 首次进入首页且开场未看过：开场本身就是遮罩，不再叠一层幕布抢它的前半段 */
  const introPending = (() => {
    try { return !sessionStorage.getItem('intro-seen') } catch { return false }
  })()
  if (firstCycle && introPending && (gate.label || '').startsWith('卷首')) {
    firstCycle = false
    return
  }
  firstCycle = false
  token += 1
  const mine = token
  clearTimers()
  gateReady = false
  startedAt = performance.now()
  meta.value = {
    no: gate.no || '00',
    label: gate.label || '',
    seal: gate.seal || '卷',
    motion: gate.motion || 'scroll'
  }
  const wasVisible = visible.value && phase.value !== 'opening'
  visible.value = true
  phase.value = wasVisible ? 'closed' : 'enter'
  progress.value = Math.min(progress.value, 0.12)
  lockScroll()
  if (!wasVisible) {
    rafIds.push(
      requestAnimationFrame(() =>
        rafIds.push(
          requestAnimationFrame(() => {
            if (mine === token && phase.value === 'enter') phase.value = 'closed'
          })
        )
      )
    )
  }
  runProgress(mine)
  /* 硬上限：导航取消、接口挂死、检测漏判，都不许把用户锁在幕布里 */
  later(() => reveal(mine), MAX_MS)
}

watch(
  () => gate.key,
  () => {
    if (gate.active) start()
  }
)
watch(
  () => gate.opening,
  (v) => {
    if (!v || !visible.value) return
    gateReady = true
    tryReveal(token)
  }
)
onMounted(() => {
  if (gate.active && !gate.opening) start()
})
onBeforeUnmount(() => {
  token += 1
  clearTimers()
  unlockScroll()
})
</script>

<style scoped>
.page-gate {
  position: fixed;
  inset: 0;
  z-index: 9980;
  overflow: hidden;
  /* 盖屏期间拦截点击——这正是遮罩的目的；揭开瞬间释放 */
  pointer-events: auto;
  --paper: linear-gradient(168deg, #f7f1e0 0%, #efe5cb 52%, #e7d9b8 100%);
  --ink: #2c352a;
  --sub: rgba(44, 53, 42, .62);
  --accent: #b08d4f;
  --track: rgba(44, 53, 42, .16);
  opacity: 0;
  transition: opacity 180ms ease-out;
}
.page-gate.is-closed,
.page-gate.is-opening { opacity: 1; }
.page-gate.is-opening {
  pointer-events: none;
  transform: translateY(-102%);
  transition: transform 460ms cubic-bezier(.7, 0, .25, 1);
}
/* 深色页（星图/地图/检索）：墨色幕布，揭开不刺眼 */
.m-scan {
  --paper: linear-gradient(168deg, #16211f 0%, #101917 55%, #0c1312 100%);
  --ink: #eef3ec;
  --sub: rgba(238, 243, 236, .6);
  --accent: #9fc3c9;
  --track: rgba(238, 243, 236, .18);
}
/* 试田/记田：暖纸；问田：水色纸（后台不盖幕布，m-fade 仅分享/404 用） */
.m-flip, .m-wipe { --paper: linear-gradient(168deg, #f8efdb, #efdfba); }
.m-ripple { --paper: linear-gradient(168deg, #eef2e6, #dde7d4); }
.m-fade { --paper: linear-gradient(168deg, #f6f3ea, #ece7d8); }

.pg-paper {
  position: absolute;
  inset: 0;
  background: var(--paper);
}
/* 底部金边：揭开时像卷轴下沿扫过 */
.pg-edge {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 2px;
  background: linear-gradient(90deg, transparent, var(--accent), transparent);
  opacity: .8;
}

.pg-center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0;
  padding: 24px;
  text-align: center;
  opacity: 0;
  transform: translateY(10px);
  transition: opacity 300ms ease-out 60ms, transform 380ms cubic-bezier(.16, 1, .3, 1) 60ms;
}
.is-closed .pg-center { opacity: 1; transform: translateY(0); }
.is-opening .pg-center {
  opacity: 0;
  transform: translateY(-14px);
  transition: opacity 200ms ease-in, transform 260ms ease-in;
}
.pg-seal {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border-radius: 9px;
  background: linear-gradient(152deg, #bd432c, #8d2b18);
  color: #fdf8ea;
  font-family: var(--callig, serif);
  font-size: 24px;
  line-height: 1;
  box-shadow: 0 12px 26px -14px rgba(90, 30, 16, .75);
}
.pg-no {
  margin-top: 20px;
  color: var(--accent);
  font-size: 11px;
  letter-spacing: .34em;
  text-indent: .34em;
}
.pg-label {
  margin-top: 8px;
  color: var(--ink);
  font-family: var(--serif, serif);
  font-size: clamp(26px, 4.6vw, 40px);
  font-weight: 600;
  letter-spacing: .22em;
  text-indent: .22em;
  line-height: 1.25;
}
.pg-track {
  margin-top: 26px;
  width: min(240px, 56vw);
  height: 2px;
  border-radius: 2px;
  background: var(--track);
  overflow: hidden;
}
.pg-track span {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, var(--accent), #e9cf9a);
  transform-origin: left center;
  transition: transform 180ms ease-out;
}
.pg-hint {
  margin-top: 14px;
  color: var(--sub);
  font-family: var(--serif, serif);
  font-size: 12.5px;
  letter-spacing: .3em;
  text-indent: .3em;
}

@media (prefers-reduced-motion: reduce) {
  .page-gate { transition: opacity 120ms linear; }
  .page-gate.is-opening { transform: none; opacity: 0; transition: opacity 140ms linear; }
  .pg-center { transition: opacity 120ms linear; transform: none; }
  .is-opening .pg-center { transform: none; }
}
</style>
