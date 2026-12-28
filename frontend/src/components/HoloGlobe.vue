<template>
  <!-- 左下角的背景地球：不接任何交互。
       球面自己带光照（半兰伯特 + 边缘内阴影 + 一层很轻的高光），
       外面套一层云和大气，慢慢摆一个很小的角度——中国始终朝着人。 -->
  <div ref="el" class="hg" :class="{ 'is-ready': ready }"></div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import * as THREE from 'three'

const el = ref(null)
const ready = ref(false)

const R = 100
const RAD = Math.PI / 180
const AIM = [108, 30]
const D = 330
/* 地轴倾角：北极偏左上，整颗球自左上朝右下斜过去，像摆在桌上的地球仪 */
const TILT = 12 * RAD

const TEX_W = 2048
const TEX_H = 1024

const projX = (lon) => ((lon + 180) / 360) * TEX_W
const projY = (lat) => ((90 - lat) / 180) * TEX_H

const toXYZ = (lon, lat, r = R) => {
  const phi = (90 - lat) * RAD
  const theta = (lon + 180) * RAD
  return new THREE.Vector3(
    -r * Math.sin(phi) * Math.cos(theta),
    r * Math.cos(phi),
    r * Math.sin(phi) * Math.sin(theta)
  )
}

const ringsOf = (geo) => {
  const out = []
  for (const f of geo.features || []) {
    const g = f.geometry
    if (!g) continue
    if (g.type === 'Polygon') out.push(g.coordinates[0])
    else if (g.type === 'MultiPolygon') g.coordinates.forEach((p) => out.push(p[0]))
  }
  return out
}

const trace = (ctx, rings) => {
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

/* 球面贴图：冷青的陆地、暗海、经纬网 */
const buildTexture = (world, china, gd, conghua) => {
  const cv = document.createElement('canvas')
  cv.width = TEX_W
  cv.height = TEX_H
  const ctx = cv.getContext('2d')

  const bg = ctx.createRadialGradient(TEX_W * 0.58, TEX_H * 0.32, 20, TEX_W * 0.5, TEX_H * 0.5, TEX_W * 0.72)
  bg.addColorStop(0, '#0a2b3a')
  bg.addColorStop(0.45, '#061a26')
  bg.addColorStop(1, '#020a11')
  ctx.fillStyle = bg
  ctx.fillRect(0, 0, TEX_W, TEX_H)

  for (let lon = -180; lon <= 180; lon += 15) {
    ctx.strokeStyle = lon === 0 ? 'rgba(120, 235, 252, .2)' : 'rgba(90, 190, 215, .075)'
    ctx.lineWidth = 1.4
    ctx.beginPath()
    ctx.moveTo(projX(lon), 0)
    ctx.lineTo(projX(lon), TEX_H)
    ctx.stroke()
  }
  for (let lat = -75; lat <= 75; lat += 15) {
    const strong = lat === 0 || lat === 23.5
    ctx.strokeStyle = strong ? 'rgba(120, 235, 252, .2)' : 'rgba(90, 190, 215, .075)'
    ctx.lineWidth = 1.4
    ctx.beginPath()
    ctx.moveTo(0, projY(lat))
    ctx.lineTo(TEX_W, projY(lat))
    ctx.stroke()
  }

  /* 世界陆地：只留极淡的一层 */
  trace(ctx, ringsOf(world))
  ctx.fillStyle = 'rgba(40, 128, 156, .26)'
  ctx.fill()
  ctx.strokeStyle = 'rgba(104, 214, 238, .34)'
  ctx.lineWidth = 1.6
  ctx.stroke()

  /* 中国：亮一级 */
  trace(ctx, ringsOf(china))
  ctx.fillStyle = 'rgba(74, 202, 230, .44)'
  ctx.fill()
  ctx.strokeStyle = 'rgba(198, 252, 255, .95)'
  ctx.lineWidth = 3.4
  ctx.stroke()

  /* 广东 */
  trace(ctx, ringsOf(gd))
  ctx.fillStyle = 'rgba(112, 238, 244, .6)'
  ctx.fill()
  ctx.strokeStyle = 'rgba(214, 255, 255, .95)'
  ctx.lineWidth = 3.8
  ctx.stroke()

  /* 从化：一点暖金 */
  trace(ctx, ringsOf(conghua))
  ctx.fillStyle = 'rgba(255, 202, 112, .9)'
  ctx.fill()

  return cv
}

/* 云：一张半透明的软团噪声，单独转，球就有“活气” */
const buildClouds = () => {
  const cv = document.createElement('canvas')
  cv.width = 1024
  cv.height = 512
  const ctx = cv.getContext('2d')
  ctx.clearRect(0, 0, cv.width, cv.height)

  for (let i = 0; i < 190; i++) {
    const x = Math.random() * cv.width
    const y = 40 + Math.random() * (cv.height - 80)
    const lat = (y / cv.height) * 180 - 90
    const belt = Math.cos((lat * Math.PI) / 180)
    const r = (12 + Math.random() * 46) * (0.5 + belt * 0.8)
    const g = ctx.createRadialGradient(x, y, 0, x, y, r)
    const a = 0.06 + Math.random() * 0.14
    g.addColorStop(0, `rgba(226, 248, 255, ${a})`)
    g.addColorStop(0.6, `rgba(200, 236, 250, ${a * 0.5})`)
    g.addColorStop(1, 'rgba(180, 226, 245, 0)')
    ctx.fillStyle = g
    ctx.beginPath()
    ctx.arc(x, y, r, 0, Math.PI * 2)
    ctx.fill()
  }
  return cv
}

let renderer = null
let scene = null
let camera = null
let globe = null
let clouds = null
let raf = 0
let ro = null
let t0 = performance.now()
let texRef = null
let cloudRef = null
let surfaceMatRef = null
let atmoMatRef = null

const animate = () => {
  raf = requestAnimationFrame(animate)
  /* THREE.Clock 在当前版本已标记弃用（控制台每次都警告），改用 performance.now 计秒 */
  const t = (performance.now() - t0) / 1000

  /* 不自转：球一直朝着中国。
     动效只留在表面——一道极淡的扫光慢慢横过，像投影在扫面；
     大气边缘随时间轻微呼吸。两者都不改变朝向。 */
  if (surfaceMatRef) surfaceMatRef.uniforms.uTime.value = t
  if (atmoMatRef) atmoMatRef.uniforms.uTime.value = t

  renderer.render(scene, camera)
}

onMounted(async () => {
  try {
    const [world, china, gd, conghua] = await Promise.all([
      fetch('/geo/world-land.json').then((r) => r.json()),
      fetch('/geo/china.json').then((r) => r.json()),
      fetch('/geo/guangdong.json').then((r) => r.json()),
      fetch('/geo/conghua.json').then((r) => r.json())
    ])

    scene = new THREE.Scene()

    texRef = new THREE.CanvasTexture(buildTexture(world, china, gd, conghua))
    texRef.colorSpace = THREE.NoColorSpace
    texRef.anisotropy = 8

    /* 球面自着色：半兰伯特让暗面不至于死黑，边缘内阴影让球“鼓”起来 */
    const surfaceMat = new THREE.ShaderMaterial({
      uniforms: {
        map: { value: texRef },
        lightDir: { value: new THREE.Vector3(-0.42, 0.5, 0.76).normalize() },
        rimColor: { value: new THREE.Color(0x62d8f2) },
        uTime: { value: 0 },
        uMotion: { value: 1 }
      },
      vertexShader: `
        varying vec2 vUv;
        varying vec3 vNormal;
        varying vec3 vView;
        void main() {
          vUv = uv;
          vNormal = normalize(normalMatrix * normal);
          vec4 mv = modelViewMatrix * vec4(position, 1.0);
          vView = normalize(-mv.xyz);
          gl_Position = projectionMatrix * mv;
        }
      `,
      fragmentShader: `
        uniform sampler2D map;
        uniform vec3 lightDir;
        uniform vec3 rimColor;
        uniform float uTime;
        uniform float uMotion;
        varying vec2 vUv;
        varying vec3 vNormal;
        varying vec3 vView;
        void main() {
          vec3 base = texture2D(map, vUv).rgb;
          vec3 N = normalize(vNormal);
          vec3 V = normalize(vView);

          float diff = clamp(dot(N, lightDir), 0.0, 1.0);
          float lambert = 0.46 + 0.5 * diff;

          vec3 H = normalize(lightDir + V);
          float spec = pow(clamp(dot(N, H), 0.0, 1.0), 52.0) * 0.12;

          /* 越靠轮廓越暗 + 一圈冷色边光，球的体积感靠这两项 */
          float ndv = clamp(dot(N, V), 0.0, 1.0);
          float limb = pow(1.0 - ndv, 2.1);

          vec3 col = base * lambert;
          col *= (1.0 - limb * 0.52);
          col += rimColor * limb * 0.26;
          col += spec;

          /* 一道很淡的扫光横过球面，周期约 14 秒，不改变任何朝向 */
          float band = fract(uTime * 0.071);
          float d = abs(vUv.x - band);
          d = min(d, 1.0 - d);
          float sweep = smoothstep(0.10, 0.0, d) * 0.16 * uMotion;
          col += vec3(0.42, 0.86, 1.0) * sweep * ndv;

          gl_FragColor = vec4(col, 1.0);
        }
      `
    })

    surfaceMatRef = surfaceMat
    globe = new THREE.Mesh(new THREE.SphereGeometry(R, 160, 120), surfaceMat)
    /* 地轴倾个角，才像摆在桌上的地球仪，而不是正对镜头的投影球 */
    scene.add(globe)

    /* 云层：比地面高一点，半透明，自己慢慢走 */
    cloudRef = new THREE.CanvasTexture(buildClouds())
    cloudRef.colorSpace = THREE.NoColorSpace
    clouds = new THREE.Mesh(
      new THREE.SphereGeometry(R * 1.006, 96, 64),
      new THREE.MeshBasicMaterial({
        map: cloudRef,
        transparent: true,
        opacity: 0.34,
        depthWrite: false,
        blending: THREE.AdditiveBlending
      })
    )
    scene.add(clouds)

    /* 经纬线框，极淡 */
    const wire = new THREE.Mesh(
      new THREE.SphereGeometry(R * 1.003, 48, 32),
      new THREE.MeshBasicMaterial({
        color: 0x8ceaff,
        wireframe: true,
        transparent: true,
        opacity: 0.035,
        depthWrite: false,
        blending: THREE.AdditiveBlending
      })
    )
    scene.add(wire)

    /* 大气：外缘一圈冷光 */
    const atmo = new THREE.Mesh(
      new THREE.SphereGeometry(R * 1.11, 72, 54),
      new THREE.ShaderMaterial({
        uniforms: {
          glowColor: { value: new THREE.Color(0x46c8ea) },
          uTime: { value: 0 },
          uMotion: { value: 1 }
        },
        vertexShader: `
          varying vec3 vNormal;
          void main() {
            vNormal = normalize(normalMatrix * normal);
            gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0);
          }
        `,
        fragmentShader: `
          uniform vec3 glowColor;
          uniform float uTime;
          uniform float uMotion;
          varying vec3 vNormal;
          void main() {
            float i = pow(0.5 - dot(vNormal, vec3(0.0, 0.0, 1.0)), 3.0);
            float breathe = mix(1.0, 0.82 + 0.18 * sin(uTime * 0.55), uMotion);
            gl_FragColor = vec4(glowColor, 1.0) * max(i, 0.0) * 0.85 * breathe;
          }
        `,
        side: THREE.BackSide,
        blending: THREE.AdditiveBlending,
        transparent: true,
        depthWrite: false
      })
    )
    atmoMatRef = atmo.material
    scene.add(atmo)

    const noMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    if (noMotion) {
      surfaceMatRef.uniforms.uMotion.value = 0
      atmoMatRef.uniforms.uMotion.value = 0
    }

    camera = new THREE.PerspectiveCamera(32, 1, 0.5, 4000)
    camera.position.copy(toXYZ(AIM[0], AIM[1], 1).normalize().multiplyScalar(D))
    /* 倾斜的是“上方向”，画面里的地轴就斜了，而中国仍在正对位置 */
    camera.up.set(-Math.sin(TILT), Math.cos(TILT), 0)
    camera.lookAt(0, 0, 0)

    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
    renderer.setClearColor(0x000000, 0)
    el.value.appendChild(renderer.domElement)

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

    t0 = performance.now()
    animate()
    window.setTimeout(() => { ready.value = true }, 300)
  } catch (e) {
    // eslint-disable-next-line no-console -- 背景球失败不该影响主图
    console.warn('[holo-globe] 初始化失败', e)
    ready.value = true
  }
})

onBeforeUnmount(() => {
  cancelAnimationFrame(raf)
  ro?.disconnect()
  if (renderer) {
    renderer.dispose()
    renderer.domElement.remove()
  }
  texRef?.dispose()
  cloudRef?.dispose()
  scene = null
  camera = null
  renderer = null
})
</script>

<style scoped>
.hg {
  width: 100%;
  height: 100%;
  opacity: 0;
  transition: opacity 1.2s var(--ease-out);
  cursor: default;
  pointer-events: none;
}
.hg.is-ready { opacity: 1; }
.hg :deep(canvas) { display: block; width: 100% !important; height: 100% !important; }

@media (prefers-reduced-motion: reduce) {
  .hg { transition: none; }
}
</style>
