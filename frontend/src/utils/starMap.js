/**
 * 知识星图 · 3D 渲染器（Three.js + Bloom 辉光）
 *
 * 用法：
 *   const star = createStarMap(el, { nodes, links, masteryMap, onNavigate, onSelect })
 *   star.resize() / star.resetView() / star.dispose()
 *
 * 设计：做减法。没有轨道环、刻度、装饰道具——只有星本身。
 *   中心「从化香米」金星，五个分类星环绕，文章星簇拥在所属分类周围，
 *   知识点星散布内层；星轨极淡，悬停时才点亮。辉光让星子真正发光，
 *   雾效拉开前后层次，整图缓缓自转。
 */
import * as THREE from 'three'
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js'
import { CSS2DRenderer, CSS2DObject } from 'three/examples/jsm/renderers/CSS2DRenderer.js'
import { EffectComposer } from 'three/examples/jsm/postprocessing/EffectComposer.js'
import { RenderPass } from 'three/examples/jsm/postprocessing/RenderPass.js'
import { UnrealBloomPass } from 'three/examples/jsm/postprocessing/UnrealBloomPass.js'
import { OutputPass } from 'three/examples/jsm/postprocessing/OutputPass.js'

/* 低饱和宝石色，与墨田长卷同源：稻金 / 稻青 / 朱砂 / 黛青 / 赭石 */
const C = {
  root: '#dda94f',
  cats: ['#8fb573', '#d9a94f', '#d9704f', '#7d9db0', '#b8a86a'],
  tag: '#b3a888',
  tagMastered: '#eec25e',
  tagWeak: '#e05a3a',
  tagMid: '#d07a4e',
  art: '#a8bfc9'
}

const reducedMotion = () =>
  window.matchMedia('(prefers-reduced-motion: reduce)').matches

/* 确定性伪随机：同一节点每次布局一致 */
function seeded(str) {
  let h = 2166136261
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i)
    h = Math.imul(h, 16777619)
  }
  return () => {
    h = Math.imul(h ^ (h >>> 15), 2246822519)
    h ^= h >>> 13
    return ((h >>> 0) % 10000) / 10000
  }
}

function glowTexture() {
  const c = document.createElement('canvas')
  c.width = c.height = 128
  const g = c.getContext('2d')
  const grad = g.createRadialGradient(64, 64, 0, 64, 64, 64)
  grad.addColorStop(0, 'rgba(255,255,255,1)')
  grad.addColorStop(0.22, 'rgba(255,255,255,.45)')
  grad.addColorStop(0.55, 'rgba(255,255,255,.1)')
  grad.addColorStop(1, 'rgba(255,255,255,0)')
  g.fillStyle = grad
  g.fillRect(0, 0, 128, 128)
  const t = new THREE.CanvasTexture(c)
  t.colorSpace = THREE.SRGBColorSpace
  return t
}

function nodeColor(nd, masteryMap, catIndex) {
  if (nd.category === 0) return C.root
  if (nd.category === 1) return C.cats[catIndex % C.cats.length]
  if (nd.category === 2) {
    const m = masteryMap?.[nd.tag]
    if (m === undefined) return C.tag
    if (m >= 80) return C.tagMastered
    if (m < 60) return C.tagWeak
    return C.tagMid
  }
  return C.art
}

/**
 * 星簇布局：分类星环绕中心（半径/高度各异，不排完美圆），
 * 文章星簇拥在所属分类周围，知识点星散布内层。
 * 返回每节点的基准坐标，渲染时整体绕 Y 轴缓转。
 */
function clusterLayout(nodes, links) {
  const parent = new Map()
  for (const l of links) if (!parent.has(l.target)) parent.set(l.target, l.source)
  const cats = nodes.filter(n => n.category === 1)
  const tags = nodes.filter(n => n.category === 2)
  const pos = new Map()

  cats.forEach((nd, i) => {
    const rnd = seeded(nd.id)
    const a = (i / Math.max(cats.length, 1)) * Math.PI * 2 - Math.PI / 2 + (rnd() - 0.5) * 0.35
    const r = 13.5 + rnd() * 3.2
    pos.set(nd.id, new THREE.Vector3(
      Math.cos(a) * r,
      (rnd() - 0.5) * 7,
      Math.sin(a) * r
    ))
  })
  tags.forEach((nd, i) => {
    const rnd = seeded(nd.id)
    const a = (i / Math.max(tags.length, 1)) * Math.PI * 2 + 0.4 + (rnd() - 0.5) * 0.5
    const r = 6.8 + rnd() * 2.6
    pos.set(nd.id, new THREE.Vector3(
      Math.cos(a) * r,
      (rnd() - 0.5) * 6.5,
      Math.sin(a) * r
    ))
  })
  nodes.filter(n => n.category === 3).forEach(nd => {
    const rnd = seeded(nd.id)
    const base = pos.get(parent.get(nd.id)) || new THREE.Vector3()
    const dir = new THREE.Vector3(rnd() - 0.5, (rnd() - 0.5) * 0.85, rnd() - 0.5)
      .normalize()
      .multiplyScalar(4.6 + rnd() * 2.6)
    const p = base.clone().add(dir)
    // 别飘太远，也别钻进中心
    if (p.length() > 24) p.setLength(24)
    if (p.length() < 9) p.setLength(9)
    pos.set(nd.id, p)
  })
  nodes.filter(n => n.category === 0).forEach(nd => {
    pos.set(nd.id, new THREE.Vector3(0, 0, 0))
  })
  return pos
}

export function createStarMap(container, { nodes, links, masteryMap = null, onNavigate, onSelect }) {
  const W = () => container.clientWidth
  const H = () => container.clientHeight
  const reduced = reducedMotion()

  let renderer, labelRenderer, composer, scene, camera, controls, raf = 0
  const disposables = []
  const nodeObjs = []
  const linkLines = []
  const tooltip = document.createElement('div')
  tooltip.className = 'star3d-tip'
  container.appendChild(tooltip)
  let hovered = null
  let selected = null

  try {
    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
  } catch {
    throw new Error('WebGL 不可用')
  }
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  renderer.setSize(W(), H())
  renderer.toneMapping = THREE.ACESFilmicToneMapping
  renderer.toneMappingExposure = 1.05
  renderer.domElement.className = 'star3d-canvas'
  Object.assign(renderer.domElement.style, {
    position: 'absolute', inset: '0', display: 'block',
    width: '100%', height: '100%', cursor: 'grab'
  })
  container.appendChild(renderer.domElement)

  labelRenderer = new CSS2DRenderer()
  labelRenderer.setSize(W(), H())
  labelRenderer.domElement.className = 'star3d-labels'
  Object.assign(labelRenderer.domElement.style, {
    position: 'absolute', inset: '0', overflow: 'hidden',
    width: '100%', height: '100%', pointerEvents: 'none'
  })
  container.appendChild(labelRenderer.domElement)

  scene = new THREE.Scene()
  scene.fog = new THREE.FogExp2(0x14110c, 0.0038)
  camera = new THREE.PerspectiveCamera(46, W() / H(), 0.1, 500)
  const HOME_POS = new THREE.Vector3(0, 9.5, 44)
  camera.position.copy(reduced ? HOME_POS : new THREE.Vector3(-10, 22, 72))

  controls = new OrbitControls(camera, renderer.domElement)
  controls.enableDamping = true
  controls.dampingFactor = 0.06
  controls.autoRotate = !reduced
  controls.autoRotateSpeed = 0.32
  controls.minDistance = 9
  controls.maxDistance = 100
  controls.maxPolarAngle = Math.PI * 0.8

  /* 辉光：星子真正发光的关键，克制强度不糊 */
  composer = new EffectComposer(renderer)
  composer.addPass(new RenderPass(scene, camera))
  const bloom = new UnrealBloomPass(new THREE.Vector2(W(), H()), 0.72, 0.85, 0.58)
  composer.addPass(bloom)
  composer.addPass(new OutputPass())

  /* ---------- 灯光 ---------- */
  scene.add(new THREE.AmbientLight(0xffe9c4, 0.42))
  const key = new THREE.DirectionalLight(0xffd9a0, 1.7)
  key.position.set(26, 34, 20)
  scene.add(key)
  const fill = new THREE.DirectionalLight(0x7d9db0, 0.45)
  fill.position.set(-30, -10, -22)
  scene.add(fill)
  const core = new THREE.PointLight(0xf0c66a, 300, 85, 1.9)
  scene.add(core)

  const gTex = glowTexture()
  disposables.push(gTex)

  /* ---------- 远星野 + 极淡星云 ---------- */
  const starLayers = []
  for (const layer of [{ count: 1100, rMin: 85, rMax: 210, size: 1.15, opacity: 0.55 },
                       { count: 260, rMin: 65, rMax: 170, size: 1.9, opacity: 0.8 },
                       { count: 54, rMin: 55, rMax: 140, size: 3, opacity: 0.95 }]) {
    const posArr = new Float32Array(layer.count * 3)
    const colArr = new Float32Array(layer.count * 3)
    const palette = [new THREE.Color('#fff6e0'), new THREE.Color('#ffd98a'), new THREE.Color('#d7e4e6')]
    for (let i = 0; i < layer.count; i++) {
      const v = new THREE.Vector3().randomDirection()
        .multiplyScalar(layer.rMin + Math.random() * (layer.rMax - layer.rMin))
      posArr.set([v.x, v.y, v.z], i * 3)
      const c = palette[Math.random() < 0.7 ? 0 : (Math.random() < 0.65 ? 1 : 2)]
      colArr.set([c.r, c.g, c.b], i * 3)
    }
    const geo = new THREE.BufferGeometry()
    geo.setAttribute('position', new THREE.BufferAttribute(posArr, 3))
    geo.setAttribute('color', new THREE.BufferAttribute(colArr, 3))
    const mat = new THREE.PointsMaterial({
      size: layer.size, vertexColors: true, transparent: true,
      opacity: layer.opacity, map: gTex, depthWrite: false,
      blending: THREE.AdditiveBlending, sizeAttenuation: false, fog: false
    })
    const pts = new THREE.Points(geo, mat)
    scene.add(pts)
    starLayers.push(pts)
    disposables.push(geo, mat)
  }
  for (const neb of [
    { color: 0xd9a94f, pos: [-38, 14, -70], scale: 105, opacity: 0.11 },
    { color: 0x5b7353, pos: [44, -18, -76], scale: 120, opacity: 0.1 },
    { color: 0x7d9db0, pos: [8, 30, -88], scale: 95, opacity: 0.075 },
    { color: 0xd9704f, pos: [-52, -26, -82], scale: 80, opacity: 0.06 }
  ]) {
    const mat = new THREE.SpriteMaterial({
      map: gTex, color: neb.color, transparent: true, opacity: neb.opacity,
      blending: THREE.AdditiveBlending, depthWrite: false, fog: false
    })
    const sprite = new THREE.Sprite(mat)
    sprite.position.set(...neb.pos)
    sprite.scale.setScalar(neb.scale)
    scene.add(sprite)
    disposables.push(mat)
  }

  /* ---------- 星尘漩涡：整图坐落在一片缓转的金色尘盘里 ---------- */
  const dustGroup = new THREE.Group()
  scene.add(dustGroup)
  {
    const COUNT = 3200
    const posArr = new Float32Array(COUNT * 3)
    const colArr = new Float32Array(COUNT * 3)
    const palette = [new THREE.Color('#e8c476'), new THREE.Color('#fff3d6'),
                     new THREE.Color('#b8c9a8'), new THREE.Color('#9db8c4')]
    for (let i = 0; i < COUNT; i++) {
      const arm = i % 3
      const r = 3.5 + Math.pow(Math.random(), 0.72) * 27
      const a = arm * (Math.PI * 2 / 3) + r * 0.16 + (Math.random() - 0.5) * (1.6 - r * 0.03)
      const y = (Math.random() - 0.5) * (2.6 - r * 0.055) - 1.2
      posArr.set([Math.cos(a) * r, y, Math.sin(a) * r], i * 3)
      const c = palette[Math.random() < 0.52 ? 0 : Math.random() < 0.55 ? 1 : Math.random() < 0.5 ? 2 : 3]
      colArr.set([c.r, c.g, c.b], i * 3)
    }
    const geo = new THREE.BufferGeometry()
    geo.setAttribute('position', new THREE.BufferAttribute(posArr, 3))
    geo.setAttribute('color', new THREE.BufferAttribute(colArr, 3))
    const mat = new THREE.PointsMaterial({
      size: 0.16, vertexColors: true, transparent: true, opacity: 0.75,
      map: gTex, depthWrite: false, blending: THREE.AdditiveBlending, fog: false
    })
    dustGroup.add(new THREE.Points(geo, mat))
    disposables.push(geo, mat)
  }
  /* 悬浮微尘：镜头近处的漂移颗粒，拉开纵深 */
  {
    const COUNT = 420
    const posArr = new Float32Array(COUNT * 3)
    for (let i = 0; i < COUNT; i++) {
      const v = new THREE.Vector3().randomDirection().multiplyScalar(12 + Math.random() * 34)
      posArr.set([v.x, v.y * 0.62, v.z], i * 3)
    }
    const geo = new THREE.BufferGeometry()
    geo.setAttribute('position', new THREE.BufferAttribute(posArr, 3))
    const mat = new THREE.PointsMaterial({
      size: 0.13, color: 0xffe9c4, transparent: true, opacity: 0.5,
      map: gTex, depthWrite: false, blending: THREE.AdditiveBlending, fog: false
    })
    const motes = new THREE.Points(geo, mat)
    motes.name = 'motes'
    scene.add(motes)
    disposables.push(geo, mat)
  }

  /* ---------- 节点 ---------- */
  const layout = clusterLayout(nodes, links)
  const idx = new Map(nodes.map((nd, i) => [nd.id, i]))
  const catOrder = new Map(nodes.filter(n => n.category === 1).map((n, i) => [n.id, i]))
  const sphereGeo = new THREE.SphereGeometry(1, 40, 28)
  disposables.push(sphereGeo)

  nodes.forEach((nd) => {
    const color = new THREE.Color(nodeColor(nd, masteryMap, catOrder.get(nd.id) || 0))
    const rnd = seeded(nd.id + ':size')
    const r = nd.category === 0 ? 2.3
      : nd.category === 1 ? 1.28 + rnd() * 0.18
      : nd.category === 2 ? 0.62 + rnd() * 0.16
      : 0.52 + rnd() * 0.15

    const mat = new THREE.MeshStandardMaterial({
      color: color.clone().multiplyScalar(0.82),
      roughness: 0.32, metalness: 0.08,
      emissive: color,
      emissiveIntensity: nd.category === 0 ? 0.4 : nd.category === 1 ? 0.62 : 0.5,
      transparent: true
    })
    const mesh = new THREE.Mesh(sphereGeo, mat)
    mesh.scale.setScalar(r)

    const haloMat = new THREE.SpriteMaterial({
      map: gTex, color, transparent: true,
      opacity: nd.category === 0 ? 0.2 : nd.category === 1 ? 0.26 : 0.17,
      blending: THREE.AdditiveBlending, depthWrite: false, fog: false
    })
    const halo = new THREE.Sprite(haloMat)
    halo.scale.setScalar((nd.category === 0 ? 13 : nd.category === 1 ? 5.6 : 3) / r)
    mesh.add(halo)

    /* 主题星：双层倾斜光环 + 环上星尘；分类星：行星环 + 环绕小卫星 */
    let decor = null
    if (nd.category === 0) {
      decor = new THREE.Group()
      for (const [radius, tube, opacity, tilt] of [[3.4, 0.035, 0.85, 1.22], [4.05, 0.02, 0.5, 1.05]]) {
        const geo = new THREE.TorusGeometry(radius, tube, 10, 140)
        const mat = new THREE.MeshStandardMaterial({
          color: 0xe8c476, roughness: 0.25, metalness: 0.8,
          emissive: 0xa97a24, emissiveIntensity: 0.4, transparent: true, opacity
        })
        const ring = new THREE.Mesh(geo, mat)
        ring.rotation.set(tilt, 0, 0.34)
        decor.add(ring)
        disposables.push(geo, mat)
      }
      const COUNT = 260
      const posArr = new Float32Array(COUNT * 3)
      for (let i = 0; i < COUNT; i++) {
        const a = Math.random() * Math.PI * 2
        const r = 3.15 + Math.random() * 1.15
        posArr.set([Math.cos(a) * r, (Math.random() - 0.5) * 0.16, Math.sin(a) * r], i * 3)
      }
      const geo = new THREE.BufferGeometry()
      geo.setAttribute('position', new THREE.BufferAttribute(posArr, 3))
      const mat = new THREE.PointsMaterial({
        size: 0.09, color: 0xf4d06f, transparent: true, opacity: 0.45,
        map: gTex, depthWrite: false, blending: THREE.AdditiveBlending, fog: false
      })
      const ringDust = new THREE.Points(geo, mat)
      ringDust.rotation.set(1.14, 0, 0.34)
      decor.add(ringDust)
      disposables.push(geo, mat)
      decor.scale.setScalar(1 / r)
      mesh.add(decor)
    } else if (nd.category === 1) {
      decor = new THREE.Group()
      const geo = new THREE.TorusGeometry(1.85, 0.028, 8, 90)
      const mat = new THREE.MeshStandardMaterial({
        color, roughness: 0.3, metalness: 0.65,
        emissive: color, emissiveIntensity: 0.55, transparent: true, opacity: 0.75
      })
      const ring = new THREE.Mesh(geo, mat)
      ring.rotation.set(1.28, 0, 0.3 + rnd() * 0.5)
      decor.add(ring)
      disposables.push(geo, mat)
      const moonMat = new THREE.MeshStandardMaterial({
        color: 0xf2eee2, roughness: 0.4,
        emissive: color, emissiveIntensity: 0.7, transparent: true
      })
      const moon = new THREE.Mesh(sphereGeo, moonMat)
      moon.scale.setScalar(0.16)
      moon.name = 'moon'
      decor.add(moon)
      disposables.push(moonMat)
      decor.scale.setScalar(1 / r)
      mesh.add(decor)
    }

    const labelDiv = document.createElement('div')
    labelDiv.className = 'star3d-label'
      + (nd.category === 0 ? ' root major' : nd.category === 1 ? ' major' : ' minor')
    labelDiv.textContent = nd.name
    const label = new CSS2DObject(labelDiv)
    label.position.set(0, 1 + (nd.category <= 1 ? 0.55 : 1.1), 0)
    mesh.add(label)

    mesh.userData = { node: nd, baseR: r }
    scene.add(mesh)
    nodeObjs.push({
      mesh, mat, haloMat, label: labelDiv, node: nd, color, decor,
      base: layout.get(nd.id) || new THREE.Vector3(),
      offset: new THREE.Vector3(),
      phase: rnd() * Math.PI * 2,
      pos: new THREE.Vector3()
    })
    disposables.push(mat, haloMat)
  })

  const neighbors = new Map(nodes.map(n => [n.id, new Set()]))
  for (const l of links) {
    neighbors.get(l.source)?.add(l.target)
    neighbors.get(l.target)?.add(l.source)
  }

  /* ---------- 星轨：极淡弧线，悬停才点亮 ---------- */
  const SEG = 24
  for (const l of links) {
    const a = nodeObjs[idx.get(l.source)]
    const b = nodeObjs[idx.get(l.target)]
    if (!a || !b) continue
    const geo = new THREE.BufferGeometry()
    geo.setAttribute('position', new THREE.BufferAttribute(new Float32Array((SEG + 1) * 3), 3))
    const cols = new Float32Array((SEG + 1) * 3)
    const ca = a.color, cb = b.color
    for (let i = 0; i <= SEG; i++) {
      const t = i / SEG
      cols.set([ca.r + (cb.r - ca.r) * t, ca.g + (cb.g - ca.g) * t, ca.b + (cb.b - ca.b) * t], i * 3)
    }
    geo.setAttribute('color', new THREE.BufferAttribute(cols, 3))
    // 知识点直连中心的线最淡，避免蛛网感
    const faint = a.node.category === 2 || b.node.category === 2
    const mat = new THREE.LineBasicMaterial({
      vertexColors: true, transparent: true,
      opacity: faint ? 0.07 : 0.17,
      depthWrite: false, blending: THREE.AdditiveBlending, fog: false
    })
    const line = new THREE.Line(geo, mat)
    line.userData = {
      source: idx.get(l.source), target: idx.get(l.target),
      baseOpacity: mat.opacity
    }
    scene.add(line)
    linkLines.push(line)
    disposables.push(geo, mat)
  }

  /* 星轨流光：光点沿弧线流动，知识在星之间传递 */
  const FLOW_PER_LINK = 3
  const flowGeo = new THREE.BufferGeometry()
  const flowPos = new Float32Array(linkLines.length * FLOW_PER_LINK * 3)
  const flowCol = new Float32Array(linkLines.length * FLOW_PER_LINK * 3)
  linkLines.forEach((l, li) => {
    const c = nodeObjs[l.userData.target].color
    for (let k = 0; k < FLOW_PER_LINK; k++) {
      flowCol.set([c.r, c.g, c.b], (li * FLOW_PER_LINK + k) * 3)
    }
  })
  flowGeo.setAttribute('position', new THREE.BufferAttribute(flowPos, 3))
  flowGeo.setAttribute('color', new THREE.BufferAttribute(flowCol, 3))
  const flowMat = new THREE.PointsMaterial({
    size: 0.34, vertexColors: true, transparent: true, opacity: 0.95,
    map: gTex, depthWrite: false, blending: THREE.AdditiveBlending, fog: false
  })
  const flowPts = new THREE.Points(flowGeo, flowMat)
  flowPts.frustumCulled = false
  scene.add(flowPts)
  disposables.push(flowGeo, flowMat)

  /* 流星：偶尔划过夜空 */
  const meteors = []
  for (let i = 0; i < 3; i++) {
    const geo = new THREE.BufferGeometry()
    geo.setAttribute('position', new THREE.BufferAttribute(new Float32Array(6), 3))
    const mat = new THREE.LineBasicMaterial({
      color: 0xfff3d6, transparent: true, opacity: 0,
      blending: THREE.AdditiveBlending, depthWrite: false, fog: false
    })
    const line = new THREE.Line(geo, mat)
    line.frustumCulled = false
    scene.add(line)
    meteors.push({ line, mat, t: -Math.random() * 9 - 2, from: new THREE.Vector3(), vel: new THREE.Vector3() })
    disposables.push(geo, mat)
  }

  /* ---------- 相机飞行 ---------- */
  let fly = null
  const flyTo = (targetPos, camPos, dur = 1100) => {
    if (reduced) {
      controls.target.copy(targetPos)
      camera.position.copy(camPos)
      return
    }
    fly = {
      t0: performance.now(), dur,
      fromT: controls.target.clone(), toT: targetPos.clone(),
      fromC: camera.position.clone(), toC: camPos.clone()
    }
  }
  if (!reduced) flyTo(new THREE.Vector3(0, 0, 0), HOME_POS, 1800)

  /* ---------- 悬停聚焦 ---------- */
  const applyFocus = () => {
    const focus = hovered || selected
    const near = focus ? neighbors.get(focus.node.id) : null
    for (const o of nodeObjs) {
      const lit = !focus || o === focus || near.has(o.node.id)
      o.mat.opacity = lit ? 1 : 0.16
      o.haloMat.opacity = lit
        ? (o.node.category === 0 ? 0.2 : o.node.category === 1 ? 0.26 : 0.17)
        : 0.03
      // 小标签平时隐藏，聚焦时只亮相关星
      if (o.node.category >= 2) o.label.style.opacity = lit && focus ? '1' : '0'
      else o.label.style.opacity = lit ? '' : '0.15'
    }
    for (const l of linkLines) {
      const a = nodeObjs[l.userData.source]?.node
      const b = nodeObjs[l.userData.target]?.node
      const hot = focus && (a === focus.node || b === focus.node)
      l.material.opacity = !focus ? l.userData.baseOpacity : hot ? 0.85 : 0.03
    }
  }
  applyFocus()

  /* ---------- 交互 ---------- */
  const raycaster = new THREE.Raycaster()
  const pointer = new THREE.Vector2()
  let dragNode = null
  let downAt = null
  let moved = false
  let autoResumeTimer = null
  const dragPlane = new THREE.Plane()
  const dragPoint = new THREE.Vector3()
  const dragOffset = new THREE.Vector3()
  const dragNormal = new THREE.Vector3()
  const _v = new THREE.Vector3()
  const _d = new THREE.Vector3()

  const setPointer = (e) => {
    const rect = renderer.domElement.getBoundingClientRect()
    pointer.x = ((e.clientX - rect.left) / rect.width) * 2 - 1
    pointer.y = -((e.clientY - rect.top) / rect.height) * 2 + 1
  }
  const pick = () => {
    raycaster.setFromCamera(pointer, camera)
    const hit = raycaster.intersectObjects(nodeObjs.map(o => o.mesh), false)[0]
    return hit ? nodeObjs.find(o => o.mesh === hit.object) : null
  }
  const pauseAutoRotate = () => {
    controls.autoRotate = false
    clearTimeout(autoResumeTimer)
  }
  const scheduleAutoRotate = () => {
    if (reduced) return
    clearTimeout(autoResumeTimer)
    autoResumeTimer = setTimeout(() => { controls.autoRotate = true }, 4200)
  }

  const onMove = (e) => {
    setPointer(e)
    if (downAt && Math.hypot(e.clientX - downAt.x, e.clientY - downAt.y) > 5) moved = true
    if (dragNode) {
      raycaster.setFromCamera(pointer, camera)
      if (raycaster.ray.intersectPlane(dragPlane, dragPoint)) {
        _d.copy(dragPoint).add(dragOffset)
        if (_d.length() > 30) _d.setLength(30)
        dragNode.offset.copy(_d).sub(dragNode.pos)
      }
      return
    }
    const obj = pick()
    if (obj !== hovered) {
      if (hovered) {
        hovered.mesh.scale.setScalar(hovered.mesh.userData.baseR)
        hovered.label.classList.remove('hot')
      }
      hovered = obj
      if (hovered) {
        hovered.mesh.scale.setScalar(hovered.mesh.userData.baseR * 1.3)
        hovered.label.classList.add('hot')
        pauseAutoRotate()
      } else {
        scheduleAutoRotate()
      }
      applyFocus()
      renderer.domElement.style.cursor = hovered ? 'pointer' : 'grab'
    }
    if (hovered) {
      const rect = container.getBoundingClientRect()
      tooltip.style.display = 'block'
      tooltip.textContent = ''
      const b = document.createElement('b')
      b.textContent = hovered.node.name
      tooltip.appendChild(b)
      if (hovered.node.tip) {
        const s = document.createElement('span')
        s.textContent = hovered.node.tip
        tooltip.appendChild(s)
      }
      const hint = document.createElement('i')
      hint.textContent = '点击聚焦 · 双击进入'
      tooltip.appendChild(hint)
      tooltip.style.left = Math.min(e.clientX - rect.left + 16, rect.width - 200) + 'px'
      tooltip.style.top = (e.clientY - rect.top + 14) + 'px'
    } else {
      tooltip.style.display = 'none'
    }
  }

  const navigate = (nd) => {
    if (nd.articleId) onNavigate(`/article/${nd.articleId}`)
    else if (nd.tag) onNavigate('/quiz')
    else if (nd.id.startsWith('cat-')) onNavigate(`/articles?categoryId=${nd.id.slice(4)}`)
  }

  const select = (obj) => {
    selected = obj
    applyFocus()
    onSelect?.(obj ? obj.node : null)
    if (obj) {
      pauseAutoRotate()
      _v.copy(obj.mesh.position)
      _d.copy(camera.position).sub(_v).normalize()
        .multiplyScalar(obj.node.category === 0 ? 30 : 15)
      flyTo(_v, _v.clone().add(_d).add(new THREE.Vector3(0, 3, 0)), 1000)
    } else {
      flyTo(new THREE.Vector3(0, 0, 0), HOME_POS, 1000)
      scheduleAutoRotate()
    }
  }

  const onDown = (e) => {
    if (e.button !== 0) return
    pauseAutoRotate()
    moved = false
    downAt = { x: e.clientX, y: e.clientY }
    setPointer(e)
    const obj = pick()
    if (!obj) return
    dragNode = obj
    controls.enabled = false
    renderer.domElement.style.cursor = 'grabbing'
    camera.getWorldDirection(dragNormal)
    dragPlane.setFromNormalAndCoplanarPoint(dragNormal, obj.mesh.position)
    raycaster.setFromCamera(pointer, camera)
    if (raycaster.ray.intersectPlane(dragPlane, dragPoint)) {
      dragOffset.copy(obj.mesh.position).sub(dragPoint)
    } else {
      dragOffset.set(0, 0, 0)
    }
  }
  const onUp = () => {
    if (dragNode) {
      dragNode = null
      controls.enabled = true
      renderer.domElement.style.cursor = hovered ? 'pointer' : 'grab'
    }
    scheduleAutoRotate()
  }
  const onClick = () => {
    if (moved) return
    if (hovered) select(hovered)
    else if (selected) select(null)
  }
  const onDblClick = () => {
    if (hovered) navigate(hovered.node)
  }

  renderer.domElement.addEventListener('pointermove', onMove)
  renderer.domElement.addEventListener('pointerdown', onDown)
  renderer.domElement.addEventListener('click', onClick)
  renderer.domElement.addEventListener('dblclick', onDblClick)
  window.addEventListener('pointerup', onUp)

  /* ---------- 渲染循环 ---------- */
  const t0 = performance.now()
  let spin = 0
  let lastNow = performance.now()
  const Y_AXIS = new THREE.Vector3(0, 1, 0)
  const animate = () => {
    raf = requestAnimationFrame(animate)
    const now = performance.now()
    const dt = Math.min((now - lastNow) / 1000, 0.05)
    lastNow = now
    const t = (now - t0) / 1000
    if (!reduced && !hovered && !dragNode && !selected) spin += dt * 0.016

    for (const o of nodeObjs) {
      o.pos.copy(o.base).applyAxisAngle(Y_AXIS, spin)
      if (o !== dragNode && o.offset.lengthSq() > 0.0001) {
        o.offset.lerp(_v.set(0, 0, 0), dragNode ? 0.02 : 0.055)
      }
      const bob = reduced ? 0 : Math.sin(t * 0.55 + o.phase) * 0.28
      o.mesh.position.copy(o.pos).add(o.offset)
      o.mesh.position.y += bob
      /* 入场：星子从中心次第飞散到各自位置 */
      if (!reduced && t < 2.4) {
        const delay = o.node.category === 0 ? 0 : o.node.category === 1 ? 0.25 : o.node.category === 2 ? 0.55 : 0.85
        const k = Math.min(Math.max((t - delay) / 1.15, 0), 1)
        const e = 1 - Math.pow(1 - k, 3)
        o.mesh.position.multiplyScalar(0.12 + 0.88 * e)
        const target = (o === hovered ? 1.3 : 1) * o.mesh.userData.baseR
        o.mesh.scale.setScalar(Math.max(target * e, 0.001))
      }
      /* 行星环缓转、卫星环绕 */
      if (o.decor && !reduced) {
        o.decor.rotation.y = t * (o.node.category === 0 ? 0.14 : 0.22) + o.phase
        const moon = o.decor.getObjectByName('moon')
        if (moon) {
          const ma = t * 1.15 + o.phase * 3
          moon.position.set(Math.cos(ma) * 2.35, Math.sin(ma * 1.7) * 0.5, Math.sin(ma) * 2.35)
        }
      }
      // 星子呼吸：辉光微微涨落
      if (!reduced && o !== hovered) {
        const baseHalo = o.node.category === 0 ? 0.2 : o.node.category === 1 ? 0.26 : 0.17
        const focus = hovered || selected
        const lit = !focus || o === focus || neighbors.get(focus.node.id).has(o.node.id)
        if (lit) o.haloMat.opacity = baseHalo * (0.88 + Math.sin(t * 1.1 + o.phase) * 0.14)
      }
    }
    if (dragNode) {
      const near = neighbors.get(dragNode.node.id)
      for (const o of nodeObjs) {
        if (o === dragNode || !near.has(o.node.id)) continue
        o.offset.lerp(_v.copy(dragNode.offset).multiplyScalar(0.3), 0.08)
      }
    }
    for (const l of linkLines) {
      const a = nodeObjs[l.userData.source]
      const b = nodeObjs[l.userData.target]
      if (!a || !b) continue
      const pa = a.mesh.position, pb = b.mesh.position
      _v.addVectors(pa, pb).multiplyScalar(0.5)
      _v.y += pa.distanceTo(pb) * 0.045
      const arr = l.geometry.attributes.position
      for (let i = 0; i <= SEG; i++) {
        const s = i / SEG, u = 1 - s
        arr.setXYZ(i,
          u * u * pa.x + 2 * u * s * _v.x + s * s * pb.x,
          u * u * pa.y + 2 * u * s * _v.y + s * s * pb.y,
          u * u * pa.z + 2 * u * s * _v.z + s * s * pb.z)
      }
      arr.needsUpdate = true
    }
    starLayers.forEach((pts, i) => {
      if (!reduced) pts.rotation.y = t * (0.003 + i * 0.0016)
    })
    if (!reduced) {
      dustGroup.rotation.y = spin * 0.55 + t * 0.004
      const motes = scene.getObjectByName('motes')
      if (motes) { motes.rotation.y = -t * 0.006; motes.position.y = Math.sin(t * 0.24) * 0.7 }
    }
    /* 流光沿星轨流动 */
    {
      const arr = flowGeo.attributes.position
      linkLines.forEach((l, li) => {
        const a = nodeObjs[l.userData.source]
        const b = nodeObjs[l.userData.target]
        const pa = a.mesh.position, pb = b.mesh.position
        _v.addVectors(pa, pb).multiplyScalar(0.5)
        _v.y += pa.distanceTo(pb) * 0.045
        for (let k = 0; k < FLOW_PER_LINK; k++) {
          const sPos = reduced ? (k + 0.5) / FLOW_PER_LINK
            : ((t * 0.14 + k / FLOW_PER_LINK + li * 0.37) % 1)
          const u = 1 - sPos
          arr.setXYZ(li * FLOW_PER_LINK + k,
            u * u * pa.x + 2 * u * sPos * _v.x + sPos * sPos * pb.x,
            u * u * pa.y + 2 * u * sPos * _v.y + sPos * sPos * pb.y,
            u * u * pa.z + 2 * u * sPos * _v.z + sPos * sPos * pb.z)
        }
      })
      arr.needsUpdate = true
    }
    /* 流星 */
    if (!reduced) {
      for (const m of meteors) {
        m.t += dt
        if (m.t > 1.1) {
          if (Math.random() < dt * 0.16) {
            m.t = 0
            m.from.set((Math.random() - 0.5) * 130, 34 + Math.random() * 26, -55 - Math.random() * 40)
            m.vel.set((Math.random() < 0.5 ? -1 : 1) * (34 + Math.random() * 22), -(13 + Math.random() * 9), 0)
          } else {
            m.mat.opacity = 0
            continue
          }
        }
        const head = _v.copy(m.from).addScaledVector(m.vel, m.t)
        const tail = _d.copy(head).addScaledVector(m.vel, -0.14)
        const arr = m.line.geometry.attributes.position
        arr.setXYZ(0, tail.x, tail.y, tail.z)
        arr.setXYZ(1, head.x, head.y, head.z)
        arr.needsUpdate = true
        m.mat.opacity = Math.sin(Math.min(m.t / 1.1, 1) * Math.PI) * 0.85
      }
    }

    if (fly) {
      const k = Math.min((now - fly.t0) / fly.dur, 1)
      const e = 1 - Math.pow(1 - k, 3)
      controls.target.lerpVectors(fly.fromT, fly.toT, e)
      camera.position.lerpVectors(fly.fromC, fly.toC, e)
      if (k >= 1) fly = null
    }
    controls.update()
    composer.render()
    labelRenderer.render(scene, camera)
  }
  animate()

  return {
    resize() {
      if (!renderer || !W() || !H()) return
      camera.aspect = W() / H()
      camera.updateProjectionMatrix()
      renderer.setSize(W(), H())
      composer.setSize(W(), H())
      labelRenderer.setSize(W(), H())
    },
    resetView() {
      select(null)
    },
    dispose() {
      cancelAnimationFrame(raf)
      clearTimeout(autoResumeTimer)
      renderer.domElement.removeEventListener('pointermove', onMove)
      renderer.domElement.removeEventListener('pointerdown', onDown)
      renderer.domElement.removeEventListener('click', onClick)
      renderer.domElement.removeEventListener('dblclick', onDblClick)
      window.removeEventListener('pointerup', onUp)
      controls.dispose()
      disposables.forEach(d => d.dispose && d.dispose())
      composer.dispose?.()
      renderer.dispose()
      labelRenderer.domElement.remove()
      renderer.domElement.remove()
      tooltip.remove()
      scene.clear()
    }
  }
}
