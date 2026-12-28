<template>
  <!-- 功能页的签名视觉层（Three.js）。每页一种，与该页功能对应：
       wave    稻浪线框   —— 田野档案（一片起伏的田）
       radar   检索雷达   —— 全站搜索（扫描环 + 旋转扫掠 + 命中点）
       paddy   秧田       —— 答题闯关（一垄垄插在水里的秧苗，随风摆）
       shards  碎片       —— 错题本（被打碎、待拼回的陶片）
       weave   神经网格   —— AI 出题官（节点之间明暗脉冲的网）
       ripple  回声涟漪   —— 智能问答（一问激起一圈圈回响）
       helix   成长螺旋   —— 个人中心（两条缠绕上升的轨迹）
       leaves  飘叶       —— 稻香投稿（远处田埂上慢慢飘落的叶子）
       只自转、不可交互（纯背景）。系统要求减少动态效果时静态渲染一帧。 -->
  <div ref="el" class="stage-viz" :class="['v-' + variant]" aria-hidden="true"></div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import * as THREE from 'three'

const props = defineProps({
  variant: { type: String, default: 'wave' },
  /* 主题双色（十六进制），与页面 --st-a / --st-b 对应 */
  color: { type: String, default: '#8fd6ff' },
  accent: { type: String, default: '#ffcf8a' },
  /* 密度档位：low | normal */
  density: { type: String, default: 'normal' }
})

const el = ref(null)

let renderer = null
let scene = null
let camera = null
let group = null
let raf = 0
let ro = null
let io = null
let inView = true
let lastFrame = 0
let t0 = 0
let disposed = false
let step = null          // 当前形态的逐帧更新函数
const noMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const low = props.density === 'low'
const rnd = (a, b) => a + Math.random() * (b - a)

/* 镜头自己缓慢地左右摆、轻微俯仰，不跟鼠标、不响应拖拽 */
const camBase = { x: 0, y: 0, z: 60, ly: 0 }

const lineMat = (color, opacity) => new THREE.LineBasicMaterial({ color, transparent: true, opacity, depthWrite: false })
const basicMat = (color, opacity) => new THREE.MeshBasicMaterial({ color, transparent: true, opacity, depthWrite: false })
const circle = (r, seg) => {
  const pts = []
  for (let k = 0; k < seg; k++) { const a = (k / seg) * Math.PI * 2; pts.push(new THREE.Vector3(Math.cos(a) * r, Math.sin(a) * r, 0)) }
  return pts
}

/* ---------- 各形态 ---------- */

/* wave：稻浪线框 + 谷穗点阵（线要淡、点要小：它是远处的底，不是主角） */
const buildWave = () => {
  const seg = low ? [56, 28] : [96, 50]
  const geo = new THREE.PlaneGeometry(190, 110, seg[0], seg[1])
  geo.rotateX(-Math.PI / 2)
  const base = Float32Array.from(geo.attributes.position.array)
  const mesh = new THREE.Mesh(geo, new THREE.MeshBasicMaterial({ color: props.color, wireframe: true, transparent: true, opacity: 0.055, depthWrite: false }))
  mesh.position.y = -14
  group.add(mesh)
  const stepN = low ? 12 : 8
  const pts = []
  const pos = geo.attributes.position
  for (let i = 0; i < pos.count; i += stepN) pts.push(pos.getX(i), pos.getY(i), pos.getZ(i))
  const pg = new THREE.BufferGeometry()
  pg.setAttribute('position', new THREE.Float32BufferAttribute(pts, 3))
  const points = new THREE.Points(pg, new THREE.PointsMaterial({ color: props.accent, size: 0.42, transparent: true, opacity: 0.38, depthWrite: false }))
  points.position.y = -13.8
  group.add(points)
  camBase.y = 26; camBase.ly = -10; camBase.z = 72
  step = (t) => {
    const arr = pos.array
    for (let i = 0; i < pos.count; i++) {
      const x = base[i * 3]
      const z = base[i * 3 + 2]
      arr[i * 3 + 1] = Math.sin(x * 0.07 + t * 0.6) * 1.8 + Math.cos(z * 0.11 - t * 0.4) * 1.4 + Math.sin((x + z) * 0.03 + t * 0.25) * 2.2
    }
    pos.needsUpdate = true
    const pp = points.geometry.attributes.position
    const out = pp.array
    for (let j = 0, i = 0; i < pos.count && j * 3 + 2 < out.length; i += stepN, j++) {
      out[j * 3] = arr[i * 3]; out[j * 3 + 1] = arr[i * 3 + 1]; out[j * 3 + 2] = arr[i * 3 + 2]
    }
    pp.needsUpdate = true
  }
}

/* radar：同心扫描环 + 刻度 + 旋转扫掠扇 + 随机点亮的命中点 */
const buildRadar = () => {
  const n = low ? 4 : 6
  for (let i = 0; i < n; i++) {
    const r = 7 + i * 5
    group.add(new THREE.LineLoop(new THREE.BufferGeometry().setFromPoints(circle(r, 120)), lineMat(props.color, i === n - 1 ? 0.3 : 0.14)))
  }
  const R = 7 + (n - 1) * 5
  const axis = [new THREE.Vector3(-R, 0, 0), new THREE.Vector3(R, 0, 0), new THREE.Vector3(0, -R, 0), new THREE.Vector3(0, R, 0)]
  group.add(new THREE.LineSegments(new THREE.BufferGeometry().setFromPoints(axis), lineMat(props.color, 0.1)))
  const ticks = []
  for (let k = 0; k < 72; k++) {
    const a = (k / 72) * Math.PI * 2
    const l = k % 6 === 0 ? 1.2 : 0.5
    ticks.push(new THREE.Vector3(Math.cos(a) * R, Math.sin(a) * R, 0), new THREE.Vector3(Math.cos(a) * (R + l), Math.sin(a) * (R + l), 0))
  }
  group.add(new THREE.LineSegments(new THREE.BufferGeometry().setFromPoints(ticks), lineMat(props.accent, 0.32)))
  /* 扫掠扇面 + 射线 */
  const sweep = new THREE.Mesh(new THREE.CircleGeometry(R, 48, -0.42, 0.42), basicMat(props.accent, 0.08))
  sweep.add(new THREE.Line(new THREE.BufferGeometry().setFromPoints([new THREE.Vector3(0, 0, 0), new THREE.Vector3(R, 0, 0)]), lineMat(props.accent, 0.6)))
  group.add(sweep)
  group.add(new THREE.Mesh(new THREE.SphereGeometry(0.9, 20, 14), basicMat(props.accent, 0.8)))
  const m = low ? 10 : 18
  const hits = []
  const hitGeo = new THREE.SphereGeometry(0.55, 10, 8)
  for (let i = 0; i < m; i++) {
    const a = Math.random() * Math.PI * 2
    const rr = rnd(3, R - 1)
    const h = new THREE.Mesh(hitGeo, basicMat(props.color, 0.6))
    h.position.set(Math.cos(a) * rr, Math.sin(a) * rr, 0)
    h.userData = { ph: Math.random() * Math.PI * 2, sp: rnd(0.6, 1.6) }
    hits.push(h)
    group.add(h)
  }
  camBase.z = 70
  step = (t) => {
    sweep.rotation.z = t * 0.9
    hits.forEach((h) => {
      const s = 0.6 + Math.max(0, Math.sin(t * h.userData.sp + h.userData.ph)) * 1.6
      h.scale.setScalar(s)
      h.material.opacity = 0.2 + Math.min(1, (s - 0.6) / 1.6) * 0.45
    })
  }
}

/* steps：一级级升高的石阶，顶上立旗 */
const buildSteps = () => {
  const n = low ? 6 : 9
  const geo = new THREE.BoxGeometry(9, 1.2, 6)
  const edges = new THREE.EdgesGeometry(geo)
  const slabs = []
  for (let i = 0; i < n; i++) {
    const s = new THREE.Mesh(geo, basicMat(props.color, 0.07 + i * 0.008))
    s.position.set((i - n / 2) * 8.5, i * 3.2 - 14, 0)
    s.userData = { y0: s.position.y, ph: i * 0.6 }
    s.add(new THREE.LineSegments(edges, lineMat(i === n - 1 ? props.accent : props.color, i === n - 1 ? 0.6 : 0.26)))
    slabs.push(s)
    group.add(s)
  }
  const topX = (n - 1 - n / 2) * 8.5
  const topY = (n - 1) * 3.2 - 14 + 0.6
  const pole = new THREE.Mesh(new THREE.CylinderGeometry(0.12, 0.12, 11, 8), basicMat(props.accent, 0.6))
  pole.position.set(topX, topY + 5.5, 0)
  group.add(pole)
  const flag = new THREE.Mesh(new THREE.PlaneGeometry(4.5, 2.6, 8, 1), basicMat(props.accent, 0.35))
  flag.position.set(topX + 2.3, topY + 9.8, 0)
  group.add(flag)
  const lamps = []
  for (let i = 0; i < n; i++) {
    const d = new THREE.Mesh(new THREE.SphereGeometry(0.35, 10, 8), basicMat(props.accent, 0.7))
    d.position.set((i - n / 2) * 8.5 - 4, i * 3.2 - 14 + 1.2, 3.2)
    d.userData = { ph: i }
    lamps.push(d)
    group.add(d)
  }
  camBase.z = 78
  step = (t) => {
    slabs.forEach((c) => { c.position.y = c.userData.y0 + Math.sin(t * 0.8 + c.userData.ph) * 0.35 })
    const p = flag.geometry.attributes.position
    for (let i = 0; i < p.count; i++) p.setZ(i, Math.sin(p.getX(i) * 1.2 + t * 3) * 0.25 * (p.getX(i) + 2.25) / 4.5)
    p.needsUpdate = true
    lamps.forEach((c) => { c.material.opacity = 0.3 + Math.max(0, Math.sin(t * 1.6 - c.userData.ph * 0.9)) * 0.45 })
  }
}

/* shards：漂浮翻滚的碎片 */
const buildShards = () => {
  const n = low ? 90 : 170
  const geo = new THREE.TetrahedronGeometry(1)
  const mesh = new THREE.InstancedMesh(geo, new THREE.MeshBasicMaterial({ color: props.color, transparent: true, opacity: 0.2, depthWrite: false }), n)
  const wire = new THREE.InstancedMesh(new THREE.EdgesGeometry(geo), new THREE.LineBasicMaterial({ color: props.accent, transparent: true, opacity: 0.22, depthWrite: false }), n)
  mesh.userData = []
  const m = new THREE.Matrix4(), q = new THREE.Quaternion(), e = new THREE.Euler(), s = new THREE.Vector3(), p = new THREE.Vector3()
  for (let i = 0; i < n; i++) {
    const d = { x: rnd(-70, 70), y: rnd(-34, 34), z: rnd(-20, 20), rx: rnd(0, 6.28), ry: rnd(0, 6.28), vx: rnd(-0.3, 0.3), vy: rnd(-0.3, 0.3), sc: rnd(0.6, 2.4), ph: rnd(0, 6.28) }
    mesh.userData.push(d)
    e.set(d.rx, d.ry, 0); q.setFromEuler(e); s.setScalar(d.sc); p.set(d.x, d.y, d.z)
    m.compose(p, q, s)
    mesh.setMatrixAt(i, m); wire.setMatrixAt(i, m)
  }
  group.add(mesh, wire)
  step = (t) => {
    mesh.userData.forEach((d, i) => {
      e.set(d.rx + t * d.vx, d.ry + t * d.vy, 0); q.setFromEuler(e)
      s.setScalar(d.sc * (0.9 + Math.sin(t * 0.8 + d.ph) * 0.1))
      p.set(d.x + Math.sin(t * 0.3 + d.ph) * 3, d.y + Math.cos(t * 0.25 + d.ph) * 2, d.z)
      m.compose(p, q, s)
      mesh.setMatrixAt(i, m); wire.setMatrixAt(i, m)
    })
    mesh.instanceMatrix.needsUpdate = true; wire.instanceMatrix.needsUpdate = true
  }
}

/* weave：节点网格，连线明暗脉冲 */
const buildWeave = () => {
  const nx = low ? 5 : 7, ny = low ? 3 : 4, nz = low ? 2 : 3
  const nodes = []
  for (let i = 0; i < nx; i++) for (let j = 0; j < ny; j++) for (let k = 0; k < nz; k++) {
    nodes.push(new THREE.Vector3((i - (nx - 1) / 2) * 16 + rnd(-3, 3), (j - (ny - 1) / 2) * 13 + rnd(-2, 2), (k - (nz - 1) / 2) * 12 + rnd(-2, 2)))
  }
  group.add(new THREE.Points(new THREE.BufferGeometry().setFromPoints(nodes), new THREE.PointsMaterial({ color: props.accent, size: 0.75, transparent: true, opacity: 0.6, depthWrite: false })))
  const links = []
  for (let a = 0; a < nodes.length; a++) for (let b = a + 1; b < nodes.length; b++) {
    if (nodes[a].distanceTo(nodes[b]) < 17) links.push([a, b])
  }
  const lp = [], lc = []
  links.forEach(([a, b]) => { lp.push(nodes[a].x, nodes[a].y, nodes[a].z, nodes[b].x, nodes[b].y, nodes[b].z); lc.push(0, 0, 0, 0, 0, 0) })
  const lg = new THREE.BufferGeometry()
  lg.setAttribute('position', new THREE.Float32BufferAttribute(lp, 3))
  lg.setAttribute('color', new THREE.Float32BufferAttribute(lc, 3))
  const ca = new THREE.Color(props.color), cb = new THREE.Color(props.accent)
  group.add(new THREE.LineSegments(lg, new THREE.LineBasicMaterial({ vertexColors: true, transparent: true, opacity: 0.55, depthWrite: false })))
  camBase.z = 64
  step = (t) => {
    const col = lg.attributes.color
    for (let i = 0; i < links.length; i++) {
      /* 脉冲沿网络传播：强度随两端节点位置与时间变化 */
      const v = Math.max(0, Math.sin(t * 1.4 - (nodes[links[i][0]].x + nodes[links[i][1]].y) * 0.05))
      const o = i * 6
      col.array[o] = ca.r * 0.25 + cb.r * v; col.array[o + 1] = ca.g * 0.25 + cb.g * v; col.array[o + 2] = ca.b * 0.25 + cb.b * v
      col.array[o + 3] = col.array[o]; col.array[o + 4] = col.array[o + 1]; col.array[o + 5] = col.array[o + 2]
    }
    col.needsUpdate = true
  }
}

/* ripple：从中心一圈圈荡开的回声 */
const buildRipple = () => {
  const n = low ? 5 : 8
  const R = 48
  const rings = []
  for (let i = 0; i < n; i++) {
    const r = new THREE.Mesh(new THREE.RingGeometry(0.96, 1, 96), basicMat(props.color, 0.5))
    r.userData = { k: i / n }
    rings.push(r)
    group.add(r)
  }
  const core = new THREE.Mesh(new THREE.SphereGeometry(1.2, 20, 14), basicMat(props.accent, 0.9))
  group.add(core)
  const m = low ? 10 : 16
  const dots = []
  for (let i = 0; i < m; i++) {
    const a = Math.random() * Math.PI * 2
    const d = new THREE.Mesh(new THREE.SphereGeometry(0.4, 8, 6), basicMat(props.accent, 0.6))
    d.position.set(Math.cos(a) * rnd(10, 40), Math.sin(a) * rnd(8, 30), 0)
    d.userData = { ph: Math.random() * 6 }
    dots.push(d)
    group.add(d)
  }
  camBase.z = 66
  step = (t) => {
    rings.forEach((r) => {
      const s = ((t * 0.09 + r.userData.k) % 1)
      r.scale.setScalar(1 + s * R)
      r.material.opacity = (1 - s) * 0.32 + 0.03
    })
    core.scale.setScalar(1 + Math.sin(t * 2.2) * 0.15)
    dots.forEach((d) => { d.material.opacity = 0.15 + Math.max(0, Math.sin(t * 1.3 + d.userData.ph)) * 0.45 })
  }
}

/* helix：两条缠绕上升的成长轨迹，光点沿轨迹跑 */
const buildHelix = () => {
  const n = low ? 60 : 90
  const mk = (phase, color) => {
    const pts = []
    for (let i = 0; i < n; i++) {
      const u = i / (n - 1)
      const a = u * Math.PI * 6 + phase
      pts.push(new THREE.Vector3(Math.cos(a) * 11, (u - 0.5) * 64, Math.sin(a) * 11))
    }
    return new THREE.Line(new THREE.BufferGeometry().setFromPoints(pts), lineMat(color, 0.5))
  }
  group.add(mk(0, props.color), mk(Math.PI, props.accent))
  const rungs = []
  for (let i = 0; i < n; i += low ? 8 : 5) {
    const u = i / (n - 1)
    const ang = u * Math.PI * 6
    rungs.push(Math.cos(ang) * 11, (u - 0.5) * 64, Math.sin(ang) * 11, Math.cos(ang + Math.PI) * 11, (u - 0.5) * 64, Math.sin(ang + Math.PI) * 11)
  }
  const rg = new THREE.BufferGeometry()
  rg.setAttribute('position', new THREE.Float32BufferAttribute(rungs, 3))
  group.add(new THREE.LineSegments(rg, lineMat(props.color, 0.25)))
  const spark = new THREE.Mesh(new THREE.SphereGeometry(0.7, 10, 8), basicMat('#ffffff', 0.95))
  group.add(spark)
  camBase.z = 72
  step = (t) => {
    group.rotation.y = t * 0.25
    const u = (t * 0.08) % 1
    const ang = u * Math.PI * 6
    spark.position.set(Math.cos(ang) * 11, (u - 0.5) * 64, Math.sin(ang) * 11)
  }
}

/* sheets：飘着的稿纸 */
const buildSheets = () => {
  const n = low ? 24 : 44
  const geo = new THREE.BoxGeometry(3.4, 4.6, 0.06)
  const mesh = new THREE.InstancedMesh(geo, new THREE.MeshBasicMaterial({ color: props.color, transparent: true, opacity: 0.07, depthWrite: false }), n)
  const wire = new THREE.InstancedMesh(new THREE.EdgesGeometry(geo), new THREE.LineBasicMaterial({ color: props.accent, transparent: true, opacity: 0.3, depthWrite: false }), n)
  mesh.userData = []
  const m = new THREE.Matrix4(), q = new THREE.Quaternion(), e = new THREE.Euler(), s = new THREE.Vector3(), p = new THREE.Vector3()
  for (let i = 0; i < n; i++) {
    const d = { x: rnd(-75, 75), y: rnd(-36, 36), z: rnd(-24, 10), rx: rnd(-0.6, 0.6), ry: rnd(-0.8, 0.8), rz: rnd(0, 6.28), vx: rnd(-0.15, 0.15), vy: rnd(-0.25, 0.25), vz: rnd(-0.2, 0.2), ph: rnd(0, 6.28), sc: rnd(0.7, 1.5) }
    mesh.userData.push(d)
    e.set(d.rx, d.ry, d.rz); q.setFromEuler(e); s.setScalar(d.sc); p.set(d.x, d.y, d.z)
    m.compose(p, q, s)
    mesh.setMatrixAt(i, m); wire.setMatrixAt(i, m)
  }
  group.add(mesh, wire)
  step = (t) => {
    mesh.userData.forEach((d, i) => {
      e.set(d.rx + t * d.vx, d.ry + t * d.vy, d.rz + t * d.vz); q.setFromEuler(e)
      s.setScalar(d.sc)
      p.set(d.x + Math.sin(t * 0.3 + d.ph) * 4, d.y + Math.sin(t * 0.5 + d.ph) * 3, d.z)
      m.compose(p, q, s)
      mesh.setMatrixAt(i, m); wire.setMatrixAt(i, m)
    })
    mesh.instanceMatrix.needsUpdate = true; wire.instanceMatrix.needsUpdate = true
  }
}

/* paddy：晨曦水田——整齐行列的秧苗 + 镜像倒影 + 缓慢横移的水面波光 */
const buildPaddy = () => {
  const rows = low ? 5 : 7, cols = low ? 14 : 20
  const tufts = []
  for (let r = 0; r < rows; r++) for (let c = 0; c < cols; c++) {
    /* 整齐插秧：行列对齐，只留极小的自然抖动 */
    tufts.push({ x: (c - cols / 2) * 5.4 + (r % 2) * 2.7, z: 12 - r * 6 + rnd(-0.25, 0.25), ph: rnd(0, 6.28), sc: 0.95 + (r / rows) * 0.15 })
  }
  const blade = new THREE.PlaneGeometry(0.34, 4.2)
  blade.translate(0, 2.1, 0)
  const n = tufts.length * 3
  const mat = new THREE.MeshBasicMaterial({ color: props.color, transparent: true, opacity: 0.13, side: THREE.DoubleSide, depthWrite: false })
  const mesh = new THREE.InstancedMesh(blade, mat, n)
  /* 倒影：同一批叶片倒置压扁，更淡 */
  const mirror = new THREE.InstancedMesh(blade, new THREE.MeshBasicMaterial({ color: props.color, transparent: true, opacity: 0.045, side: THREE.DoubleSide, depthWrite: false }), n)
  const ears = new THREE.InstancedMesh(new THREE.PlaneGeometry(0.26, 0.8), new THREE.MeshBasicMaterial({ color: props.accent, transparent: true, opacity: 0.16, side: THREE.DoubleSide, depthWrite: false }), tufts.length)
  const m = new THREE.Matrix4(), q = new THREE.Quaternion(), e = new THREE.Euler(), s = new THREE.Vector3(), p = new THREE.Vector3()
  const mm = new THREE.Matrix4(), ms = new THREE.Vector3(), mp = new THREE.Vector3()
  group.add(mesh, mirror, ears)
  /* 水面波光：三条极淡的高光线缓慢横移 */
  const glints = []
  for (let i = 0; i < 3; i++) {
    const g = new THREE.Mesh(new THREE.PlaneGeometry(34, 0.35), basicMat(0xfff2d8, 0.05))
    g.rotation.x = -Math.PI / 2
    g.position.set(rnd(-40, 40), -0.3, 8 - i * 12)
    g.userData = { x0: g.position.x, sp: 0.9 + i * 0.5 }
    glints.push(g)
    group.add(g)
  }
  camBase.y = 9; camBase.ly = -3; camBase.z = 62
  step = (t) => {
    tufts.forEach((d, i) => {
      const sway = Math.sin(t * 0.9 + d.ph) * 0.14
      for (let k = 0; k < 3; k++) {
        const yaw = (k / 3) * Math.PI * 2 + d.ph
        e.set(-0.1 + Math.sin(t * 0.7 + d.ph + k) * 0.04, yaw, sway + (k - 1) * 0.16)
        q.setFromEuler(e)
        s.setScalar(d.sc)
        p.set(d.x, -0.4, d.z)
        m.compose(p, q, s)
        mesh.setMatrixAt(i * 3 + k, m)
        /* 倒影：y 取负、压扁 55% */
        ms.set(d.sc, -d.sc * 0.55, d.sc)
        mp.set(d.x, -0.5, d.z)
        mm.compose(mp, q, ms)
        mirror.setMatrixAt(i * 3 + k, mm)
      }
      e.set(-0.1, d.ph, sway * 0.6); q.setFromEuler(e)
      s.setScalar(d.sc); p.set(d.x, -0.4 + 4.1 * d.sc, d.z)
      m.compose(p, q, s)
      ears.setMatrixAt(i, m)
    })
    mesh.instanceMatrix.needsUpdate = true
    mirror.instanceMatrix.needsUpdate = true
    ears.instanceMatrix.needsUpdate = true
    glints.forEach((g) => { g.position.x = g.userData.x0 + Math.sin(t * 0.08 * g.userData.sp) * 26 })
  }
}

/* leaves：远处田埂上慢慢飘落的叶子（金色与青绿两色，各自翻滚） */
const buildLeaves = () => {
  const n = low ? 12 : 22
  const geo = new THREE.PlaneGeometry(1.5, 0.9)
  const mesh = new THREE.InstancedMesh(geo, new THREE.MeshBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0.26, side: THREE.DoubleSide, depthWrite: false }), n)
  mesh.userData = []
  const ca = new THREE.Color(props.color), cb = new THREE.Color(props.accent)
  const m = new THREE.Matrix4(), q = new THREE.Quaternion(), e = new THREE.Euler(), s = new THREE.Vector3(), p = new THREE.Vector3()
  for (let i = 0; i < n; i++) {
    mesh.userData.push({ x: rnd(-70, 70), y0: rnd(-30, 34), z: rnd(-30, 8), sp: rnd(1.2, 3.2), rx: rnd(0, 6.28), rz: rnd(0, 6.28), ph: rnd(0, 6.28), sc: rnd(0.7, 1.5) })
    mesh.setColorAt(i, i % 3 === 0 ? cb : ca)
  }
  group.add(mesh)
  camBase.z = 66
  step = (t) => {
    mesh.userData.forEach((d, i) => {
      e.set(d.rx + t * 0.4 * (i % 2 ? 1 : -1), t * 0.25, d.rz + Math.sin(t * 0.8 + d.ph) * 0.6); q.setFromEuler(e)
      s.setScalar(d.sc)
      p.set(d.x + Math.sin(t * 0.35 + d.ph) * 7, ((d.y0 - t * d.sp) % 70 + 70) % 70 - 30, d.z)
      m.compose(p, q, s)
      mesh.setMatrixAt(i, m)
    })
    mesh.instanceMatrix.needsUpdate = true
  }
}

/* dust：午后农技站——被阳光照亮的浮尘，缓慢布朗漂移（问答页中层） */
const buildDust = () => {
  const n = low ? 22 : 40
  const geo = new THREE.SphereGeometry(0.32, 8, 6)
  const mesh = new THREE.InstancedMesh(geo, new THREE.MeshBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0.5, depthWrite: false }), n)
  mesh.userData = []
  const ca = new THREE.Color(props.accent), cb = new THREE.Color(props.color)
  const m = new THREE.Matrix4(), q = new THREE.Quaternion(), s = new THREE.Vector3(), p = new THREE.Vector3()
  for (let i = 0; i < n; i++) {
    mesh.userData.push({ x: rnd(-64, 64), y: rnd(-30, 32), z: rnd(-24, 6), ph: rnd(0, 6.28), sp: rnd(0.05, 0.16), sc: rnd(0.5, 1.4) })
    mesh.setColorAt(i, i % 4 === 0 ? cb : ca)
  }
  group.add(mesh)
  camBase.z = 64
  step = (t) => {
    mesh.userData.forEach((d, i) => {
      s.setScalar(d.sc * (0.85 + Math.sin(t * 0.4 + d.ph) * 0.15))
      p.set(
        d.x + Math.sin(t * d.sp + d.ph) * 6 + Math.sin(t * d.sp * 2.7 + d.ph * 2) * 1.6,
        d.y + Math.cos(t * d.sp * 0.8 + d.ph) * 4,
        d.z
      )
      m.compose(p, q, s)
      mesh.setMatrixAt(i, m)
    })
    mesh.instanceMatrix.needsUpdate = true
  }
}

/* fireflies：夜色谷仓——十来个绿光点慢游，明灭呼吸；两点沿成长螺旋巡游（个人中心中层） */
const buildFireflies = () => {
  const n = low ? 8 : 12
  const geo = new THREE.SphereGeometry(0.5, 10, 8)
  const mesh = new THREE.InstancedMesh(geo, new THREE.MeshBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0.85, depthWrite: false }), n)
  mesh.userData = []
  const warm = new THREE.Color(props.accent), green = new THREE.Color('#b8f0a0')
  const m = new THREE.Matrix4(), q = new THREE.Quaternion(), s = new THREE.Vector3(), p = new THREE.Vector3()
  for (let i = 0; i < n; i++) {
    mesh.userData.push({ x: rnd(-56, 56), y: rnd(-26, 26), z: rnd(-20, 4), ph: rnd(0, 6.28), sp: rnd(0.08, 0.2), blink: rnd(0.25, 0.6) })
    mesh.setColorAt(i, i % 5 === 0 ? warm : green)
  }
  group.add(mesh)
  /* 两条极淡的成长螺旋轨迹：呼应旧版，光点沿其巡游 */
  const mkTrail = (phase) => {
    const pts = []
    for (let i = 0; i < 60; i++) {
      const u = i / 59
      const a = u * Math.PI * 4 + phase
      pts.push(new THREE.Vector3(Math.cos(a) * 14, (u - 0.5) * 52, Math.sin(a) * 14 - 10))
    }
    return new THREE.Line(new THREE.BufferGeometry().setFromPoints(pts), lineMat(props.accent, 0.1))
  }
  group.add(mkTrail(0), mkTrail(Math.PI))
  camBase.z = 66
  step = (t) => {
    mesh.userData.forEach((d, i) => {
      const glow = Math.max(0, Math.sin(t * d.blink + d.ph))
      s.setScalar(0.6 + glow * 0.8)
      if (i < 2) {
        const u = (t * 0.03 + i * 0.5) % 1
        const a = u * Math.PI * 4 + i * Math.PI
        p.set(Math.cos(a) * 14, (u - 0.5) * 52, Math.sin(a) * 14 - 10)
      } else {
        p.set(d.x + Math.sin(t * d.sp + d.ph) * 9, d.y + Math.sin(t * d.sp * 1.4 + d.ph * 1.7) * 6, d.z)
      }
      m.compose(p, q, s)
      mesh.setMatrixAt(i, m)
    })
    mesh.instanceMatrix.needsUpdate = true
  }
}

const BUILDERS = { wave: buildWave, radar: buildRadar, steps: buildSteps, shards: buildShards, weave: buildWeave, ripple: buildRipple, helix: buildHelix, sheets: buildSheets, paddy: buildPaddy, leaves: buildLeaves, dust: buildDust, fireflies: buildFireflies }

const renderFrame = () => {
  if (!renderer || !scene || !camera) return
  const t = (performance.now() - t0) / 1000
  if (!noMotion) step && step(t)
  const swayX = noMotion ? 0 : Math.sin(t * 0.12) * 7
  const swayY = noMotion ? 0 : Math.sin(t * 0.09 + 1.3) * 2.5
  camera.position.x = camBase.x + swayX
  camera.position.y = camBase.y + swayY
  camera.position.z = camBase.z
  camera.lookAt(swayX * 0.4, camBase.ly, 0)
  renderer.render(scene, camera)
}

const animate = (now) => {
  raf = 0
  if (disposed || noMotion || document.hidden || !inView) return
  // 装饰场景限制为约 30fps；功能交互仍由地图 / 星图自身处理。
  if (now - lastFrame >= 33) {
    lastFrame = now
    renderFrame()
  }
  raf = requestAnimationFrame(animate)
}

const syncPlayback = () => {
  cancelAnimationFrame(raf)
  raf = 0
  if (disposed || !renderer) return
  if (noMotion || document.hidden || !inView) {
    if (noMotion && inView && !document.hidden) renderFrame()
    return
  }
  raf = requestAnimationFrame(animate)
}

const onVisibility = () => syncPlayback()
const onContextLost = (event) => {
  event.preventDefault()
  cancelAnimationFrame(raf)
  raf = 0
  el.value?.classList.add('is-static')
}

onMounted(() => {
  try {
    scene = new THREE.Scene()
    /* 远处的东西渐隐进页面底色，不会在边缘露出硬邦邦的网格界线 */
    const bg = getComputedStyle(el.value.closest('.stage') || document.body).getPropertyValue('--st-bg').trim()
    if (bg) scene.fog = new THREE.FogExp2(new THREE.Color(bg), 0.012)
    camera = new THREE.PerspectiveCamera(38, 1, 0.5, 600)
    group = new THREE.Group()
    scene.add(group)
    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true, powerPreference: 'low-power' })
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.25))
    renderer.setClearColor(0x000000, 0)
    renderer.domElement.addEventListener('webglcontextlost', onContextLost)
    el.value.prepend(renderer.domElement)

    ;(BUILDERS[props.variant] || buildWave)()

    const resize = () => {
      if (!renderer) return
      const w = el.value.clientWidth || 1
      const h = el.value.clientHeight || 1
      camera.aspect = w / h
      camera.updateProjectionMatrix()
      renderer.setSize(w, h, false)
      if (noMotion) renderFrame()
    }
    resize()
    ro = new ResizeObserver(resize)
    ro.observe(el.value)
    io = new IntersectionObserver(([entry]) => {
      inView = entry.isIntersecting
      syncPlayback()
    }, { rootMargin: '80px' })
    io.observe(el.value)

    t0 = performance.now()
    document.addEventListener('visibilitychange', onVisibility)
    syncPlayback()
  } catch (e) {
    // eslint-disable-next-line no-console -- 背景层失败不该影响页面功能
    console.warn('[stage-viz] 初始化失败', e)
  }
})

onBeforeUnmount(() => {
  disposed = true
  cancelAnimationFrame(raf)
  ro?.disconnect()
  io?.disconnect()
  document.removeEventListener('visibilitychange', onVisibility)
  renderer?.domElement?.removeEventListener('webglcontextlost', onContextLost)
  group?.traverse((o) => {
    o.geometry?.dispose?.()
    const m = o.material
    if (Array.isArray(m)) m.forEach((x) => x.dispose?.())
    else m?.dispose?.()
  })
  renderer?.dispose()
  renderer?.domElement?.remove()
  scene = group = camera = renderer = step = null
})
</script>
