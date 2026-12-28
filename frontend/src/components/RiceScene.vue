<template>
  <!-- 登录 / 注册背景：一片悬浮的米粒，按透视投影绕轴缓慢旋转。
       指针移动时整片米粒反向偏移，与前景册页形成视差；
       每粒米带微滚转与上下浮沉，近大远小、越远越淡。
       系统开启「减少动态效果」时不启动动画，只画一帧静态。 -->
  <div class="rice-scene" aria-hidden="true">
    <canvas ref="cv" class="rs-canvas"></canvas>
    <span class="rs-halo"></span>
    <span class="rs-horizon"></span>
    <span class="rs-vignette"></span>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'

const cv = ref(null)
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches

let raf = 0
let ctx = null
let W = 0
let H = 0
let dpr = 1
let angle = 0
let last = 0
let lastPx = ''
let lastPy = ''

/* 指针偏移：目标值与实际值分开，缓动追上去才有“云在动”的黏滞感 */
const pointer = { tx: 0, ty: 0, x: 0, y: 0 }

const FOCAL = 900
const CAM_Z = 1500
const grains = []

const build = (n) => {
  grains.length = 0
  for (let i = 0; i < n; i++) {
    grains.push({
      theta: Math.random() * Math.PI * 2,
      band: (Math.random() - 0.5) * 2.1,
      radius: 380 + Math.random() * 860,
      size: 1.1 + Math.random() * 2.3,
      spin: Math.random() * Math.PI,
      speed: 0.5 + Math.random() * 0.9,
      warm: Math.random(),
      tumble: 0.06 + Math.random() * 0.22,
      floatAmp: 6 + Math.random() * 18,
      floatSpd: 0.3 + Math.random() * 0.6,
      floatPh: Math.random() * Math.PI * 2
    })
  }
}

const resize = () => {
  const el = cv.value
  if (!el) return
  dpr = Math.min(window.devicePixelRatio || 1, 2)
  W = el.clientWidth
  H = el.clientHeight
  el.width = Math.round(W * dpr)
  el.height = Math.round(H * dpr)
  ctx = el.getContext('2d')
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
  build(W < 700 ? 80 : 180)
}

const draw = (dt) => {
  if (!ctx) return
  ctx.clearRect(0, 0, W, H)
  const cx = W / 2
  const cy = H * 0.46
  const t = dt / 1000
  angle += t * 0.14
  pointer.x += (pointer.tx - pointer.x) * 0.05
  pointer.y += (pointer.ty - pointer.y) * 0.05

  const px = (pointer.x / 150).toFixed(3)
  const py = (pointer.y / 90).toFixed(3)
  if (px !== lastPx || py !== lastPy) {
    document.documentElement.style.setProperty('--auth-px', px)
    document.documentElement.style.setProperty('--auth-py', py)
    lastPx = px
    lastPy = py
  }

  for (const g of grains) {
    const th = g.theta + angle * g.speed
    const x3 = Math.cos(th) * g.radius
    const z3 = Math.sin(th) * g.radius * 0.9
    const y3 = g.band * g.radius * 0.62 + Math.sin(th * 1.7 + g.spin) * 26 + Math.sin(t * g.floatSpd + g.floatPh) * g.floatAmp
    const zc = z3 + CAM_Z
    if (zc < 120) continue

    const s = FOCAL / zc
    const x2 = cx + (x3 - pointer.x) * s
    const y2 = cy + (y3 - pointer.y) * s
    const rx = g.size * s * 6.6
    const ry = rx * 2.05
    const near = Math.max(0, Math.min(1, (s - 0.3) / 0.95))
    const alpha = 0.05 + near * 0.6

    ctx.save()
    ctx.translate(x2, y2)
    ctx.rotate(g.spin + th * 0.35 + Math.sin(t * g.tumble + g.spin) * 0.5)
    ctx.beginPath()
    ctx.moveTo(0, -ry)
    ctx.quadraticCurveTo(rx * 1.18, -ry * 0.06, 0, ry)
    ctx.quadraticCurveTo(-rx * 1.18, -ry * 0.06, 0, -ry)
    ctx.closePath()
    const grad = ctx.createLinearGradient(-rx, -ry, rx, ry)
    const base = g.warm > 0.72 ? '226, 198, 148' : '246, 240, 225'
    grad.addColorStop(0, `rgba(${base}, ${alpha * 0.98})`)
    grad.addColorStop(0.5, `rgba(${base}, ${alpha * 0.7})`)
    grad.addColorStop(1, `rgba(${base}, ${alpha * 0.2})`)
    ctx.fillStyle = grad
    ctx.fill()
    ctx.restore()
  }
}

const loop = (now) => {
  const dt = Math.min(48, now - last || 16)
  last = now
  draw(dt)
  raf = requestAnimationFrame(loop)
}

const onMove = (e) => {
  const t = e.touches ? e.touches[0] : e
  pointer.tx = (t.clientX / window.innerWidth - 0.5) * 150
  pointer.ty = (t.clientY / window.innerHeight - 0.5) * 90
}

onMounted(() => {
  resize()
  window.addEventListener('resize', resize)
  window.addEventListener('pointermove', onMove, { passive: true })
  if (reduced) {
    draw(16)
    return
  }
  last = performance.now()
  raf = requestAnimationFrame(loop)
})

onBeforeUnmount(() => {
  cancelAnimationFrame(raf)
  window.removeEventListener('resize', resize)
  window.removeEventListener('pointermove', onMove)
})
</script>

<style scoped>
.rice-scene {
  position: fixed;
  inset: 0;
  z-index: 0;
  overflow: hidden;
  pointer-events: none;
  background:
    radial-gradient(120% 80% at 50% 8%, #26231b 0%, #1a1812 48%, #12110d 100%);
}
.rs-canvas { position: absolute; inset: 0; width: 100%; height: 100%; }
.rs-halo {
  position: absolute; left: 50%; top: 42%;
  width: min(92vw, 960px); aspect-ratio: 1;
  transform: translate(-50%, -50%);
  background: radial-gradient(circle, rgba(214, 172, 104, .18), rgba(214, 172, 104, .05) 42%, transparent 68%);
  pointer-events: none;
}
.rs-horizon {
  position: absolute; left: 0; right: 0; bottom: 0; height: 36vh;
  background: linear-gradient(180deg, transparent, rgba(23, 22, 16, .6) 62%, #12110d 100%);
}
/* 暗部晕影：把四角压暗，米粒更聚在画面中间 */
.rs-vignette {
  position: absolute; inset: 0;
  background: radial-gradient(120% 100% at 50% 44%, transparent 58%, rgba(10, 9, 7, .55) 100%);
  pointer-events: none;
}
</style>
