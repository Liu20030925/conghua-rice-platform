<template>
  <!-- 开场重做：「晨光入田」AI 分层版。背景为 AI 生成高清梯田晨雾图
       （intro-dawn-bg.webp），前景为 AI 生成稻穗特写（intro-rice-fg.webp，
       CSS mask 只留底部稻穗、轻微虚化），两层不同幅度视差形成真景深；
       再叠晨雾漂移、太阳辉光、浮尘与飞鸟（canvas）、胶片颗粒与电影黑边收起。
       点击任意处（或按钮）/ Esc 淡出进入首页；背景与卷首图不同，靠稍长的
       淡出+微缩放衔接，不生硬跳变。背景加载失败先回退 banner-dawn.jpg，
       再失败退暖色渐变。每会话只播一次（Home 控制），减少动态效果时静态呈现。 -->
  <div ref="root" class="intro" role="dialog" aria-modal="true" aria-label="开场，点击任意处进入首页" @click="enter">
    <div ref="photoWrap" class="layer layer-photo" aria-hidden="true">
      <img ref="photo" class="intro-photo" src="/images/intro-dawn-bg.webp" alt="" fetchpriority="high" @error="onPhotoError" decoding="async">
    </div>
    <div ref="fgWrap" class="layer layer-fg" aria-hidden="true">
      <img ref="photoFg" class="intro-photo-fg" src="/images/intro-rice-fg.webp" alt="" @error="onFgError" decoding="async">
    </div>
    <span ref="sun" class="intro-sun" aria-hidden="true"></span>
    <span class="intro-mist mist-a" aria-hidden="true"></span>
    <span class="intro-mist mist-b" aria-hidden="true"></span>
    <canvas ref="cv" class="intro-canvas" aria-hidden="true"></canvas>
    <span ref="grade" class="intro-grade" aria-hidden="true"></span>
    <span class="intro-veil" aria-hidden="true"></span>
    <span class="intro-grain" aria-hidden="true"></span>
    <span ref="barTop" class="intro-bar bar-top" aria-hidden="true"></span>
    <span ref="barBottom" class="intro-bar bar-bottom" aria-hidden="true"></span>
    <!-- 题字区局部暗色 scrim：径向渐隐压暗亮天空/金稻田，保证文字可读，无硬边。 -->
    <span ref="scrim" class="intro-scrim" aria-hidden="true"></span>

    <div ref="contentWrap" class="intro-content-wrap">
      <div class="intro-content">
        <p class="intro-kicker mono">CONGHUA RICE · 稻田长卷</p>
        <h1 class="intro-title font-callig" aria-label="墨田长卷"><span class="ch" aria-hidden="true">墨</span><span class="ch" aria-hidden="true">田</span><span class="ch" aria-hidden="true">长</span><span class="ch" aria-hidden="true">卷</span></h1>
        <p class="intro-sub">从化香米 · 一田两境</p>
        <button ref="enterBtn" class="intro-enter" type="button" @click="enter">
          <span>点击入田</span>
          <i class="ring" aria-hidden="true"></i>
        </button>
        <p class="intro-hint mono">知农事 · 识好米 · 善其烹</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import gsap from 'gsap'

const emit = defineEmits(['done'])

const root = ref(null)
const cv = ref(null)
const photo = ref(null)
const photoFg = ref(null)
const photoWrap = ref(null)
const fgWrap = ref(null)
const contentWrap = ref(null)
const sun = ref(null)
const grade = ref(null)
const barTop = ref(null)
const barBottom = ref(null)
const scrim = ref(null)
const enterBtn = ref(null)

const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches

let raf = 0
let ro = null
let ctx = null
let disposed = false
let leaving = false
let introTl = null
let prevOverflow = ''
let elapsed = 0
let lastNow = 0
let cw = 0
let ch = 0

/* 指针视差：目标值与缓动值分离，rAF 里逐层不同幅度，制造景深。 */
const par = { tx: 0, ty: 0, x: 0, y: 0 }

/* 浮尘光点：晨光里漂浮的花粉/尘埃，大小与明暗各异，缓慢上升左漂。 */
const motes = Array.from({ length: 72 }, () => ({
  x: Math.random(),
  y: Math.random(),
  r: 0.6 + Math.random() * 1.9,
  sp: 0.004 + Math.random() * 0.012,
  ph: Math.random() * Math.PI * 2,
  tw: 0.5 + Math.random() * 1.4
}))

/* 飞鸟：远空剪影，振翅掠过。只在上部天空区域出现，不抢题字。 */
const birds = Array.from({ length: 5 }, (_, i) => ({
  x: 1.08 + i * 0.14 + Math.random() * 0.08,
  y: 0.1 + Math.random() * 0.14,
  s: 7 + Math.random() * 7,
  sp: 0.028 + Math.random() * 0.02,
  ph: Math.random() * Math.PI * 2
}))

const drawCanvas = (t) => {
  if (!ctx || !cw || !ch) return
  ctx.clearRect(0, 0, cw, ch)

  for (const m of motes) {
    const x = (((m.x - t * m.sp) % 1) + 1) % 1
    const y = (((m.y - t * m.sp * 0.45) % 1) + 1) % 1
    const a = 0.14 + 0.3 * (0.5 + 0.5 * Math.sin(t * m.tw + m.ph))
    const px = x * cw + Math.sin(t * 0.4 + m.ph) * 14
    const py = y * ch
    const grad = ctx.createRadialGradient(px, py, 0, px, py, m.r * 4)
    grad.addColorStop(0, `rgba(255, 226, 160, ${a})`)
    grad.addColorStop(1, 'rgba(255, 226, 160, 0)')
    ctx.fillStyle = grad
    ctx.beginPath()
    ctx.arc(px, py, m.r * 4, 0, Math.PI * 2)
    ctx.fill()
  }

  ctx.strokeStyle = 'rgba(38, 34, 26, .55)'
  ctx.lineCap = 'round'
  for (const b of birds) {
    const x = (((b.x - t * b.sp) % 1.3) + 1.3) % 1.3 - 0.15
    const px = x * cw
    const py = (b.y + Math.sin(t * 0.6 + b.ph) * 0.008) * ch
    const flap = Math.sin(t * 5.2 + b.ph) * b.s * 0.42
    ctx.lineWidth = Math.max(1.1, b.s * 0.14)
    ctx.beginPath()
    ctx.moveTo(px - b.s, py + flap)
    ctx.quadraticCurveTo(px - b.s * 0.42, py - b.s * 0.34, px, py)
    ctx.quadraticCurveTo(px + b.s * 0.42, py - b.s * 0.34, px + b.s, py + flap)
    ctx.stroke()
  }
}

const applyParallax = () => {
  par.x += (par.tx - par.x) * 0.045
  par.y += (par.ty - par.y) * 0.045
  if (photoWrap.value) gsap.set(photoWrap.value, { x: par.x * -13, y: par.y * -7 })
  if (fgWrap.value) gsap.set(fgWrap.value, { x: par.x * -44, y: par.y * -18 })
  if (contentWrap.value) gsap.set(contentWrap.value, { x: par.x * 8, y: par.y * 5 })
}

const animate = (now) => {
  raf = 0
  if (disposed || document.hidden) return
  if (lastNow) elapsed += Math.min(now - lastNow, 100) / 1000
  lastNow = now
  applyParallax()
  drawCanvas(elapsed)
  raf = requestAnimationFrame(animate)
}

/* 切后台暂停时间轴与 rAF，回前台恢复；elapsed 只累积可见时长，浮尘/飞鸟不跳变。 */
const onVisibility = () => {
  if (document.hidden) {
    cancelAnimationFrame(raf)
    raf = 0
    lastNow = 0
    introTl?.pause()
  } else if (!disposed && !reduced) {
    introTl?.resume()
    if (!raf) raf = requestAnimationFrame(animate)
  }
}

const onMove = (e) => {
  par.tx = (e.clientX / window.innerWidth - 0.5) * 2
  par.ty = (e.clientY / window.innerHeight - 0.5) * 2
}

const onKey = (e) => {
  if (e.key === 'Escape') enter()
}

const CONTENT = '.intro-kicker, .intro-title .ch, .intro-sub, .intro-enter, .intro-hint'

/* 静态呈现（减少动态效果 / 照片加载失败）：亮出全部内容、收起黑边，绝不留不可见按钮。 */
const revealStatic = () => {
  if (!root.value) return
  gsap.set(root.value.querySelectorAll(CONTENT), { autoAlpha: 1, y: 0, scale: 1, clearProps: 'willChange' })
  gsap.set([barTop.value, barBottom.value], { scaleY: 0 })
  gsap.set(grade.value, { autoAlpha: 0.25 })
  gsap.set(sun.value, { autoAlpha: 0.7 })
  gsap.set(scrim.value, { autoAlpha: 1 })
  enterBtn.value?.focus({ preventScroll: true })
}

const onPhotoError = () => {
  /* AI 背景挂了先回退首页卷首照片；卷首图也挂了才退暖色渐变底 + 静态内容。 */
  if (photo.value && !photo.value.dataset.fallback) {
    photo.value.dataset.fallback = '1'
    photo.value.src = '/images/banner-dawn.webp'
    return
  }
  root.value?.classList.add('intro--fallback')
  introTl?.kill()
  introTl = null
  revealStatic()
}

const onFgError = () => {
  /* 前景稻穗层挂了只隐藏该层，背景与内容不受影响。 */
  if (fgWrap.value) fgWrap.value.style.display = 'none'
}

const playIn = () => {
  const q = (s) => root.value.querySelector(s)
  const qa = (s) => root.value.querySelectorAll(s)
  /* 分镜（约 2.9s，可随时点击/Esc 跳过）：
     0.0  贴近稻穗的暗画面，冷调压暗，电影黑边在场
     0.15 黑边收起，镜头拉远升起，晨光色温漫进来
     0.55 题字逐字浮现，太阳辉光亮起
     1.3  副题，1.5 按钮，1.75 提示；之后只剩雾/浮尘/飞鸟的呼吸感 */
  introTl = gsap.timeline({
    onComplete: () => {
      gsap.set(root.value?.querySelectorAll(CONTENT), { clearProps: 'willChange' })
      enterBtn.value?.focus({ preventScroll: true })
    }
  })
  introTl.fromTo(photo.value,
    { scale: 1.24, yPercent: 3.2 },
    { scale: 1.07, yPercent: 0, duration: 2.9, ease: 'power2.out' }, 0)
  introTl.fromTo(photoFg.value,
    { scale: 1.16, yPercent: 7, autoAlpha: 0.95 },
    { scale: 1.04, yPercent: 1, autoAlpha: 0.96, duration: 2.9, ease: 'power2.out' }, 0)
  introTl.to(grade.value, { autoAlpha: 0.22, duration: 1.9, ease: 'power1.inOut' }, 0.1)
  introTl.to(sun.value, { autoAlpha: 0.9, duration: 1.7, ease: 'power1.out' }, 0.35)
  introTl.to([barTop.value, barBottom.value], { scaleY: 0, duration: 1.15, ease: 'power3.inOut' }, 0.15)
  /* scrim 随题字浮现淡入：压暗题字区，冷调退去/辉光亮起后文字仍可读。 */
  introTl.to(scrim.value, { autoAlpha: 1, duration: 1.1, ease: 'power1.out' }, 0.45)
  introTl.fromTo(q('.intro-kicker'), { autoAlpha: 0, y: 14 }, { autoAlpha: 1, y: 0, duration: 0.6, ease: 'expo.out' }, 0.5)
  introTl.fromTo(qa('.intro-title .ch'),
    { autoAlpha: 0, y: 34, rotate: 1.6 },
    { autoAlpha: 1, y: 0, rotate: 0, duration: 0.9, ease: 'expo.out', stagger: 0.1 }, 0.65)
  introTl.fromTo(q('.intro-sub'), { autoAlpha: 0, y: 12 }, { autoAlpha: 1, y: 0, duration: 0.55, ease: 'expo.out' }, 1.3)
  introTl.fromTo(q('.intro-enter'), { autoAlpha: 0, scale: 0.86 }, { autoAlpha: 1, scale: 1, duration: 0.55, ease: 'back.out(1.6)' }, 1.5)
  introTl.fromTo(q('.intro-hint'), { autoAlpha: 0 }, { autoAlpha: 1, duration: 0.5 }, 1.78)
}

const enter = () => {
  if (leaving) return
  leaving = true
  introTl?.kill()
  introTl = null
  if (root.value) root.value.style.pointerEvents = 'none'
  if (reduced || !root.value) { emit('done'); return }
  /* 背景与卷首图不同：淡出稍长并微缩放，让两张稻田图交叉溶解而非跳变。 */
  gsap.to(root.value, { autoAlpha: 0, scale: 1.03, duration: 0.65, ease: 'power2.inOut', onComplete: () => emit('done') })
}

onMounted(() => {
  prevOverflow = document.body.style.overflow
  document.body.style.overflow = 'hidden'
  window.addEventListener('keydown', onKey)
  if (reduced) {
    gsap.set(photo.value, { scale: 1.07 })
    revealStatic()
    return
  }
  try {
    ctx = cv.value.getContext('2d')
    let lastW = 0
    let lastH = 0
    const resize = () => {
      if (!root.value || !cv.value) return
      const w = root.value.clientWidth || 1
      const h = root.value.clientHeight || 1
      if (w === lastW && h === lastH) return
      lastW = w
      lastH = h
      /* 与动效方案 WebGL 预算一致：像素比上限 1.6，canvas 2D 同样遵守。 */
      const dpr = Math.min(window.devicePixelRatio || 1, 1.6)
      cw = w
      ch = h
      cv.value.width = Math.round(w * dpr)
      cv.value.height = Math.round(h * dpr)
      ctx?.setTransform(dpr, 0, 0, dpr, 0, 0)
    }
    resize()
    ro = new ResizeObserver(resize)
    ro.observe(root.value)

    if (window.matchMedia('(pointer: fine)').matches) {
      window.addEventListener('pointermove', onMove, { passive: true })
    }
    document.addEventListener('visibilitychange', onVisibility)
    raf = requestAnimationFrame(animate)
    playIn()
  } catch (err) {
    console.warn('[intro] 初始化失败，降级为静态开场', err)
    revealStatic()
  }
})

onBeforeUnmount(() => {
  disposed = true
  document.body.style.overflow = prevOverflow
  cancelAnimationFrame(raf)
  introTl?.kill()
  introTl = null
  if (root.value) gsap.killTweensOf(root.value.querySelectorAll('*'))
  ro?.disconnect()
  window.removeEventListener('pointermove', onMove)
  window.removeEventListener('keydown', onKey)
  document.removeEventListener('visibilitychange', onVisibility)
  ctx = null
})
</script>

<style scoped>
.intro {
  position: fixed;
  inset: 0;
  z-index: 9999;
  overflow: hidden;
  cursor: pointer;
  background: linear-gradient(180deg, #2c2a20 0%, #6b5a35 52%, #2e2a1c 100%);
}
.layer {
  position: absolute;
  inset: -3.5%;
  will-change: transform;
}
.intro-photo {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: 50% 42%;
  transform-origin: 50% 62%;
  will-change: transform;
}
/* 近景前景：AI 稻穗特写图，mask 渐隐上部虚化区、只留底部左右稻穗，
   轻微模糊保留穗粒细节又与背景拉开景深；视差幅度大于背景层。 */
.layer-fg {
  inset: auto -7% -10% -7%;
  height: 62%;
}
.intro-photo-fg {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: 50% 100%;
  filter: blur(5px) saturate(1.12) brightness(1.03);
  -webkit-mask-image: linear-gradient(180deg, transparent 18%, rgba(0, 0, 0, .35) 48%, rgba(0, 0, 0, .85) 72%, #000 88%);
  mask-image: linear-gradient(180deg, transparent 18%, rgba(0, 0, 0, .35) 48%, rgba(0, 0, 0, .85) 72%, #000 88%);
  will-change: transform, opacity;
}
.intro-sun {
  position: absolute;
  top: -34vmax;
  right: -18vmax;
  width: 72vmax;
  height: 72vmax;
  background: radial-gradient(circle, rgba(255, 236, 190, .95) 0%, rgba(255, 205, 130, .45) 34%, rgba(255, 190, 110, 0) 68%);
  mix-blend-mode: screen;
  opacity: 0;
  pointer-events: none;
}
.intro-mist {
  position: absolute;
  left: -25%;
  width: 150%;
  height: 24%;
  background:
    radial-gradient(46% 90% at 28% 50%, rgba(255, 248, 232, .5), transparent 70%),
    radial-gradient(38% 80% at 68% 46%, rgba(255, 244, 224, .42), transparent 70%),
    radial-gradient(30% 70% at 88% 54%, rgba(255, 250, 238, .34), transparent 70%);
  filter: blur(26px);
  pointer-events: none;
  will-change: transform, opacity;
}
.mist-a {
  top: 15%;
  animation: mist-drift-a 11s ease-in-out infinite alternate;
}
.mist-b {
  top: 27%;
  opacity: .75;
  animation: mist-drift-b 15s ease-in-out infinite alternate;
}
@keyframes mist-drift-a {
  from { transform: translate3d(-2.2%, 0, 0); opacity: .8; }
  to { transform: translate3d(2.4%, -1.5%, 0); opacity: 1; }
}
@keyframes mist-drift-b {
  from { transform: translate3d(2%, 0, 0); opacity: .6; }
  to { transform: translate3d(-2.6%, 1.2%, 0); opacity: .85; }
}
.intro-canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}
/* 冷调压暗层：开场先暗后亮，模拟天光漫进田里的色温变化，动画只改 opacity。 */
.intro-grade {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(18, 24, 38, .62) 0%, rgba(30, 28, 30, .34) 46%, rgba(52, 34, 12, .5) 100%);
  pointer-events: none;
}
.intro-veil {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(58% 46% at 50% 46%, rgba(24, 18, 8, .34), transparent 72%),
    radial-gradient(125% 95% at 50% 42%, transparent 52%, rgba(16, 13, 7, .42) 100%),
    linear-gradient(180deg, rgba(16, 13, 7, .18), transparent 30%, transparent 66%, rgba(16, 13, 7, .38));
  pointer-events: none;
}
.intro-grain {
  position: absolute;
  inset: -12%;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='160' height='160'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.9' numOctaves='2' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='160' height='160' filter='url(%23n)' opacity='0.55'/%3E%3C/svg%3E");
  opacity: .07;
  mix-blend-mode: overlay;
  pointer-events: none;
  animation: grain-shift .9s steps(4) infinite;
}
@keyframes grain-shift {
  0% { transform: translate3d(0, 0, 0); }
  25% { transform: translate3d(-2%, 1.4%, 0); }
  50% { transform: translate3d(1.6%, -1%, 0); }
  75% { transform: translate3d(-1%, -1.8%, 0); }
  100% { transform: translate3d(0, 0, 0); }
}
.intro-bar {
  position: absolute;
  left: 0;
  right: 0;
  height: 7.5vh;
  background: #0c0a07;
  pointer-events: none;
  will-change: transform;
}
.bar-top { top: 0; transform-origin: 50% 0; }
.bar-bottom { bottom: 0; transform-origin: 50% 100%; }
.intro--fallback .layer,
.intro--fallback .intro-sun,
.intro--fallback .intro-mist,
.intro--fallback .intro-canvas { display: none; }

/* 题字区局部 scrim：深墨绿径向渐隐，只压暗文字背后区域，不整屏压暗、无卡片感。
   位于太阳辉光/晨雾/颗粒之上、文字之下，随题字淡入（JS 控制 opacity）。 */
.intro-scrim {
  position: absolute;
  left: 50%;
  top: 47%;
  width: min(980px, 96vw);
  height: min(680px, 86vh);
  transform: translate(-50%, -50%);
  background:
    radial-gradient(52% 50% at 50% 44%, rgba(14, 20, 12, .58) 0%, rgba(16, 22, 13, .44) 42%, rgba(18, 24, 14, .22) 66%, rgba(18, 24, 14, 0) 82%),
    radial-gradient(38% 34% at 50% 72%, rgba(26, 18, 8, .34) 0%, rgba(26, 18, 8, 0) 78%);
  opacity: 0;
  pointer-events: none;
  will-change: opacity;
}
.intro-content-wrap {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  will-change: transform;
}
.intro-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  padding: 0 20px;
  transform: translateY(-3vh);
}
.intro-content > * {
  will-change: transform, opacity;
}
.intro-kicker {
  color: #ffe9b8;
  font-size: 11px;
  letter-spacing: .34em;
  text-indent: .34em;
  opacity: 0;
  text-shadow: 0 1px 2px rgba(10, 8, 2, .92), 0 2px 10px rgba(12, 10, 3, .8), 0 0 24px rgba(14, 12, 4, .55);
}
.intro-title {
  margin: 18px 0 0;
  font-size: clamp(64px, 12vw, 168px);
  font-weight: 400;
  line-height: 1;
  letter-spacing: .08em;
  color: #fff7e8;
}
.intro-title .ch {
  display: inline-block;
  opacity: 0;
  text-shadow: 0 2px 3px rgba(12, 10, 4, .88), 0 4px 18px rgba(16, 12, 4, .78), 0 12px 48px rgba(20, 14, 4, .62), 0 0 2px rgba(12, 10, 4, .6);
  will-change: transform, opacity;
}
.intro-sub {
  margin: 22px 0 0;
  font-family: var(--serif);
  font-size: 16px;
  letter-spacing: .3em;
  text-indent: .3em;
  color: #fffaf0;
  opacity: 0;
  text-shadow: 0 1px 2px rgba(10, 8, 2, .92), 0 2px 12px rgba(12, 10, 3, .82), 0 0 28px rgba(14, 12, 4, .55);
}
.intro-enter {
  position: relative;
  margin-top: clamp(40px, 7vh, 72px);
  min-width: 200px;
  min-height: 56px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  border: 1px solid rgba(255, 240, 212, .85);
  border-radius: 999px;
  background: rgba(16, 20, 12, .6);
  box-shadow: 0 6px 28px rgba(10, 8, 3, .45), inset 0 1px 0 rgba(255, 244, 220, .22);
  text-shadow: 0 1px 3px rgba(8, 6, 2, .85);
  -webkit-backdrop-filter: blur(7px);
  backdrop-filter: blur(7px);
  color: #fff7e8;
  font-family: var(--serif);
  font-size: 15px;
  letter-spacing: .2em;
  text-indent: .2em;
  cursor: pointer;
  opacity: 0;
  transition: background var(--dur-hover), color var(--dur-hover);
}
.intro-enter:hover {
  background: #fff7e8;
  color: var(--ink);
  text-shadow: none;
}
.intro-enter:focus-visible {
  outline: 2px solid #f0d49a;
  outline-offset: 4px;
}
.intro-enter .ring {
  position: absolute;
  inset: -9px;
  border: 1px solid rgba(255, 240, 212, .55);
  border-radius: 999px;
  animation: intro-pulse 2.4s var(--ease-out) infinite;
  pointer-events: none;
}
@keyframes intro-pulse {
  0% { transform: scale(.96); opacity: .8; }
  70% { transform: scale(1.12); opacity: 0; }
  100% { transform: scale(1.12); opacity: 0; }
}
.intro-hint {
  margin: 26px 0 0;
  color: rgba(255, 248, 235, .9);
  font-size: 10px;
  letter-spacing: .22em;
  opacity: 0;
  text-shadow: 0 1px 2px rgba(10, 8, 2, .92), 0 2px 10px rgba(12, 10, 3, .82), 0 0 22px rgba(14, 12, 4, .55);
}
@media (prefers-reduced-motion: reduce) {
  .intro-enter .ring,
  .intro-mist,
  .intro-grain { animation: none; }
}
</style>
