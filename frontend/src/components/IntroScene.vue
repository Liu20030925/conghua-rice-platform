<template>
  <!-- 开场：进入首页前的一段 3D 稻田镜头。相机从稻丛里升起拉远，题字与「入田」按钮依次浮现。
       点击任意处（或按钮）淡出并进入首页。每次会话只播一次，减少动态效果时不渲染 3D。 -->
  <div ref="root" class="intro" aria-label="开场" @click="enter">
    <canvas ref="cv" class="intro-canvas"></canvas>
    <span class="intro-veil" aria-hidden="true"></span>

    <div class="intro-content" @click.stop>
      <p class="intro-kicker mono">CONGHUA RICE · 稻田长卷</p>
      <h1 class="intro-title font-callig">墨田长卷</h1>
      <p class="intro-sub">从化香米 · 一田两境</p>
      <button class="intro-enter" type="button" @click="enter">
        <span>点击入田</span>
        <i class="ring" aria-hidden="true"></i>
      </button>
      <p class="intro-hint mono">知农事 · 识好米 · 善其烹</p>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import * as THREE from 'three'
import gsap from 'gsap'
import { createRiceField } from '../utils/riceField'

const emit = defineEmits(['done'])

const root = ref(null)
const cv = ref(null)

const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches

let renderer = null
let camera = null
let field = null
let raf = 0
let ro = null
let disposed = false
let lastFrame = 0
let t0 = 0
let leaving = false

const cam = { y: 2.1, z: 8, lookY: 1.1, px: 0, py: 0, pxE: 0, pyE: 0 }

const renderFrame = () => {
  if (!renderer || !camera || !field) return
  const t = (performance.now() - t0) / 1000
  field.update(t)

  cam.pxE += (cam.px - cam.pxE) * 0.05
  cam.pyE += (cam.py - cam.pyE) * 0.05
  const idleX = Math.sin(t * 0.2) * 0.6
  const idleY = Math.sin(t * 0.14) * 0.2
  camera.position.set(cam.pxE * 1.1 + idleX, cam.y + cam.pyE * 0.35 + idleY, cam.z)
  camera.lookAt(cam.pxE * 0.5, cam.lookY, -12)
  renderer.render(field.scene, camera)
}

const animate = (now) => {
  raf = 0
  if (disposed || document.hidden) return
  if (now - lastFrame >= 33) {
    lastFrame = now
    renderFrame()
  }
  raf = requestAnimationFrame(animate)
}

const onMove = (e) => {
  cam.px = (e.clientX / window.innerWidth - 0.5) * 2
  cam.py = (e.clientY / window.innerHeight - 0.5) * 2
}

const playIn = () => {
  const tl = gsap.timeline()
  tl.to(cam, { y: 4.4, z: 17, lookY: 2.5, duration: 4.2, ease: 'power2.inOut' }, 0)
  tl.fromTo('.intro-kicker', { autoAlpha: 0, y: 14 }, { autoAlpha: 1, y: 0, duration: 0.7, ease: 'expo.out' }, 0.5)
  tl.fromTo('.intro-title', { autoAlpha: 0, y: 26 }, { autoAlpha: 1, y: 0, duration: 1.0, ease: 'expo.out' }, 0.8)
  tl.fromTo('.intro-sub', { autoAlpha: 0, y: 12 }, { autoAlpha: 1, y: 0, duration: 0.6, ease: 'expo.out' }, 1.5)
  tl.fromTo('.intro-enter', { autoAlpha: 0, scale: 0.85 }, { autoAlpha: 1, scale: 1, duration: 0.6, ease: 'back.out(1.7)' }, 1.9)
  tl.fromTo('.intro-hint', { autoAlpha: 0 }, { autoAlpha: 1, duration: 0.6 }, 2.2)
}

const enter = () => {
  if (leaving) return
  leaving = true
  gsap.to(root.value, { autoAlpha: 0, scale: 1.04, duration: 0.7, ease: 'power2.inOut', onComplete: () => emit('done') })
}

onMounted(() => {
  document.body.style.overflow = 'hidden'
  if (reduced) {
    gsap.set(['.intro-kicker', '.intro-title', '.intro-sub', '.intro-enter', '.intro-hint'], { autoAlpha: 1 })
    return
  }
  try {
    field = createRiceField({ rows: 24, cols: 44, ambient: true })
    camera = new THREE.PerspectiveCamera(54, 1, 0.1, 320)
    renderer = new THREE.WebGLRenderer({ canvas: cv.value, antialias: true, alpha: true, powerPreference: 'high-performance' })
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
    renderer.shadowMap.enabled = true
    renderer.shadowMap.type = THREE.PCFSoftShadowMap
    renderer.toneMapping = THREE.ACESFilmicToneMapping
    renderer.toneMappingExposure = 1.1
    renderer.setClearColor(0x000000, 0)

    const resize = () => {
      if (!renderer) return
      const w = root.value.clientWidth || 1
      const h = root.value.clientHeight || 1
      camera.aspect = w / h
      camera.updateProjectionMatrix()
      renderer.setSize(w, h, false)
    }
    resize()
    ro = new ResizeObserver(resize)
    ro.observe(root.value)

    window.addEventListener('pointermove', onMove, { passive: true })
    t0 = performance.now()
    raf = requestAnimationFrame(animate)
    playIn()
  } catch (err) {
    console.warn('[intro] 初始化失败', err)
  }
})

onBeforeUnmount(() => {
  disposed = true
  document.body.style.overflow = ''
  cancelAnimationFrame(raf)
  ro?.disconnect()
  window.removeEventListener('pointermove', onMove)
  field?.dispose()
  renderer?.dispose()
  renderer?.domElement?.remove()
  field = camera = renderer = null
})
</script>

<style scoped>
.intro {
  position: fixed;
  inset: 0;
  z-index: 9999;
  overflow: hidden;
  cursor: pointer;
  background: linear-gradient(180deg, #d9c39a 0%, #e8d7ae 50%, #f0e2bd 100%);
}
.intro-canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}
.intro-veil {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(120% 90% at 50% 10%, transparent 42%, rgba(33, 31, 25, .16) 100%),
    linear-gradient(180deg, rgba(33, 31, 25, .05), transparent 42%, transparent 62%, rgba(33, 31, 25, .2));
  pointer-events: none;
}
.intro-content {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  cursor: default;
}
.intro-kicker {
  color: var(--gold-ink);
  font-size: 11px;
  letter-spacing: .34em;
  text-indent: .34em;
  opacity: 0;
}
.intro-title {
  margin: 18px 0 0;
  font-size: clamp(64px, 12vw, 168px);
  font-weight: 400;
  line-height: 1;
  letter-spacing: .08em;
  color: var(--ink-strong);
  opacity: 0;
  text-shadow: 0 2px 30px rgba(33, 31, 25, .16);
}
.intro-sub {
  margin: 22px 0 0;
  font-family: var(--serif);
  font-size: 16px;
  letter-spacing: .3em;
  text-indent: .3em;
  color: var(--ink-3);
  opacity: 0;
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
  border: 1px solid var(--ink);
  border-radius: 999px;
  background: var(--paper-warm);
  color: var(--ink);
  font-family: var(--serif);
  font-size: 15px;
  letter-spacing: .2em;
  text-indent: .2em;
  cursor: pointer;
  opacity: 0;
  transition: background var(--dur-hover), color var(--dur-hover), transform var(--dur-hover);
}
.intro-enter:hover {
  background: var(--ink);
  color: var(--paper-warm);
}
.intro-enter .ring {
  position: absolute;
  inset: -9px;
  border: 1px solid rgba(33, 31, 25, .35);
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
  color: var(--muted);
  font-size: 10px;
  letter-spacing: .22em;
  opacity: 0;
}
@media (prefers-reduced-motion: reduce) {
  .intro-enter .ring { animation: none; }
}
</style>
