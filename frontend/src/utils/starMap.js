/**
 * 知识星图 · 3D 星空渲染器（Three.js）
 *
 * 用法：
 *   const star = createStarMap(el, { nodes, links, onNavigate })
 *   star.resize() / star.dispose()
 *
 * 设计：深空星野 + 发光星球 + 金色星轨；节点用 3D 力导向预布局，
 * 25~100 节点规模下 O(n²) 迭代完全够用，布局完成后静置 + 呼吸漂浮。
 */
import * as THREE from 'three'
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js'
import { CSS2DRenderer, CSS2DObject } from 'three/examples/jsm/renderers/CSS2DRenderer.js'

/* 深空底色下的高亮版配色（与 2D 墨彩同源） */
const C = {
  root: '#e3c477',      // 主题 · 暖金
  cat: '#86b58a',       // 科普分类 · 青玉
  tag: '#8a8578',       // 知识点 · 未探索暖灰
  tagMastered: '#e6b84c', // 已掌握 · 亮金
  tagWeak: '#e05a3a',   // 薄弱 · 朱砂
  tagMid: '#d07a4e',    // 中等 · 赭
  art: '#7fa6c9',       // 科普文章 · 黛蓝
  link: 0x9a7635,
  linkHot: 0xe6b84c
}

function glowTexture() {
  const c = document.createElement('canvas')
  c.width = c.height = 128
  const g = c.getContext('2d')
  const grad = g.createRadialGradient(64, 64, 0, 64, 64, 64)
  grad.addColorStop(0, 'rgba(255,255,255,1)')
  grad.addColorStop(0.25, 'rgba(255,255,255,.45)')
  grad.addColorStop(0.6, 'rgba(255,255,255,.1)')
  grad.addColorStop(1, 'rgba(255,255,255,0)')
  g.fillStyle = grad
  g.fillRect(0, 0, 128, 128)
  const t = new THREE.CanvasTexture(c)
  t.colorSpace = THREE.SRGBColorSpace
  return t
}

/* 3D 力导向布局：斥力 + 弹簧 + 向心，返回 [Vector3] */
function layout3d(nodes, links, iterations = 380) {
  const n = nodes.length
  const pos = nodes.map(() =>
    new THREE.Vector3((Math.random() - 0.5) * 30, (Math.random() - 0.5) * 30, (Math.random() - 0.5) * 30))
  const vel = nodes.map(() => new THREE.Vector3())
  const K = 36        // 斥力系数
  const REST = 18     // 星轨理想长度
  const idx = new Map(nodes.map((nd, i) => [nd.id, i]))

  for (let it = 0; it < iterations; it++) {
    const cooling = 1 - it / iterations
    // 斥力
    for (let i = 0; i < n; i++) {
      for (let j = i + 1; j < n; j++) {
        const d = pos[i].clone().sub(pos[j])
        const dist = Math.max(d.length(), 0.6)
        const f = (K * K) / (dist * dist) * 0.02
        d.normalize().multiplyScalar(f)
        vel[i].add(d); vel[j].sub(d)
      }
    }
    // 星轨弹簧
    for (const l of links) {
      const a = idx.get(l.source), b = idx.get(l.target)
      if (a === undefined || b === undefined) continue
      const d = pos[a].clone().sub(pos[b])
      const dist = d.length() || 0.001
      d.normalize().multiplyScalar((dist - REST) * 0.045)
      vel[a].sub(d); vel[b].add(d)
    }
    // 向心 + 阻尼
    for (let i = 0; i < n; i++) {
      vel[i].add(pos[i].clone().multiplyScalar(-0.012))
      vel[i].multiplyScalar(0.82)
      const step = vel[i].length()
      if (step > 3) vel[i].multiplyScalar(3 / step)
      pos[i].add(vel[i].clone().multiplyScalar(cooling + 0.15))
    }
  }
  // 归一化到合适半径
  const box = new THREE.Box3().setFromPoints(pos)
  const center = box.getCenter(new THREE.Vector3())
  const radius = Math.max(box.getSize(new THREE.Vector3()).length() / 2, 1)
  const S = 21 / radius
  return pos.map(p => p.sub(center).multiplyScalar(S))
}

function nodeColor(nd, masteryMap) {
  if (nd.category === 0) return C.root
  if (nd.category === 1) return C.cat
  if (nd.category === 2) {
    const m = masteryMap?.[nd.tag]
    if (m === undefined) return C.tag
    if (m >= 80) return C.tagMastered
    if (m < 60) return C.tagWeak
    return C.tagMid
  }
  return C.art
}

export function createStarMap(container, { nodes, links, masteryMap = null, onNavigate }) {
  const W = () => container.clientWidth
  const H = () => container.clientHeight

  let renderer, labelRenderer, scene, camera, controls, raf = 0
  const disposables = []
  const nodeObjs = []   // { mesh, halo, label, base: Vector3, phase, color }
  const linkLines = []
  const tooltip = document.createElement('div')
  tooltip.className = 'star3d-tip'
  container.appendChild(tooltip)
  let hovered = null

  try {
    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
  } catch {
    throw new Error('WebGL 不可用')
  }
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  renderer.setSize(W(), H())
  renderer.domElement.className = 'star3d-canvas'
  // JS 创建的元素拿不到 Vue scoped 的 data-v 属性，定位样式必须内联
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
  camera = new THREE.PerspectiveCamera(55, W() / H(), 0.1, 500)
  camera.position.set(0, 10, 42)

  controls = new OrbitControls(camera, renderer.domElement)
  controls.enableDamping = true
  controls.dampingFactor = 0.06
  controls.autoRotate = true
  controls.autoRotateSpeed = 0.55
  controls.minDistance = 14
  controls.maxDistance = 110

  /* ---------- 星野（三层远星 + 微闪烁） ---------- */
  const gTex = glowTexture()
  disposables.push(gTex)
  const starLayers = []
  for (const layer of [{ count: 900, rMin: 60, rMax: 150, size: 0.55, opacity: 0.55 },
                       { count: 260, rMin: 45, rMax: 130, size: 1.1, opacity: 0.8 },
                       { count: 60, rMin: 40, rMax: 110, size: 2.0, opacity: 0.95 }]) {
    const posArr = new Float32Array(layer.count * 3)
    const colArr = new Float32Array(layer.count * 3)
    const palette = [new THREE.Color('#ffffff'), new THREE.Color('#ffd98a'), new THREE.Color('#9db8e8')]
    for (let i = 0; i < layer.count; i++) {
      const v = new THREE.Vector3().randomDirection().multiplyScalar(layer.rMin + Math.random() * (layer.rMax - layer.rMin))
      posArr.set([v.x, v.y, v.z], i * 3)
      const c = palette[Math.random() < 0.72 ? 0 : (Math.random() < 0.6 ? 1 : 2)]
      colArr.set([c.r, c.g, c.b], i * 3)
    }
    const geo = new THREE.BufferGeometry()
    geo.setAttribute('position', new THREE.BufferAttribute(posArr, 3))
    geo.setAttribute('color', new THREE.BufferAttribute(colArr, 3))
    const mat = new THREE.PointsMaterial({
      size: layer.size, vertexColors: true, transparent: true,
      opacity: layer.opacity, map: gTex, depthWrite: false,
      blending: THREE.AdditiveBlending, sizeAttenuation: true
    })
    const pts = new THREE.Points(geo, mat)
    scene.add(pts)
    starLayers.push(pts)
    disposables.push(geo, mat)
  }

  /* ---------- 星轨（每条独立，支持悬停高亮） ---------- */
  const idx = new Map(nodes.map((nd, i) => [nd.id, i]))
  const linkColor = new THREE.Color(C.link)
  for (const l of links) {
    // 布局后回填端点
    const geo = new THREE.BufferGeometry().setFromPoints([new THREE.Vector3(), new THREE.Vector3()])
    const mat = new THREE.LineBasicMaterial({ color: linkColor.clone(), transparent: true, opacity: 0.3 })
    const line = new THREE.Line(geo, mat)
    line.userData = { source: idx.get(l.source), target: idx.get(l.target) }
    scene.add(line)
    linkLines.push(line)
    disposables.push(geo, mat)
  }

  /* ---------- 星球布局与网格 ---------- */
  const positions = layout3d(nodes, links)
  const sphereGeo = new THREE.SphereGeometry(1, 24, 18)
  disposables.push(sphereGeo)

  nodes.forEach((nd, i) => {
    const color = new THREE.Color(nodeColor(nd, masteryMap))
    const r = Math.max(0.75, (nd.symbolSize || 24) / 22)

    const mat = new THREE.MeshBasicMaterial({ color })
    const mesh = new THREE.Mesh(sphereGeo, mat)
    mesh.scale.setScalar(r)
    mesh.position.copy(positions[i])

    const haloMat = new THREE.SpriteMaterial({
      map: gTex, color, transparent: true, opacity: 0.5,
      blending: THREE.AdditiveBlending, depthWrite: false
    })
    const halo = new THREE.Sprite(haloMat)
    halo.scale.setScalar(r * 3.6)
    mesh.add(halo)

    const labelDiv = document.createElement('div')
    // 根球体标签最大最亮，主题类次之，避免被其它标签叠糊
    labelDiv.className = 'star3d-label'
      + (nd.category === 0 ? ' root major' : nd.category === 1 ? ' major' : '')
    labelDiv.textContent = nd.name
    const label = new CSS2DObject(labelDiv)
    const labelY = r + (nd.category <= 1 ? 1.5 : 0.9)
    label.position.set(0, labelY, 0)
    mesh.add(label)

    mesh.userData = { node: nd, baseR: r }
    scene.add(mesh)
    nodeObjs.push({ mesh, haloMat, mat, base: positions[i].clone(), phase: Math.random() * Math.PI * 2,
                    label: labelDiv, labelObj: label, labelY, color, node: nd,
                    pos: positions[i].clone(), vel: new THREE.Vector3(), force: new THREE.Vector3() })
    disposables.push(mat, haloMat)
  })

  // 星轨端点在渲染循环里按星球实时位置回填（支持拖动星球）

  /* ---------- 交互：悬停 + 拖拽 + 点击 ---------- */
  const raycaster = new THREE.Raycaster()
  // 星球拖拽状态
  let dragNode = null
  let suppressClick = false
  let autoResumeTimer = null
  const dragPlane = new THREE.Plane()
  const dragPoint = new THREE.Vector3()
  const dragOffset = new THREE.Vector3()
  const dragNormal = new THREE.Vector3()
  const _d = new THREE.Vector3()   // 力模拟 / 拖拽共用的临时向量
  const pointer = new THREE.Vector2()
  const setPointer = (e) => {
    const rect = renderer.domElement.getBoundingClientRect()
    pointer.x = ((e.clientX - rect.left) / rect.width) * 2 - 1
    pointer.y = -((e.clientY - rect.top) / rect.height) * 2 + 1
  }

  const onMove = (e) => {
    setPointer(e)
    /* 拖星球：在过星球、面向相机的平面内移动，星轨由渲染循环跟随 */
    if (dragNode) {
      raycaster.setFromCamera(pointer, camera)
      if (raycaster.ray.intersectPlane(dragPlane, dragPoint)) {
        _d.copy(dragPoint).add(dragOffset)
        if (_d.length() > 26) _d.setLength(26)   // 别把星球甩出星野
        dragNode.pos.copy(_d)                    // 力模拟会带动邻居，松手后弹回原位
      }
      return
    }
    raycaster.setFromCamera(pointer, camera)
    const hit = raycaster.intersectObjects(nodeObjs.map(o => o.mesh), false)[0]
    const obj = hit ? nodeObjs.find(o => o.mesh === hit.object) : null
    if (obj !== hovered) {
      if (hovered) {
        hovered.mesh.scale.setScalar(hovered.mesh.userData.baseR)
        hovered.haloMat.opacity = 0.5
        hovered.label.classList.remove('hot')
        linkLines.forEach(l => { l.material.opacity = 0.3; l.material.color.set(C.link) })
      }
      hovered = obj
      if (hovered) {
        hovered.mesh.scale.setScalar(hovered.mesh.userData.baseR * 1.3)
        hovered.haloMat.opacity = 0.85
        hovered.label.classList.add('hot')
        // 邻接星轨点亮
        linkLines.forEach(l => {
          const a = nodeObjs[l.userData.source]?.node, b = nodeObjs[l.userData.target]?.node
          if (a === hovered.node || b === hovered.node) {
            l.material.opacity = 0.95; l.material.color.set(C.linkHot)
          }
        })
      }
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
      tooltip.style.left = Math.min(e.clientX - rect.left + 14, rect.width - 190) + 'px'
      tooltip.style.top = (e.clientY - rect.top + 12) + 'px'
    } else {
      tooltip.style.display = 'none'
    }
  }

  const onClick = () => {
    if (!hovered || suppressClick) return   // 刚拖完星球的那次 click 不当点击
    const nd = hovered.node
    if (nd.articleId) onNavigate(`/article/${nd.articleId}`)
    else if (nd.tag) onNavigate('/quiz')
    else if (nd.id.startsWith('cat-')) onNavigate(`/articles?categoryId=${nd.id.slice(4)}`)
  }

  /* ---------- 轻量力模拟：拖拽牵动邻居，松手后弹回原布局 ---------- */
  let simEnergy = 0
  let simActive = false
  const stepSim = () => {
    if (dragNode) {
      // 拖拽中：有限斥力挤开邻居 + 星轨弹簧带动跟动（力全部封顶，保证不发散）
      for (const o of nodeObjs) o.force.set(0, 0, 0)
      for (let i = 0; i < nodeObjs.length; i++) {
        for (let j = i + 1; j < nodeObjs.length; j++) {
          const a = nodeObjs[i], b = nodeObjs[j]
          _d.subVectors(b.pos, a.pos)
          const d = _d.length()
          const minD = a.mesh.userData.baseR + b.mesh.userData.baseR + 2.4
          if (d < minD && d > 1e-4) {
            const push = Math.min((minD - d) * 0.08, 0.4)
            _d.multiplyScalar(push / d)
            a.force.sub(_d); b.force.add(_d)
          }
        }
      }
      for (const l of linkLines) {
        const a = nodeObjs[l.userData.source], b = nodeObjs[l.userData.target]
        if (!a || !b) continue
        _d.subVectors(b.pos, a.pos)
        const d = _d.length() || 1e-4
        const pull = Math.min((d - a.base.distanceTo(b.base)) * 0.05, 0.3)
        _d.multiplyScalar(pull / d)
        a.force.add(_d); b.force.sub(_d)
      }
      for (const o of nodeObjs) {
        if (o === dragNode) { o.vel.set(0, 0, 0); continue }
        _d.subVectors(o.base, o.pos)
        o.force.addScaledVector(_d, 0.02)          // 温和的回位倾向，拖拽暂停时星球不乱飘
        o.vel.add(o.force).multiplyScalar(0.82)
        if (o.vel.lengthSq() > 0.64) o.vel.setLength(0.8)
        o.pos.add(o.vel)
      }
      simEnergy = 1
    } else {
      // 松手后：整体指数衰减弹回原布局，天然收敛、绝不发散
      let maxOff = 0
      for (const o of nodeObjs) {
        o.vel.set(0, 0, 0)
        o.pos.lerp(o.base, 0.05)
        maxOff = Math.max(maxOff, o.pos.distanceTo(o.base))
      }
      simEnergy = maxOff > 0.02 ? 1 : 0
    }
  }

  /* ---------- 自动旋转的暂停与延时恢复 ---------- */  const pauseAutoRotate = () => {
    controls.autoRotate = false
    clearTimeout(autoResumeTimer)
  }
  const scheduleAutoRotate = () => {
    clearTimeout(autoResumeTimer)
    autoResumeTimer = setTimeout(() => { controls.autoRotate = true }, 3000)
  }

  /* ---------- 星球拖拽（capture 阶段先于 OrbitControls 处理） ---------- */
  const onDown = (e) => {
    if (e.button !== 0) return
    pauseAutoRotate()
    suppressClick = false
    setPointer(e)
    raycaster.setFromCamera(pointer, camera)
    const hit = raycaster.intersectObjects(nodeObjs.map(o => o.mesh), false)[0]
    if (!hit) return                       // 空白处按下 → 交给 OrbitControls 旋转视角
    const obj = nodeObjs.find(o => o.mesh === hit.object)
    dragNode = obj
    controls.enabled = false               // 拖星球期间锁定镜头旋转
    renderer.domElement.style.cursor = 'grabbing'
    camera.getWorldDirection(dragNormal)
    dragPlane.setFromNormalAndCoplanarPoint(dragNormal, obj.mesh.position)
    if (raycaster.ray.intersectPlane(dragPlane, dragPoint)) {
      dragOffset.copy(obj.mesh.position).sub(dragPoint)
    } else {
      dragOffset.set(0, 0, 0)
    }
  }
  const onUp = () => {
    if (dragNode) {
      dragNode = null
      suppressClick = true                 // pointerup 之后紧跟的 click 事件跳过
      setTimeout(() => { suppressClick = false }, 0)
      controls.enabled = true
      renderer.domElement.style.cursor = hovered ? 'pointer' : 'grab'
    }
    scheduleAutoRotate()                   // 松手 3 秒后再恢复自转，而不是立刻转走
  }

  renderer.domElement.addEventListener('pointermove', onMove)
  renderer.domElement.addEventListener('click', onClick)
  renderer.domElement.addEventListener('pointerdown', onDown)
  window.addEventListener('pointerup', onUp)

  /* ---------- 渲染循环 ---------- */
  /* THREE.Clock 在当前版本已标记弃用（每次进页都警告），改用 performance.now 计秒 */
  const t0 = performance.now()
  const _v = new THREE.Vector3()
  let contRect = renderer.domElement.getBoundingClientRect()
  let rootLabelClipped = false
  const animate = () => {
    raf = requestAnimationFrame(animate)
    const t = (performance.now() - t0) / 1000
    // 星球物理：拖拽时活跃，松手后弹回原布局并渐渐静止
    if (dragNode || simEnergy > 0.0004) {
      stepSim()
      simActive = true
    } else if (simActive) {
      nodeObjs.forEach(o => o.pos.copy(o.base))   // 静止收尾：精确归位
      simEnergy = 0
      simActive = false
    }
    // 呼吸漂浮叠加在物理位置上
    nodeObjs.forEach(o => {
      o.mesh.position.set(o.pos.x, o.pos.y + Math.sin(t * 0.7 + o.phase) * 0.45, o.pos.z)
    })
    // 星野极缓自转 + 亮星闪烁
    starLayers.forEach((pts, i) => {
      pts.rotation.y = t * (0.004 + i * 0.002)
      pts.rotation.x = Math.sin(t * 0.01 + i) * 0.02
    })
    // 星轨端点跟随星球实时位置（含拖拽与漂浮）
    linkLines.forEach(l => {
      const a = nodeObjs[l.userData.source], b = nodeObjs[l.userData.target]
      if (!a || !b) return
      const arr = l.geometry.attributes.position
      arr.setXYZ(0, a.mesh.position.x, a.mesh.position.y, a.mesh.position.z)
      arr.setXYZ(1, b.mesh.position.x, b.mesh.position.y, b.mesh.position.z)
      arr.needsUpdate = true
    })
    // 标签叠放由 CSS2DRenderer 按深度自动排序（zOrder）
    controls.update()
    renderer.render(scene, camera)
    labelRenderer.render(scene, camera)
    // 根球体标签：永远置顶；锚点快被容器裁掉时贴到球心（深色文字），任何缩放下都完整可见
    if (nodeObjs.length) {
      const rootObj = nodeObjs[0]
      rootObj.label.style.zIndex = '3000'
      // 锚点世界坐标 = 标签局部位置经 mesh 矩阵变换（含缩放/漂浮）
      _v.set(0, rootObj.labelY, 0).applyMatrix4(rootObj.mesh.matrixWorld)
      _v.project(camera)
      const px = (_v.x + 1) / 2 * contRect.width
      const py = (1 - _v.y) / 2 * contRect.height
      const clipped = py < 18 || px < 56 || px > contRect.width - 56 || py > contRect.height - 18
      if (clipped !== rootLabelClipped) {
        rootLabelClipped = clipped
        rootObj.labelObj.position.set(0, clipped ? 0 : rootObj.labelY, 0)
        rootObj.label.classList.toggle('on-sphere', clipped)
      }
    }
  }
  animate()

  const api = {
    resize() {
      if (!renderer) return
      camera.aspect = W() / H()
      camera.updateProjectionMatrix()
      renderer.setSize(W(), H())
      labelRenderer.setSize(W(), H())
      contRect = renderer.domElement.getBoundingClientRect()
    },
    dispose() {
      cancelAnimationFrame(raf)
      clearTimeout(autoResumeTimer)
      renderer.domElement.removeEventListener('pointermove', onMove)
      renderer.domElement.removeEventListener('click', onClick)
      renderer.domElement.removeEventListener('pointerdown', onDown)
      window.removeEventListener('pointerup', onUp)
      controls.dispose()
      disposables.forEach(d => d.dispose && d.dispose())
      renderer.dispose()
      labelRenderer.domElement.remove()
      renderer.domElement.remove()
      tooltip.remove()
      scene.clear()
    }
  }
  if (typeof window !== 'undefined') window.__starMap = { api, scene, camera, nodeObjs, controls }
  return api
}
