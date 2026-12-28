import * as THREE from 'three'

/* 共享稻田场景：首页卷首与开场共用。
   “照片级”方向：
   1. 光照 + MeshStandardMaterial（不是无光照平面色）
   2. 叶片贴图（canvas 画绿茎→金穗渐变 + 叶脉），不再是纯色
   3. 每片叶单独调色（setColorAt 做亮度/暖色差异）
   4. 太阳投射真实阴影（shadow map）+ 地面接触阴影，把稻丛压进地里
   5. 暖雾拉纵深 */

const rnd = (a, b) => a + Math.random() * (b - a)

const makeDot = (stops) => {
  const c = document.createElement('canvas')
  c.width = c.height = 64
  const g = c.getContext('2d')
  const grad = g.createRadialGradient(32, 32, 0, 32, 32, 32)
  stops.forEach(([o, col]) => grad.addColorStop(o, col))
  g.fillStyle = grad
  g.fillRect(0, 0, 64, 64)
  return new THREE.CanvasTexture(c)
}

const makeSkyTexture = () => {
  const c = document.createElement('canvas')
  c.width = 512
  c.height = 256
  const g = c.getContext('2d')
  const grad = g.createLinearGradient(0, 0, 0, 256)
  grad.addColorStop(0, '#b9c6bd')
  grad.addColorStop(0.34, '#d9cba6')
  grad.addColorStop(0.62, '#f0d9a8')
  grad.addColorStop(0.8, '#f6e7c2')
  grad.addColorStop(1, '#faf0da')
  g.fillStyle = grad
  g.fillRect(0, 0, 512, 256)
  /* 几朵扁平的淡云，给高空一点空气感 */
  for (let i = 0; i < 6; i++) {
    const x = 40 + Math.random() * 430
    const y = 26 + Math.random() * 120
    const w = 70 + Math.random() * 130
    const cg = g.createRadialGradient(x, y, 0, x, y, w)
    cg.addColorStop(0, 'rgba(255,252,244,.42)')
    cg.addColorStop(0.55, 'rgba(255,250,238,.18)')
    cg.addColorStop(1, 'rgba(255,250,238,0)')
    g.fillStyle = cg
    g.beginPath()
    g.ellipse(x, y, w, w * 0.16, 0, 0, Math.PI * 2)
    g.fill()
  }
  return new THREE.CanvasTexture(c)
}

const makeGroundTexture = () => {
  const c = document.createElement('canvas')
  c.width = c.height = 512
  const g = c.getContext('2d')
  g.fillStyle = '#8f7f4e'
  g.fillRect(0, 0, 512, 512)
  for (let i = 0; i < 26000; i++) {
    const v = 30 + Math.random() * 40
    g.fillStyle = `rgba(${v + 22}, ${v * 0.88}, ${v * 0.5}, ${0.04 + Math.random() * 0.07})`
    g.fillRect(Math.random() * 512, Math.random() * 512, 1.1, 1.1)
  }
  /* 稻草茬：几笔短横线，破掉纯泥地的单调 */
  for (let i = 0; i < 90; i++) {
    const x = Math.random() * 512
    const y = Math.random() * 512
    g.strokeStyle = `rgba(120, 104, 66, ${0.12 + Math.random() * 0.14})`
    g.lineWidth = 1
    g.beginPath()
    g.moveTo(x, y)
    g.lineTo(x + 3 + Math.random() * 6, y + Math.random() * 2)
    g.stroke()
  }
  const tex = new THREE.CanvasTexture(c)
  tex.wrapS = tex.wrapT = THREE.RepeatWrapping
  tex.repeat.set(10, 8)
  return tex
}

/* 叶片贴图：绿茎到金黄稻穗的渐变 + 叶脉 + 顶部密集稻粒 */
const makeBladeTexture = () => {
  const c = document.createElement('canvas')
  c.width = 128
  c.height = 512
  const g = c.getContext('2d')
  const grad = g.createLinearGradient(0, 0, 0, 512)
  grad.addColorStop(0, '#2f4a2a')
  grad.addColorStop(0.3, '#4a6b3a')
  grad.addColorStop(0.55, '#7d8a44')
  grad.addColorStop(0.72, '#b08a3a')
  grad.addColorStop(0.88, '#d9a94a')
  grad.addColorStop(1, '#e8b95c')
  g.fillStyle = grad
  g.fillRect(0, 0, 128, 512)
  /* 叶脉：中脉亮线 + 两侧浅纹 */
  g.strokeStyle = 'rgba(255,255,236,.16)'
  g.lineWidth = 3
  g.beginPath()
  g.moveTo(64, 20)
  g.quadraticCurveTo(60, 260, 64, 500)
  g.stroke()
  g.lineWidth = 1.4
  g.strokeStyle = 'rgba(255,255,236,.08)'
  for (let i = 0; i < 6; i++) {
    const x = 14 + i * 20
    g.beginPath()
    g.moveTo(x, 30)
    g.quadraticCurveTo(x + (i % 2 ? 8 : -8), 260, 64, 500)
    g.stroke()
  }
  /* 稻穗颗粒：顶部密集的米粒形，越靠穗尖越收窄 */
  for (let i = 0; i < 130; i++) {
    const t = 0.62 + Math.random() * 0.38
    const y = t * 512
    const x = 64 + (Math.random() - 0.5) * 34 * (1 - (t - 0.62) * 0.5)
    const ry = 2.2 + Math.random() * 2.6
    g.fillStyle = `rgba(238, 196, 110, ${0.4 + Math.random() * 0.5})`
    g.beginPath()
    g.ellipse(x, y, 2.4, ry, (Math.random() - 0.5) * 0.5, 0, Math.PI * 2)
    g.fill()
    g.fillStyle = 'rgba(255, 226, 150, .5)'
    g.beginPath()
    g.ellipse(x - 0.6, y - 0.5, 1, ry * 0.4, 0, 0, Math.PI * 2)
    g.fill()
  }
  const tex = new THREE.CanvasTexture(c)
  tex.wrapS = tex.wrapT = THREE.ClampToEdgeWrapping
  return tex
}

const makeGroundShadow = () => {
  const c = document.createElement('canvas')
  c.width = c.height = 256
  const g = c.getContext('2d')
  const grad = g.createRadialGradient(128, 128, 20, 128, 128, 128)
  grad.addColorStop(0, 'rgba(0,0,0,.5)')
  grad.addColorStop(0.55, 'rgba(0,0,0,.28)')
  grad.addColorStop(1, 'rgba(0,0,0,0)')
  g.fillStyle = grad
  g.fillRect(0, 0, 256, 256)
  return new THREE.CanvasTexture(c)
}

/* 飞鸟剪影：两翼上举的 M 形，贴到透明平面上在远处掠过 */
const makeBirdTexture = () => {
  const c = document.createElement('canvas')
  c.width = 64
  c.height = 40
  const g = c.getContext('2d')
  g.strokeStyle = 'rgba(52, 58, 44, .9)'
  g.lineWidth = 3.5
  g.lineCap = 'round'
  g.beginPath()
  g.moveTo(6, 24)
  g.quadraticCurveTo(16, 5, 32, 20)
  g.quadraticCurveTo(48, 5, 58, 24)
  g.stroke()
  return new THREE.CanvasTexture(c)
}

const ridgeShape = (width, baseY, amp, seed) => {
  const shape = new THREE.Shape()
  const n = 48
  const xs = []
  const ys = []
  for (let i = 0; i <= n; i++) {
    const t = i / n
    const x = -width / 2 + t * width
    const y = baseY + (
      Math.sin(t * Math.PI * 2.3 + seed) * 0.5
      + Math.sin(t * Math.PI * 5.7 + seed * 1.7) * 0.3
      + Math.sin(t * Math.PI * 11.3 + seed * 2.3) * 0.18
    ) * amp
    xs.push(x)
    ys.push(y)
  }
  shape.moveTo(xs[0], -40)
  for (let i = 0; i <= n; i++) shape.lineTo(xs[i], ys[i])
  shape.lineTo(xs[n], -40)
  shape.closePath()
  return shape
}

export function createRiceField({ rows = 22, cols = 40, spread = 1.5, zStart = -27, zStep = 2.1, ambient = false } = {}) {
  let birdTex = null
  let sparkTex = null
  const scene = new THREE.Scene()
  scene.fog = new THREE.Fog(0xe0d0a8, 34, 110)

  scene.add(new THREE.HemisphereLight(0xfff6e4, 0x6b5a3e, 0.9))
  const sun = new THREE.DirectionalLight(0xffc98a, 2.6)
  sun.position.set(26, 36, 18)
  sun.castShadow = true
  sun.shadow.mapSize.set(2048, 2048)
  sun.shadow.camera.near = 4
  sun.shadow.camera.far = 150
  sun.shadow.camera.left = -40
  sun.shadow.camera.right = 40
  sun.shadow.camera.top = 40
  sun.shadow.camera.bottom = -40
  sun.shadow.bias = -0.0004
  sun.shadow.normalBias = 0.02
  scene.add(sun)
  scene.add(new THREE.AmbientLight(0xffe9c8, 0.32))
  /* 补光：自相机侧打来，把背阴面提亮，阴影不至于死黑 */
  const fill = new THREE.DirectionalLight(0xfff2dc, 0.55)
  fill.position.set(-18, 10, 24)
  scene.add(fill)

  const skyTex = makeSkyTexture()
  const sky = new THREE.Mesh(
    new THREE.PlaneGeometry(280, 170),
    new THREE.MeshBasicMaterial({ map: skyTex, fog: false, depthWrite: false })
  )
  sky.position.set(0, 32, -110)
  scene.add(sky)

  const coreTex = makeDot([[0, 'rgba(255,244,214,1)'], [0.35, 'rgba(255,226,168,.85)'], [1, 'rgba(255,214,150,0)']])
  const core = new THREE.Sprite(new THREE.SpriteMaterial({ map: coreTex, fog: false, depthWrite: false, transparent: true, blending: THREE.AdditiveBlending }))
  core.position.set(10, 7.6, -78)
  core.scale.set(9, 9, 1)
  scene.add(core)
  const glowTex = makeDot([[0, 'rgba(224,178,108,.95)'], [0.5, 'rgba(224,178,108,.38)'], [1, 'rgba(224,178,108,0)']])
  const glow = new THREE.Sprite(new THREE.SpriteMaterial({ map: glowTex, fog: false, depthWrite: false, transparent: true, blending: THREE.AdditiveBlending }))
  glow.position.set(10, 7.6, -78)
  glow.scale.set(56, 56, 1)
  scene.add(glow)

  const far = new THREE.Mesh(new THREE.ShapeGeometry(ridgeShape(160, 1.3, 6, 2.1)), new THREE.MeshBasicMaterial({ color: 0xa89a80, transparent: true, opacity: 0.5, depthWrite: false }))
  far.position.set(0, 0, -56)
  scene.add(far)
  const near = new THREE.Mesh(new THREE.ShapeGeometry(ridgeShape(146, 0.5, 4.8, 8.7)), new THREE.MeshBasicMaterial({ color: 0x76705a, transparent: true, opacity: 0.46, depthWrite: false }))
  near.position.set(0, 0, -42)
  scene.add(near)

  const groundTex = makeGroundTexture()
  const ground = new THREE.Mesh(
    new THREE.PlaneGeometry(240, 150),
    new THREE.MeshStandardMaterial({ map: groundTex, roughness: 1, metalness: 0 })
  )
  ground.rotation.x = -Math.PI / 2
  ground.position.set(0, -0.02, -18)
  ground.receiveShadow = true
  scene.add(ground)

  const shadowTex = makeGroundShadow()
  const groundShadow = new THREE.Mesh(
    new THREE.PlaneGeometry(90, 60),
    new THREE.MeshBasicMaterial({ map: shadowTex, transparent: true, depthWrite: false })
  )
  groundShadow.rotation.x = -Math.PI / 2
  groundShadow.position.set(0, 0.01, -8)
  scene.add(groundShadow)

  const tufts = []
  for (let r = 0; r < rows; r++) {
    for (let c = 0; c < cols; c++) {
      tufts.push({
        x: (c - cols / 2) * spread + (r % 2) * spread * 0.5 + rnd(-0.4, 0.4),
        z: zStart + r * zStep + rnd(-0.4, 0.4),
        ph: rnd(0, Math.PI * 2),
        sc: 0.72 + (r / rows) * 0.5 + rnd(-0.12, 0.2),
        yaw0: rnd(0, Math.PI * 2)
      })
    }
  }

  const bladeData = []
  tufts.forEach((d) => {
    for (let k = 0; k < 3; k++) {
      bladeData.push({
        x: d.x, z: d.z, sc: d.sc * (0.9 + rnd(0, 0.25)),
        yaw: d.yaw0 + k * 2.094 + rnd(-0.2, 0.2),
        pitch: 0.1 + (k % 2) * 0.1 + rnd(-0.05, 0.08),
        ph: d.ph
      })
    }
  })

  const bladeGeo = new THREE.PlaneGeometry(0.12, 1.75, 1, 7)
  bladeGeo.translate(0, 0.875, 0)
  const bp = bladeGeo.attributes.position
  for (let i = 0; i < bp.count; i++) {
    const y = bp.getY(i)
    const k = Math.max(0, Math.min(1, y / 1.75))
    bp.setX(i, bp.getX(i) * (1 - k * 0.6))
    bp.setZ(i, Math.pow(k, 2) * 0.3 + Math.pow(k, 3) * 0.24 + Math.sin(k * Math.PI) * 0.05)
  }
  bladeGeo.computeVertexNormals()

  const bladeTex = makeBladeTexture()
  const blades = new THREE.InstancedMesh(
    bladeGeo,
    new THREE.MeshStandardMaterial({ map: bladeTex, side: THREE.DoubleSide, roughness: 0.7, metalness: 0 }),
    bladeData.length
  )
  blades.instanceMatrix.setUsage(THREE.DynamicDrawUsage)
  blades.castShadow = true
  blades.receiveShadow = true
  /* 每片叶单独调色：亮度与暖色微差，避免一整片同色 */
  for (let i = 0; i < bladeData.length; i++) {
    const bright = 0.82 + rnd(0, 0.32)
    const warm = rnd(0, 0.1)
    blades.setColorAt(i, new THREE.Color(bright, bright * (0.97 + warm * 0.3), bright * (0.88 + warm * 0.5)))
  }
  blades.instanceColor.needsUpdate = true
  scene.add(blades)

  const inkTex = makeDot([[0, 'rgba(255,255,255,1)'], [0.4, 'rgba(255,255,255,.6)'], [1, 'rgba(255,255,255,0)']])
  const N = 130
  const pgeo = new THREE.BufferGeometry()
  const pos = new Float32Array(N * 3)
  const seed = new Float32Array(N)
  for (let i = 0; i < N; i++) {
    pos[i * 3] = rnd(-30, 30)
    pos[i * 3 + 1] = rnd(0.3, 11)
    pos[i * 3 + 2] = rnd(-50, 12)
    seed[i] = rnd(0, Math.PI * 2)
  }
  pgeo.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3))
  const points = new THREE.Points(pgeo, new THREE.PointsMaterial({ color: 0x211f19, size: 0.4, map: inkTex, transparent: true, opacity: 0.4, depthWrite: false }))
  points.userData = { seed }
  scene.add(points)

  /* 开场氛围：远空飞鸟掠过 + 金色光斑漂浮（只在开场开启，首页卷首不加） */
  const birds = []
  let sparks = null
  if (ambient) {
    birdTex = makeBirdTexture()
    const birdGeo = new THREE.PlaneGeometry(3.4, 2.2)
    const birdMat = new THREE.MeshBasicMaterial({ map: birdTex, transparent: true, depthWrite: false, side: THREE.DoubleSide })
    const birdDefs = [
      { speed: 2.4, y: 11.5, z: -46, offset: 0, scale: 1.0 },
      { speed: 1.8, y: 13.8, z: -60, offset: 26, scale: 0.72 },
      { speed: 2.9, y: 9.6, z: -38, offset: 12, scale: 0.58 },
      { speed: 2.0, y: 12.6, z: -72, offset: 42, scale: 0.5 }
    ]
    birdDefs.forEach((d) => {
      const b = new THREE.Mesh(birdGeo, birdMat)
      b.scale.setScalar(d.scale)
      b.position.set(0, d.y, d.z)
      b.userData = d
      scene.add(b)
      birds.push(b)
    })

    sparkTex = makeDot([[0, 'rgba(255,228,158,1)'], [0.4, 'rgba(255,214,138,.55)'], [1, 'rgba(255,200,110,0)']])
    const SN = 26
    const sgeo = new THREE.BufferGeometry()
    const spos = new Float32Array(SN * 3)
    const sseed = new Float32Array(SN)
    for (let i = 0; i < SN; i++) {
      spos[i * 3] = rnd(-26, 26)
      spos[i * 3 + 1] = rnd(0.4, 9)
      spos[i * 3 + 2] = rnd(-42, 8)
      sseed[i] = rnd(0, Math.PI * 2)
    }
    sgeo.setAttribute('position', new THREE.Float32BufferAttribute(spos, 3))
    sparks = new THREE.Points(sgeo, new THREE.PointsMaterial({ color: 0xffe0a0, size: 0.55, map: sparkTex, transparent: true, opacity: 0.5, depthWrite: false, blending: THREE.AdditiveBlending }))
    sparks.userData = { seed: sseed }
    scene.add(sparks)
  }

  const m = new THREE.Matrix4()
  const q = new THREE.Quaternion()
  const e = new THREE.Euler()
  const s = new THREE.Vector3()
  const p = new THREE.Vector3()

  const update = (t) => {
    for (let i = 0; i < bladeData.length; i++) {
      const d = bladeData[i]
      const wave = Math.sin(t * 1.3 + d.x * 0.9 + d.ph)
      e.set(d.pitch + wave * 0.2, d.yaw, 0)
      q.setFromEuler(e)
      s.setScalar(d.sc)
      p.set(d.x, 0.08, d.z)
      m.compose(p, q, s)
      blades.setMatrixAt(i, m)
    }
    blades.instanceMatrix.needsUpdate = true

    const pp = points.geometry.attributes.position
    for (let i = 0; i < pp.count; i++) {
      pp.setY(i, Math.max(0.2, (pp.getY(i) + 0.004) % 11))
      pp.setX(i, pp.getX(i) + Math.sin(t * 0.22 + seed[i]) * 0.0012)
    }
    pp.needsUpdate = true

    for (let i = 0; i < birds.length; i++) {
      const b = birds[i]
      const d = b.userData
      b.position.x = 45 - ((t * d.speed + d.offset) % 90)
      b.position.y = d.y + Math.sin(t * 0.7 + d.offset) * 0.6
    }
    if (sparks) {
      const sp = sparks.geometry.attributes.position
      const sseed = sparks.userData.seed
      for (let i = 0; i < sp.count; i++) {
        sp.setY(i, Math.max(0.3, (sp.getY(i) + 0.006) % 9))
        sp.setX(i, sp.getX(i) + Math.sin(t * 0.16 + sseed[i]) * 0.0016)
      }
      sp.needsUpdate = true
    }
  }

  const dispose = () => {
    scene.traverse((o) => {
      o.geometry?.dispose?.()
      const mt = o.material
      if (Array.isArray(mt)) mt.forEach((x) => x.dispose?.())
      else mt?.dispose?.()
    })
    skyTex.dispose()
    groundTex.dispose()
    shadowTex.dispose()
    bladeTex.dispose()
    glowTex.dispose()
    coreTex.dispose()
    inkTex.dispose()
    birdTex?.dispose()
    sparkTex?.dispose()
  }

  return { scene, update, dispose }
}
