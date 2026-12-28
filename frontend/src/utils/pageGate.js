/**
 * 换页幕布：路由切换时先把整幅纸面合上，等新页面备好再拉开。
 *
 * 解决两件事：
 *   1. 不让人看到「骨架已渲染、数据还没回来」的半成品；
 *   2. 节奏统一 —— 从点击到开始拉开固定 580ms，谁都不快谁都不慢；
 *      只有接口真的慢（>580ms）才顺延，最多到 1300ms，绝不无限等。
 *
 * 幕布形态按页面特色分五种（meta.curtain.motion）：
 *   scroll 上下合拢 / turn 左右翻页 / scan 横向闸门带扫描线 / blot 墨点晕开 / fade 淡入
 */
import { nextTick, reactive } from 'vue'

export const gate = reactive({
  active: false, // 幕布是否挂载
  opening: false, // 是否正在拉开
  no: '00',
  label: '',
  seal: '卷',
  motion: 'scroll',
  key: 0
})

let inflight = 0
let armed = false
let token = 0
let timer = 0
let watchdog = 0
let beginAt = 0

const TOTAL_MS = 580 // 点击 → 开始拉开：全站统一节奏
const HARD_CAP = 1300 // 接口实在慢时的上限
const OPEN_MS = 460 // 拉开时长（与组件里的动画时长一致）

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const twoFrames = () => new Promise((resolve) => requestAnimationFrame(() => requestAnimationFrame(resolve)))

/** 请求起飞：只有幕布合上之后发起的请求才计入（上一页的尾巴不算） */
export const trackStart = () => {
  if (armed) inflight += 1
}
export const trackEnd = () => {
  if (armed && inflight > 0) inflight -= 1
}

export function begin(meta = {}) {
  token += 1
  armed = true
  inflight = 0
  beginAt = performance.now()
  gate.no = meta.no || '00'
  gate.label = meta.label || ''
  gate.seal = meta.seal || '卷'
  gate.motion = meta.motion || 'scroll'
  gate.opening = false
  gate.active = true
  gate.key += 1
  clearTimeout(timer)
  /* 兜底：导航被中途取消（afterEach 不触发）时也不会把用户锁在幕布里 */
  clearTimeout(watchdog)
  watchdog = setTimeout(() => {
    if (gate.active && !gate.opening) open()
  }, 4000)
}

function open() {
  clearTimeout(watchdog)
  armed = false
  inflight = 0
  gate.opening = true
  clearTimeout(timer)
  timer = setTimeout(() => {
    gate.active = false
    gate.opening = false
  }, OPEN_MS + 60)
}

/** 等到「没有在途请求」：连续 quiet 毫秒无请求才算安静，避免两段式请求之间误判 */
async function waitIdle(max, quiet = 90) {
  const from = performance.now()
  let silentSince = 0
  while (performance.now() - from < max) {
    if (inflight === 0) {
      if (!silentSince) silentSince = performance.now()
      else if (performance.now() - silentSince >= quiet) return
    } else {
      silentSince = 0
    }
    await sleep(28)
  }
}

export async function settle() {
  // 登录/注册这类不挂幕布的页面，afterEach 也会调到这里，直接返回
  if (!gate.active || gate.opening) return
  const mine = token
  await nextTick()
  await twoFrames()
  if (mine !== token) return

  /* 等数据，但只在统一节奏之内等：先按 TOTAL_MS 定死，数据慢了才顺延（上限 HARD_CAP） */
  const remain = Math.max(120, beginAt + HARD_CAP - performance.now())
  await waitIdle(remain)
  if (mine !== token) return

  const target = Math.min(Math.max(performance.now(), beginAt + TOTAL_MS), beginAt + HARD_CAP)
  const rest = target - performance.now()
  if (rest > 0) await sleep(rest)
  if (mine !== token) return

  open()
}
