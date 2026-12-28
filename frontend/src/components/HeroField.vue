<template>
  <!-- 卷首「画心」里的活体稻田：真实光照稻田 + 远山 + 漂浮墨点。
       只自转/跟指针/跟滚动，不接点击，纯视觉层。WebGL 失败时画布透明，静态照片顶替。 -->
  <div ref="root" class="hero-field" aria-hidden="true">
    <canvas ref="cv" class="hf-canvas"></canvas>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import * as THREE from 'three'
import gsap from 'gsap'
import { ScrollTrigger } from 'gsap/ScrollTrigger'
import { createRiceField } from '../utils/riceField'

gsap.registerPlugin(ScrollTrigger)

const root = ref(null)
const cv = ref(null)

const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches

let renderer = null
let camera = null
let field = null
let raf = 0
let ro = null
let io = null
let st = null
let disposed = false
let inView = true
let lastFrame = 0
let t0 = 0

const cam = { scroll: 0, px: 0, py: 0, pxE: 0, pyE: 0 }

const renderFrame = (tOverride) => {
  if (!renderer || !camera || !field) return
  const t = tOverride ?? (performance.now() - t0) / 1000
  field.update(t)

  cam.pxE += (cam.px - cam.pxE) * 0.05
  cam.pyE += (cam.py - cam.pyE) * 0.05
  const sc = cam.scroll
  const idleX = reduced ? 0 : Math.sin(t * 0.22) * 0.5
  const idleY = reduced ? 0 : Math.sin(t * 0.16) * 0.18
  camera.position.set(cam.pxE * 0.8 + idleX, 3.4 + sc * 2.0 + cam.pyE * 0.3 + idleY, 13 - sc * 1.6)
  camera.lookAt(cam.pxE * 0.4, 2.3 + sc * 0.7, -9 - sc * 1.4)
  renderer.render(field.scene, camera)
}

const animate = (now) => {
  raf = 0
  if (disposed || document.hidden || !inView) return
  if (now - lastFrame >= 33) {
    lastFrame = now
    renderFrame()
  }
  raf = requestAnimationFrame(animate)
}

const syncPlayback = () => {
  cancelAnimationFrame(raf)
  raf = 0
  if (disposed || !renderer || document.hidden || !inView) return
  raf = requestAnimationFrame(animate)
}

const onVisibility = () => syncPlayback()

const onMove = (e) => {
  const el = root.value
  if (!el) return
  const r = el.getBoundingClientRect()
  cam.px = ((e.clientX - r.left) / r.width - 0.5) * 2
  cam.py = ((e.clientY - r.top) / r.height - 0.5) * 2
}

onMounted(() => {
  try {
    field = createRiceField()
    camera = new THREE.PerspectiveCamera(46, 1, 0.1, 300)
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
      if (reduced) renderFrame(0.6)
    }
    resize()
    ro = new ResizeObserver(resize)
    ro.observe(root.value)

    io = new IntersectionObserver(([entry]) => {
      inView = entry.isIntersecting
      syncPlayback()
    }, { rootMargin: '120px' })
    io.observe(root.value)

    root.value.addEventListener('pointermove', onMove, { passive: true })

    if (!reduced) {
      st = gsap.to(cam, {
        scroll: 1,
        ease: 'none',
        scrollTrigger: { trigger: root.value, start: 'top bottom', end: 'bottom top', scrub: 0.6 }
      })
      document.addEventListener('visibilitychange', onVisibility)
      t0 = performance.now()
      syncPlayback()
    }
  } catch (err) {
    console.warn('[hero-field] 初始化失败', err)
  }
})

onBeforeUnmount(() => {
  disposed = true
  cancelAnimationFrame(raf)
  ro?.disconnect()
  io?.disconnect()
  st?.kill()
  document.removeEventListener('visibilitychange', onVisibility)
  root.value?.removeEventListener('pointermove', onMove)
  field?.dispose()
  renderer?.dispose()
  renderer?.domElement?.remove()
  field = camera = renderer = null
})
</script>

<style scoped>
.hero-field {
  position: absolute;
  inset: 13px 13px 46px;
  overflow: hidden;
  background: linear-gradient(180deg, #d9c39a 0%, #e8d7ae 55%, #f0e2bd 100%);
}
.hf-canvas {
  display: block;
  width: 100%;
  height: 100%;
}
</style>
