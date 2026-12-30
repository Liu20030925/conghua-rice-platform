<template>
  <canvas ref="canvasEl" class="ambient-field" aria-hidden="true"></canvas>
</template>

<script setup>
/**
 * 全站氛围层：金色稻尘在纸面上缓缓漂移，三层景深随鼠标视差错动，
 * 像阳光下田野里浮动的稻花粉。只挂在前台布局，管理员后台不用。
 * 纯 Canvas 2D，粒子数克制；reduced-motion / 触屏时静态一帧。
 */
import { onMounted, onUnmounted, ref } from 'vue'

const canvasEl = ref(null)
let raf = 0
let particles = []
let W = 0
let H = 0
let mx = 0
let my = 0
let tx = 0
let ty = 0
let running = false

const COLORS = ['208,165,95', '232,196,118', '143,181,115', '201,180,88']

function resize() {
  const c = canvasEl.value
  if (!c) return
  const dpr = Math.min(window.devicePixelRatio || 1, 1.6)
  W = window.innerWidth
  H = window.innerHeight
  c.width = W * dpr
  c.height = H * dpr
  c.getContext('2d').setTransform(dpr, 0, 0, dpr, 0, 0)
}

function seed() {
  const count = Math.min(90, Math.floor((W * H) / 22000))
  particles = Array.from({ length: count }, () => {
    const depth = Math.random() // 0 远 1 近
    return {
      x: Math.random() * W,
      y: Math.random() * H,
      r: 0.8 + depth * 2.4,
      depth,
      color: COLORS[Math.random() < 0.62 ? 0 : Math.random() < 0.6 ? 1 : Math.random() < 0.5 ? 2 : 3],
      vy: -(0.05 + depth * 0.16),
      sway: Math.random() * Math.PI * 2,
      swaySpeed: 0.002 + Math.random() * 0.004,
      alpha: 0.14 + depth * 0.4
    }
  })
}

function draw(t) {
  const c = canvasEl.value
  if (!c) return
  const ctx = c.getContext('2d')
  ctx.clearRect(0, 0, W, H)
  mx += (tx - mx) * 0.04
  my += (ty - my) * 0.04
  for (const p of particles) {
    p.y += p.vy
    p.sway += p.swaySpeed
    if (p.y < -8) { p.y = H + 8; p.x = Math.random() * W }
    const px = p.x + Math.sin(p.sway) * (6 + p.depth * 14) + mx * p.depth * 26
    const py = p.y + my * p.depth * 18
    const twinkle = 0.75 + Math.sin(t * 0.0016 + p.sway * 3) * 0.25
    const grad = ctx.createRadialGradient(px, py, 0, px, py, p.r * 3.2)
    grad.addColorStop(0, `rgba(${p.color},${(p.alpha * twinkle).toFixed(3)})`)
    grad.addColorStop(1, `rgba(${p.color},0)`)
    ctx.fillStyle = grad
    ctx.beginPath()
    ctx.arc(px, py, p.r * 3.2, 0, Math.PI * 2)
    ctx.fill()
  }
}

function loop(t) {
  if (!running) return
  draw(t)
  raf = requestAnimationFrame(loop)
}

function onMove(e) {
  tx = (e.clientX / W - 0.5) * 2
  ty = (e.clientY / H - 0.5) * 2
}

function onResize() {
  resize()
  seed()
}

onMounted(() => {
  resize()
  seed()
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const coarse = window.matchMedia('(pointer: coarse)').matches
  if (reduced) {
    draw(0)
    return
  }
  running = true
  raf = requestAnimationFrame(loop)
  window.addEventListener('resize', onResize)
  if (!coarse) window.addEventListener('pointermove', onMove, { passive: true })
})

onUnmounted(() => {
  running = false
  cancelAnimationFrame(raf)
  window.removeEventListener('resize', onResize)
  window.removeEventListener('pointermove', onMove)
})
</script>

<style scoped>
.ambient-field {
  position: fixed;
  inset: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 2;
}
</style>
