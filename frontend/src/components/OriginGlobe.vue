<template>
  <!-- 产地地表：不画整颗球，只铺从化所在的那一片曲面。
       几何仍是球面，所以往北看会轻微收进去；但没有球缘、没有大洋半球，
       视野里全是这一片地。推进到贴面时看的是从化区完整边界。 -->
  <div class="globe-wrap" :class="{ 'is-ready': ready, 'is-close': closeUp }">
    <div ref="el" class="globe-canvas"></div>

    <div v-if="!ready" class="globe-loading">
      <span class="gl-pulse" aria-hidden="true"></span>
      <span class="mono">正在铺开产地…</span>
    </div>

    <!-- 区界落款：只在推近时浮出来，跟着地表一起转 -->
    <span v-show="ready && labelOn" class="globe-pin" :style="pinStyle">
      <b class="font-callig">从化</b>
      <i aria-hidden="true"></i>
    </span>

    <div class="globe-ctrl" role="group" aria-label="地表视角控制">
      <button type="button" aria-label="拉近" @click="zoomBy(0.78)">＋</button>
      <button type="button" aria-label="退远" @click="zoomBy(1.28)">−</button>
      <button type="button" class="gc-wide" :class="{ on: closeUp }" @click="flyToConghua">放大到从化</button>
      <button type="button" class="gc-wide" @click="flyHome">复位</button>
    </div>

    <div class="globe-gauge mono" aria-hidden="true">
      <span>23°32′N / 113°35′E</span>
      <span>{{ bases.length }} SITES · 粤中</span>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as THREE from 'three'
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js'

const props = defineProps({
  bases: { type: Array, default: () => [] },
  activeKey: { type: [String, Number], default: '' }
})
const emit = defineEmits(['pick'])

const el = ref(null)
const ready = ref(false)
const closeUp = ref(false)
const labelOn = ref(false)
const pinStyle = ref({ transform: 'translate(-9999px, -9999px)' })

/* 从化在广东中北部 */
const CENTER = [113.62, 23.55]
/* 默认视角落点：比从化稍南，让从化落在画面中上部，避开右侧卡片 */
const VIEW = [112.9, 19.6]
/* 弧线只连省内几座城，视线不出这一片 */
const ROUTES = [
  { name: '广州', coord: [113.26, 23.13] },
  { name: '深圳', coord: [114.06, 22.55] },
  { name: '东莞', coord: [113.75, 23.02] },
  { name: '佛山', coord: [113.12, 23.02] },
  { name: '韶关', coord: [113.6, 24.81] },
  { name: '湛江', coord: [110.36, 21.27] },
  { name: '香港', coord: [114.17, 22.32] }
]

const R = 100
const RAD = Math.PI / 180
const D_HOME = 172
const D_CLOSE = R + 5.2

/* 铺开的范围：比视野大出一圈，滚到最远也看不到硬边 */
const REGION = { lonMin: 58, lonMax: 168, latMin: -36, latMax: 76 }

const TEX_W = 4096
const TEX_H = 2048

const projX = (lon) => ((lon + 180) / 360) * TEX_W
const projY = (lat) => ((90 - lat) / 180) * TEX_H

/* 经纬 → 球面坐标（与 SphereGeometry 的 UV 对齐：u=0 在 -180，v=0 在北极） */
const toXYZ = (lon, lat, r = R) => {
  const phi = (90 - lat) * RAD
  const theta = (lon + 180) * RAD
  return new THREE.Vector3(
    -r * Math.sin(phi) * Math.cos(theta),
    r * Math.cos(phi),
    r * Math.sin(phi) * Math.sin(theta)
  )
}

const loadJSON = async (url) => {
  const res = await fetch(url)
  if (!res.ok) throw new Error(url + ' ' + res.status)
  return res.json()
}

/* GeoJSON → 环列表 */
const ringsOf = (geo) => {
  const out = []
  for (const f of geo.features || []) {
    const g = f.geometry
    if (!g) continue
    if (g.type === 'Polygon') out.push(g.coordinates[0])
    else if (g.type === 'MultiPolygon') g.coordinates.forEach((poly) => out.push(poly[0]))
  }
  return out
}

const traceRings = (ctx, rings) => {
  ctx.beginPath()
  for (const ring of rings) {
    ring.forEach(([lon, lat], i) => {
      const x = projX(lon)
      const y = projY(lat)
      if (i === 0) ctx.moveTo(x, y)
      else ctx.lineTo(x, y)
    })
    ctx.closePath()
  }
}

/* 贴图只负责填色：海、陆地、省界、区界的面。
   贴图是 11 像素/度，推近必糊，硬边交给下面的矢量线。 */
const buildTexture = (world, china, gd, conghua) => {
  const cv = document.createElement('canvas')
  cv.width = TEX_W
  cv.height = TEX_H
  const ctx = cv.getContext('2d')

  const base = ctx.createLinearGradient(0, 0, 0, TEX_H)
  base.addColorStop(0, '#061019')
  base.addColorStop(0.5, '#08161f')
  base.addColorStop(1, '#050c13')
  ctx.fillStyle = base
  ctx.fillRect(0, 0, TEX_W, TEX_H)

  /* 经纬网：每 10° 一道，赤道与北回归线略亮 */
  for (let lon = -180; lon <= 180; lon += 10) {
    ctx.strokeStyle = lon === 0 ? 'rgba(110,180,215,.12)' : 'rgba(100,160,195,.045)'
    ctx.lineWidth = 2
    ctx.beginPath()
    ctx.moveTo(projX(lon), 0)
    ctx.lineTo(projX(lon), TEX_H)
    ctx.stroke()
  }
  for (let lat = -80; lat <= 80; lat += 10) {
    const strong = lat === 0 || lat === 23.5
    ctx.strokeStyle = strong ? 'rgba(110,180,215,.12)' : 'rgba(100,160,195,.045)'
    ctx.lineWidth = 2
    ctx.beginPath()
    ctx.moveTo(0, projY(lat))
    ctx.lineTo(TEX_W, projY(lat))
    ctx.stroke()
  }

  /* 世界陆地：只求把海陆分开，颜色压得很低 */
  traceRings(ctx, ringsOf(world))
  ctx.fillStyle = '#0d1e2a'
  ctx.fill()

  /* 中国 */
  traceRings(ctx, ringsOf(china))
  ctx.fillStyle = '#17293b'
  ctx.fill()

  /* 广东：偏青，省内那一块要认得出 */
  traceRings(ctx, ringsOf(gd))
  ctx.fillStyle = '#11322e'
  ctx.fill()

  /* 从化：一小块暖金 */
  traceRings(ctx, ringsOf(conghua))
  ctx.fillStyle = 'rgba(255, 198, 108, .42)'
  ctx.fill()

  return cv
}

const dotTexture = () => {
  const size = 128
  const cv = document.createElement('canvas')
  cv.width = cv.height = size
  const ctx = cv.getContext('2d')
  const g = ctx.createRadialGradient(size / 2, size / 2, 0, size / 2, size / 2, size / 2)
  g.addColorStop(0, 'rgba(255, 250, 235, 1)')
  g.addColorStop(0.28, 'rgba(255, 214, 150, .95)')
  g.addColorStop(0.62, 'rgba(255, 178, 96, .35)')
  g.addColorStop(1, 'rgba(255, 160, 80, 0)')
  ctx.fillStyle = g
  ctx.fillRect(0, 0, size, size)
  return new THREE.CanvasTexture(cv)
}

/* 曲面片：只取 REGION 那一段球面，UV 重算回整张世界贴图的对应位置 */
const buildCap = () => {
  const phiStart = (REGION.lonMin + 180) * RAD
  const phiLength = (REGION.lonMax - REGION.lonMin) * RAD
  const thetaStart = (90 - REGION.latMax) * RAD
  const thetaLength = (REGION.latMax - REGION.latMin) * RAD

  const geom = new THREE.SphereGeometry(R, 240, 180, phiStart, phiLength, thetaStart, thetaLength)
  const pos = geom.getAttribute('position')
  const uv = geom.getAttribute('uv')
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i)
    const y = pos.getY(i)
    const z = pos.getZ(i)
    const lat = 90 - Math.acos(Math.max(-1, Math.min(1, y / R))) / RAD
    let lon = Math.atan2(z, -x) / RAD - 180
    if (lon < -180) lon += 360
    uv.setXY(i, (lon + 180) / 360, (lat + 90) / 180)
  }
  uv.needsUpdate = true
  return geom
}

/* 区界薄片：先在经纬平面三角化，再把顶点推到球面。从化不到 1°，平面近似够用 */
const buildPatch = (rings, lift, color, opacity) => {
  const pos = []
  for (const ring of rings) {
    let pts = ring.map(([lon, lat]) => new THREE.Vector2(lon, lat))
    if (pts.length > 3) {
      const a = pts[0]
      const b = pts[pts.length - 1]
      if (Math.abs(a.x - b.x) < 1e-9 && Math.abs(a.y - b.y) < 1e-9) pts = pts.slice(0, -1)
    }
    const faces = THREE.ShapeUtils.triangulateShape(pts, [])
    for (const f of faces) {
      for (const idx of f) {
        const v = toXYZ(pts[idx].x, pts[idx].y, R * lift)
        pos.push(v.x, v.y, v.z)
      }
    }
  }
  const geom = new THREE.BufferGeometry()
  geom.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3))
  return new THREE.Mesh(geom, new THREE.MeshBasicMaterial({
    color,
    transparent: true,
    opacity,
    side: THREE.DoubleSide,
    depthWrite: false
  }))
}

/* 矢量线只要海岸和边界：南海那些小岛环、海上短划在深色海面上就是几道划痕，
   这里按「至少 12 个点、纬度不低于 17.4」滤掉（海南岛 18.1° 仍保留）。 */
const filterRings = (rings, minPts = 12, minLat = -90) => rings.filter((ring) => {
  if (ring.length < minPts) return false
  let lo = Infinity
  for (const pt of ring) if (pt[1] < lo) lo = pt[1]
  return lo >= minLat
})

/* 沿球面走的线（海岸、省界、区界） */
const buildRings = (rings, lift, color, opacity) => {
  const group = new THREE.Group()
  for (const ring of rings) {
    const pts = ring.map(([lon, lat]) => toXYZ(lon, lat, R * lift))
    const geom = new THREE.BufferGeometry().setFromPoints(pts)
    group.add(new THREE.Line(geom, new THREE.LineBasicMaterial({
      color,
      transparent: true,
      opacity,
      blending: THREE.AdditiveBlending,
      depthWrite: false
    })))
  }
  return group
}

const arcCurve = (a, b, altitude = 0.1) => {
  const va = toXYZ(a[0], a[1], R)
  const vb = toXYZ(b[0], b[1], R)
  const mid = va.clone().add(vb).normalize().multiplyScalar(R * (1 + altitude))
  return new THREE.QuadraticBezierCurve3(va, mid, vb)
}

let renderer = null
let scene = null
let camera = null
let controls = null
let ro = null
let raf = 0
let flight = null
let idleTimer = 0

let texRef = null
let dotRef = null
let markerCore = null
let markerGlow = null
let markerActive = null
let pinWorld = null
let arcsGroup = null
let conghuaLines = null

const basesClean = () => props.bases.filter(
  (b) => Number.isFinite(Number(b.longitude)) && Number.isFinite(Number(b.latitude))
)

const buildMarkers = () => {
  const src = basesClean()
  const pos = []
  for (const b of src) {
    const v = toXYZ(Number(b.longitude), Number(b.latitude), R * 1.004)
    pos.push(v.x, v.y, v.z)
  }

  const glowGeom = new THREE.BufferGeometry()
  glowGeom.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3))
  markerGlow = new THREE.Points(glowGeom, new THREE.PointsMaterial({
    size: 24,
    map: dotRef,
    transparent: true,
    opacity: 0.34,
    depthWrite: false,
    blending: THREE.AdditiveBlending,
    sizeAttenuation: false
  }))
  scene.add(markerGlow)

  const coreGeom = new THREE.BufferGeometry()
  coreGeom.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3))
  markerCore = new THREE.Points(coreGeom, new THREE.PointsMaterial({
    size: 7,
    map: dotRef,
    transparent: true,
    depthWrite: false,
    sizeAttenuation: false
  }))
  scene.add(markerCore)

  const oneGeom = new THREE.BufferGeometry()
  oneGeom.setAttribute('position', new THREE.Float32BufferAttribute([0, 0, 0], 3))
  markerActive = new THREE.Points(oneGeom, new THREE.PointsMaterial({
    size: 18,
    map: dotRef,
    transparent: true,
    opacity: 0.9,
    depthWrite: false,
    blending: THREE.AdditiveBlending,
    sizeAttenuation: false
  }))
  markerActive.visible = false
  scene.add(markerActive)
}

const applyActive = () => {
  if (!markerActive) return
  const src = basesClean()
  const idx = src.findIndex((b) => String(b.id ?? b.name) === String(props.activeKey))
  if (idx < 0) { markerActive.visible = false; return }
  const b = src[idx]
  const v = toXYZ(Number(b.longitude), Number(b.latitude), R * 1.006)
  const attr = markerActive.geometry.getAttribute('position')
  attr.setXYZ(0, v.x, v.y, v.z)
  attr.needsUpdate = true
  markerActive.visible = true
}

const distance = () => (camera ? camera.position.length() : D_HOME)

/* 相机沿球面方向飞：方向做插值，别直接穿过球心 */
const flyTo = (lon, lat, dist, ms = 1200) => {
  if (!camera) return
  const start = camera.position.clone()
  const startDir = start.clone().normalize()
  const startDist = start.length()
  const endDir = toXYZ(lon, lat, 1).normalize()
  const t0 = performance.now()

  controls.autoRotate = false
  flight = true

  const step = () => {
    const t = Math.min(1, (performance.now() - t0) / ms)
    const e = 1 - Math.pow(1 - t, 3)
    const dir = startDir.clone().lerp(endDir, e)
    if (dir.lengthSq() < 1e-6) dir.copy(endDir)
    const d = startDist * (1 - e) + dist * e
    camera.position.copy(dir.normalize().multiplyScalar(d))
    camera.lookAt(0, 0, 0)
    if (t < 1) {
      requestAnimationFrame(step)
    } else {
      flight = false
      controls.target.set(0, 0, 0)
      controls.update()
    }
  }
  requestAnimationFrame(step)
}

const syncCloseState = () => {
  closeUp.value = distance() < R * 1.5
  labelOn.value = distance() < R * 1.5
}

const zoomBy = (factor) => {
  if (!camera || flight) return
  const from = distance()
  const to = Math.max(R * 1.05, Math.min(R * 2.3, from * factor))
  const dir = camera.position.clone().normalize()
  const t0 = performance.now()
  const step = () => {
    const t = Math.min(1, (performance.now() - t0) / 420)
    const e = 1 - Math.pow(1 - t, 3)
    camera.position.copy(dir).multiplyScalar(from * (1 - e) + to * e)
    camera.lookAt(0, 0, 0)
    if (t < 1) requestAnimationFrame(step)
    else controls.update()
  }
  step()
}

/* 视线略偏东：区界就被推到画面左侧，不会钻到右侧卡片底下 */
const flyToConghua = () => flyTo(CENTER[0] + 0.34, CENTER[1], D_CLOSE, 1900)
const flyHome = () => flyTo(VIEW[0], VIEW[1], D_HOME, 1100)

/* 卡片上的「在地表上定位」 */
const onFocusEvent = (e) => {
  const [lon, lat] = e.detail || []
  if (!Number.isFinite(lon) || !Number.isFinite(lat) || !camera) return
  flyTo(lon, lat, R * 1.12, 1100)
}

const onClick = (event) => {
  if (!renderer || !markerCore) return
  const rect = renderer.domElement.getBoundingClientRect()
  const p = new THREE.Vector2(
    ((event.clientX - rect.left) / rect.width) * 2 - 1,
    -((event.clientY - rect.top) / rect.height) * 2 + 1
  )
  const ray = new THREE.Raycaster()
  ray.params.Points.threshold = 0.8
  ray.setFromCamera(p, camera)
  const hits = ray.intersectObject(markerCore, false)
  if (!hits.length) return
  const b = basesClean()[hits[0].index]
  if (b) emit('pick', b)
}

const updatePin = () => {
  if (!pinWorld || !renderer) return
  const w = renderer.domElement.clientWidth
  const h = renderer.domElement.clientHeight
  const v = pinWorld.clone().project(camera)
  if (v.z > 1 || Math.abs(v.x) > 1.1 || Math.abs(v.y) > 1.1) {
    pinStyle.value = { transform: 'translate(-9999px, -9999px)' }
    return
  }
  const x = (v.x * 0.5 + 0.5) * w
  const y = (-v.y * 0.5 + 0.5) * h
  pinStyle.value = { transform: `translate3d(${x.toFixed(1)}px, ${y.toFixed(1)}px, 0)` }
}

const animate = () => {
  raf = requestAnimationFrame(animate)
  if (arcsGroup) arcsGroup.visible = distance() > R * 1.6
  if (conghuaLines) {
    const near = 1 - Math.min(1, Math.max(0, (distance() - R * 1.12) / (R * 1.3)))
    conghuaLines.children.forEach((line) => {
      line.material.opacity = 0.4 + near * 0.6
    })
  }
  if (!flight) controls.update()
  updatePin()
  syncCloseState()
  renderer.render(scene, camera)
}

onMounted(async () => {
  try {
    const [world, china, gd, conghua] = await Promise.all([
      loadJSON('/geo/world-land.json'),
      loadJSON('/geo/china.json'),
      loadJSON('/geo/guangdong.json'),
      loadJSON('/geo/conghua.json')
    ])
    const conghuaRings = ringsOf(conghua)

    scene = new THREE.Scene()

    texRef = new THREE.CanvasTexture(buildTexture(world, china, gd, conghua))
    texRef.colorSpace = THREE.SRGBColorSpace
    texRef.anisotropy = 8

    const surface = new THREE.Mesh(buildCap(), new THREE.MeshBasicMaterial({ map: texRef }))
    scene.add(surface)

    /* 海岸线：贴图放大会糊，硬边交给这条矢量线 */
    scene.add(buildRings(filterRings(ringsOf(china), 12, 17.4), 1.0012, 0x5f9cbc, 0.32))
    /* 省界 */
    scene.add(buildRings(filterRings(ringsOf(gd), 12), 1.0022, 0x7ee8c4, 0.55))
    /* 从化：薄片 + 亮线 */
    const patchMesh = buildPatch(conghuaRings, 1.0048, 0xffc873, 0.44)
    patchMesh.renderOrder = 2
    scene.add(patchMesh)
    conghuaLines = buildRings(conghuaRings, 1.0075, 0xffd79a, 0.95)
    conghuaLines.children.forEach((l) => { l.renderOrder = 3 })
    scene.add(conghuaLines)

    pinWorld = toXYZ(CENTER[0], CENTER[1], R * 1.012)

    dotRef = dotTexture()
    buildMarkers()

    /* 弧线：从化 → 省内几座城，越远越淡 */
    arcsGroup = new THREE.Group()
    for (const r of ROUTES) {
      const curve = arcCurve(CENTER, r.coord, 0.06)
      const pts = curve.getPoints(80)
      const colors = []
      const c1 = new THREE.Color(0xffc07a)
      const c2 = new THREE.Color(0x8a6a45)
      pts.forEach((_, i) => {
        const c = c1.clone().lerp(c2, i / (pts.length - 1))
        colors.push(c.r, c.g, c.b)
      })
      const geom = new THREE.BufferGeometry().setFromPoints(pts)
      geom.setAttribute('color', new THREE.Float32BufferAttribute(colors, 3))
      arcsGroup.add(new THREE.Line(geom, new THREE.LineBasicMaterial({
        vertexColors: true,
        transparent: true,
        opacity: 0.82,
        blending: THREE.AdditiveBlending,
        depthWrite: false
      })))
      const ev = toXYZ(r.coord[0], r.coord[1], R * 1.006)
      const end = new THREE.BufferGeometry()
      end.setAttribute('position', new THREE.Float32BufferAttribute([ev.x, ev.y, ev.z], 3))
      arcsGroup.add(new THREE.Points(end, new THREE.PointsMaterial({
        size: 10,
        map: dotRef,
        transparent: true,
        opacity: 0.55,
        depthWrite: false,
        blending: THREE.AdditiveBlending,
        sizeAttenuation: false
      })))
    }
    scene.add(arcsGroup)

    camera = new THREE.PerspectiveCamera(30, 1, 0.4, 4000)
    camera.position.copy(toXYZ(VIEW[0], VIEW[1], 1).normalize().multiplyScalar(D_HOME))
    camera.lookAt(0, 0, 0)

    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true, logarithmicDepthBuffer: true })
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
    renderer.setClearColor(0x000000, 0)
    el.value.appendChild(renderer.domElement)

    controls = new OrbitControls(camera, renderer.domElement)
    controls.enablePan = false
    controls.enableDamping = true
    controls.dampingFactor = 0.075
    controls.rotateSpeed = 0.5
    controls.zoomSpeed = 0.9
    controls.minDistance = R * 1.05
    controls.maxDistance = R * 2.3
    controls.minPolarAngle = 0.35
    controls.maxPolarAngle = Math.PI - 0.35
    controls.autoRotateSpeed = 0.22
    const noMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    controls.autoRotate = !noMotion

    const wake = () => {
      window.clearTimeout(idleTimer)
      idleTimer = window.setTimeout(() => {
        if (!noMotion && distance() > R * 1.5) controls.autoRotate = true
      }, 9000)
    }
    controls.addEventListener('start', () => {
      controls.autoRotate = false
      window.clearTimeout(idleTimer)
    })
    controls.addEventListener('end', wake)

    renderer.domElement.addEventListener('click', onClick)
    window.addEventListener('globe-focus', onFocusEvent)

    const resize = () => {
      const w = el.value.clientWidth || 1
      const h = el.value.clientHeight || 1
      camera.aspect = w / h
      camera.updateProjectionMatrix()
      renderer.setSize(w, h, false)
    }
    resize()
    ro = new ResizeObserver(resize)
    ro.observe(el.value)

    animate()
    applyActive()
    syncCloseState()
    window.setTimeout(() => { ready.value = true }, 240)
  } catch (e) {
    // eslint-disable-next-line no-console -- 初始化失败要留痕，但不该让页面空白
    console.warn('[surface] 初始化失败', e)
    ready.value = true
  }
})

watch(() => props.activeKey, applyActive)
watch(() => props.bases.length, () => {
  if (!scene) return
  for (const p of [markerGlow, markerCore, markerActive]) {
    if (!p) continue
    scene.remove(p)
    p.geometry.dispose()
    p.material.dispose()
  }
  buildMarkers()
  applyActive()
})

onBeforeUnmount(() => {
  window.removeEventListener('globe-focus', onFocusEvent)
  window.clearTimeout(idleTimer)
  cancelAnimationFrame(raf)
  ro?.disconnect()
  if (renderer) {
    renderer.domElement.removeEventListener('click', onClick)
    renderer.dispose()
    renderer.domElement.remove()
  }
  texRef?.dispose()
  dotRef?.dispose()
  controls?.dispose()
  scene = null
  camera = null
  renderer = null
})
</script>

<style scoped>
.globe-wrap {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 380px;
  opacity: 0;
  transition: opacity .9s var(--ease-out);
  cursor: grab;
}
.globe-wrap.is-ready { opacity: 1; }
.globe-wrap:active { cursor: grabbing; }
.globe-canvas { position: absolute; inset: 0; }
.globe-canvas :deep(canvas) { display: block; width: 100% !important; height: 100% !important; outline: none; }

/* 暗角：四周压下去，视线自然落在中间那一片地 */
.globe-wrap::after {
  content: ""; position: absolute; inset: 0; z-index: 2;
  pointer-events: none;
  background:
    radial-gradient(120% 88% at 48% 46%, rgba(3, 6, 10, 0) 42%, rgba(3, 6, 10, .55) 82%, rgba(3, 6, 10, .8) 100%);
}

.globe-loading {
  position: absolute; inset: 0;
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 14px;
  color: rgba(190, 220, 238, .5);
  font-size: 10px; letter-spacing: .2em;
}
.gl-pulse {
  width: 46px; height: 46px; border-radius: 50%;
  border: 1px solid rgba(255, 196, 120, .55);
  animation: gl-pulse 1.6s ease-out infinite;
}
@keyframes gl-pulse {
  0% { transform: scale(.5); opacity: .9; }
  100% { transform: scale(1.6); opacity: 0; }
}

.globe-pin {
  position: absolute; left: 0; top: 0;
  display: flex; flex-direction: column; align-items: center;
  pointer-events: none;
  will-change: transform;
}
.globe-pin b {
  transform: translate(-50%, -140%);
  padding: 2px 9px;
  border: 1px solid rgba(255, 214, 152, .5);
  border-radius: 2px;
  background: rgba(8, 16, 24, .74);
  color: #ffeccd;
  font-family: "STKaiti", "KaiTi", "Kaiti SC", serif;
  font-size: 13px; font-weight: 400; letter-spacing: .18em;
  white-space: nowrap;
}
.globe-pin i {
  position: absolute; left: 0; top: 0;
  width: 1px; height: 22px;
  transform: translate(-50%, -18px);
  background: linear-gradient(180deg, rgba(255, 214, 152, .7), transparent);
}

.globe-ctrl {
  position: absolute; left: 8px; bottom: 30px;
  z-index: 3;
  display: flex; flex-direction: column; gap: 6px;
}
.globe-ctrl button {
  min-width: 34px; height: 30px;
  padding: 0 9px;
  border: 1px solid rgba(130, 190, 220, .26);
  border-radius: 2px;
  background: rgba(9, 18, 26, .66);
  color: rgba(214, 232, 242, .82);
  font-family: var(--mono); font-size: 12px; line-height: 1;
  cursor: pointer;
  backdrop-filter: blur(4px);
  transition: border-color var(--dur-fast), color var(--dur-fast), background var(--dur-fast);
}
.globe-ctrl button:hover {
  border-color: rgba(255, 206, 140, .6);
  color: #ffeccd;
  background: rgba(20, 34, 44, .8);
}
.globe-ctrl .gc-wide { font-family: var(--serif); font-size: 11px; letter-spacing: .08em; }
.globe-ctrl .gc-wide.on {
  border-color: rgba(255, 206, 140, .7);
  color: #ffe7c4;
  background: rgba(255, 186, 96, .16);
}

.globe-gauge {
  position: absolute; right: 12px; bottom: 6px;
  display: flex; gap: 14px;
  color: rgba(160, 200, 225, .32);
  font-size: 9px; letter-spacing: .14em;
  pointer-events: none;
}
.globe-gauge span:first-child { display: none; }

@media (max-width: 980px) {
  .globe-wrap { min-height: 340px; }
  .globe-ctrl { bottom: 12px; flex-direction: row; flex-wrap: wrap; left: 4px; }
  .globe-ctrl .gc-wide { height: 28px; }
  .globe-gauge { display: none; }
}
</style>
