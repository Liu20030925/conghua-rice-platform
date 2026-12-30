<template>
  <!-- 卷首「画心」：真实照片 + WebGL 景深 3D。
       照片作纹理全幅铺满（cover 裁切），纵向伪深度驱动鼠标视差
       （下部近景稻穗位移大、上部天空位移小），近景叠轻微稻浪摇曳，
       再加一层 3D 金尘粒子。WebGL/纹理失败才显示照片兜底，
       正常情况下 DOM 里没有 <img>，不会露出照片边缘。 -->
  <div ref="root" class="hero-field" aria-hidden="true">
    <canvas ref="cv" class="hf-canvas"></canvas>
    <img
      v-if="failed"
      class="hf-fallback"
      src="/images/banner-dawn.webp"
      alt=""
      decoding="async"
    >
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

/* paused：开场动画播放期间由 Home 置 true，本场景停渲染让行，避免双 WebGL 同跑。 */
const props = defineProps({ paused: { type: Boolean, default: false } })

const root = ref(null)
const cv = ref(null)
const failed = ref(false)

const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const finePointer = window.matchMedia('(pointer: fine)').matches

let gl = null
let quadProg = null
let dustProg = null
let quadBuf = null
let dustBuf = null
let texture = null
let texReady = false
let texAspect = 1536 / 921
let raf = 0
let ro = null
let io = null
let disposed = false
let inView = true
let lastFrame = 0
let lastTick = 0
let elapsed = 0
let lastW = 0
let lastH = 0

/* 指针目标/阻尼值（-1..1）；无指针时由自动漂移驱动 */
const ptr = { tx: 0, ty: 0, x: 0, y: 0, seen: false }

const QUAD_VS = `
attribute vec2 aPos;
varying vec2 vUv;
void main() {
  vUv = aPos * 0.5 + 0.5;
  gl_Position = vec4(aPos, 0.0, 1.0);
}`

const QUAD_FS = `
precision highp float;
varying vec2 vUv;
uniform sampler2D uTex;
uniform float uTexReady;
uniform float uCanvasAspect;
uniform float uTexAspect;
uniform vec2 uPtr;
uniform float uTime;

vec3 warmGrade(vec3 c) {
  float l = dot(c, vec3(0.299, 0.587, 0.114));
  c = mix(vec3(l), c, 1.06);
  c *= vec3(1.03, 1.0, 0.94);
  c = mix(c, c * c * (3.0 - 2.0 * c), 0.18);
  return c;
}

void main() {
  /* cover 裁切：等效 object-fit: cover + object-position: 50% 62%
     （GL 纹理 v 自下而上，62% 自上 = 焦点 v 0.38） */
  vec2 uv = vUv;
  float zoom = 1.09;
  vec2 scale = vec2(1.0);
  if (uCanvasAspect > uTexAspect) {
    scale.y = uTexAspect / uCanvasAspect;
  } else {
    scale.x = uCanvasAspect / uTexAspect;
  }
  vec2 focal = vec2(0.5, 0.38);
  vec2 tuv = focal + (uv - 0.5) * scale / zoom;

  /* 纵向伪深度：画面下部近景稻穗深、上部天空浅 */
  float depth = pow(clamp(1.0 - uv.y, 0.0, 1.0), 1.55);
  float horizon = smoothstep(0.98, 0.55, uv.y);
  depth *= horizon;

  /* 鼠标视差：近景位移大、天空几乎不动 */
  tuv += uPtr * (0.0035 + depth * 0.017) * vec2(1.0, 0.62);

  /* 稻浪摇曳：只动近景，成片横扫，幅度克制 */
  float sway = sin(uTime * 1.05 - uv.x * 7.0 + uv.y * 9.0)
             + 0.55 * sin(uTime * 0.62 - uv.x * 13.0 - uv.y * 5.0);
  tuv.x += sway * 0.0016 * depth;
  tuv.y += cos(uTime * 0.8 - uv.x * 6.0) * 0.0009 * depth;

  vec3 photo = texture2D(uTex, clamp(tuv, 0.001, 0.999)).rgb;
  /* 纹理未到时的暖色占位，与照片同色温 */
  vec3 place = mix(vec3(0.76, 0.62, 0.36), vec3(0.94, 0.86, 0.66), uv.y);
  vec3 col = warmGrade(mix(place, photo, uTexReady));

  /* 暖光晕随指针微移 */
  vec2 glowC = vec2(0.68 + uPtr.x * 0.08, 0.82 - uPtr.y * 0.06);
  float glow = exp(-pow(distance(uv * vec2(uCanvasAspect, 1.0), glowC * vec2(uCanvasAspect, 1.0)) * 1.55, 2.0));
  col += vec3(1.0, 0.82, 0.5) * glow * 0.13;

  /* 轻暗角收边，融进纸本装裱 */
  float vig = smoothstep(1.25, 0.45, distance(uv, vec2(0.5, 0.52)));
  col *= mix(0.9, 1.0, vig);

  gl_FragColor = vec4(col, 1.0);
}`

const DUST_VS = `
attribute vec4 aSeed; /* x, y, depth(0远1近), phase */
uniform float uTime;
uniform vec2 uPtr;
uniform float uPixelRatio;
varying float vAlpha;
void main() {
  float depth = aSeed.z;
  vec2 p = aSeed.xy;
  float speed = 0.008 + depth * 0.02;
  p.y = fract(p.y + uTime * speed);
  p.x = fract(p.x + sin(uTime * (0.14 + depth * 0.2) + aSeed.w * 6.2831) * 0.012 + uTime * 0.0022 * (0.4 + depth));
  /* 近尘视差大、远尘小 */
  p += uPtr * (0.006 + depth * 0.03);
  float twinkle = 0.55 + 0.45 * sin(uTime * (1.1 + depth * 1.6) + aSeed.w * 40.0);
  float edge = smoothstep(0.0, 0.1, p.y) * smoothstep(1.0, 0.88, p.y);
  vAlpha = twinkle * edge * (0.25 + depth * 0.75);
  gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
  gl_PointSize = (1.4 + depth * 3.6) * uPixelRatio;
}`

const DUST_FS = `
precision mediump float;
varying float vAlpha;
void main() {
  float d = distance(gl_PointCoord, vec2(0.5));
  float a = smoothstep(0.5, 0.05, d) * vAlpha * 0.75;
  gl_FragColor = vec4(vec3(1.0, 0.84, 0.52) * a, a);
}`

const compile = (type, src) => {
  const sh = gl.createShader(type)
  gl.shaderSource(sh, src)
  gl.compileShader(sh)
  if (!gl.getShaderParameter(sh, gl.COMPILE_STATUS)) {
    throw new Error(gl.getShaderInfoLog(sh) || 'shader compile failed')
  }
  return sh
}

const makeProgram = (vs, fs) => {
  const prog = gl.createProgram()
  gl.attachShader(prog, compile(gl.VERTEX_SHADER, vs))
  gl.attachShader(prog, compile(gl.FRAGMENT_SHADER, fs))
  gl.linkProgram(prog)
  if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) {
    throw new Error(gl.getProgramInfoLog(prog) || 'program link failed')
  }
  return prog
}

const DUST_COUNT = 280

const initGL = () => {
  gl = cv.value.getContext('webgl', {
    antialias: false,
    alpha: false,
    depth: false,
    stencil: false,
    powerPreference: 'low-power'
  })
  if (!gl) throw new Error('webgl unavailable')

  quadProg = makeProgram(QUAD_VS, QUAD_FS)
  dustProg = makeProgram(DUST_VS, DUST_FS)

  quadBuf = gl.createBuffer()
  gl.bindBuffer(gl.ARRAY_BUFFER, quadBuf)
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW)

  const seeds = new Float32Array(DUST_COUNT * 4)
  let s = 20261230
  const rnd = () => {
    s = (s * 1664525 + 1013904223) >>> 0
    return s / 4294967296
  }
  for (let i = 0; i < DUST_COUNT; i++) {
    seeds[i * 4] = rnd()
    seeds[i * 4 + 1] = rnd()
    seeds[i * 4 + 2] = Math.pow(rnd(), 1.4)
    seeds[i * 4 + 3] = rnd()
  }
  dustBuf = gl.createBuffer()
  gl.bindBuffer(gl.ARRAY_BUFFER, dustBuf)
  gl.bufferData(gl.ARRAY_BUFFER, seeds, gl.STATIC_DRAW)

  texture = gl.createTexture()
  gl.bindTexture(gl.TEXTURE_2D, texture)
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE)
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE)
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR)
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR)
  /* 1x1 暖金占位，照片到达前不闪白 */
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE,
    new Uint8Array([216, 188, 128, 255]))

  const img = new Image()
  img.decoding = 'async'
  img.onload = () => {
    if (disposed || !gl) return
    texAspect = img.naturalWidth / img.naturalHeight
    gl.bindTexture(gl.TEXTURE_2D, texture)
    gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, true)
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, img)
    texReady = true
    if (reduced || props.paused) renderFrame(elapsed)
  }
  img.onerror = () => { if (!disposed) fail() }
  img.src = '/images/banner-dawn.webp'
}

const fail = () => {
  failed.value = true
  cancelAnimationFrame(raf)
  raf = 0
}

const renderFrame = (t) => {
  if (!gl || failed.value) return
  const w = cv.value.width
  const h = cv.value.height
  if (!w || !h) return
  gl.viewport(0, 0, w, h)

  /* 指针阻尼；触屏/无指针时缓慢自动漂移（呼吸感） */
  if (!ptr.seen && !reduced) {
    ptr.tx = Math.sin(t * 0.16) * 0.55
    ptr.ty = Math.sin(t * 0.11 + 1.3) * 0.35
  }
  ptr.x += (ptr.tx - ptr.x) * 0.045
  ptr.y += (ptr.ty - ptr.y) * 0.045

  gl.disable(gl.BLEND)
  gl.useProgram(quadProg)
  gl.bindBuffer(gl.ARRAY_BUFFER, quadBuf)
  const aPos = gl.getAttribLocation(quadProg, 'aPos')
  gl.enableVertexAttribArray(aPos)
  gl.vertexAttribPointer(aPos, 2, gl.FLOAT, false, 0, 0)
  gl.activeTexture(gl.TEXTURE0)
  gl.bindTexture(gl.TEXTURE_2D, texture)
  gl.uniform1i(gl.getUniformLocation(quadProg, 'uTex'), 0)
  gl.uniform1f(gl.getUniformLocation(quadProg, 'uTexReady'), texReady ? 1 : 0)
  gl.uniform1f(gl.getUniformLocation(quadProg, 'uCanvasAspect'), w / h)
  gl.uniform1f(gl.getUniformLocation(quadProg, 'uTexAspect'), texAspect)
  gl.uniform2f(gl.getUniformLocation(quadProg, 'uPtr'), ptr.x, ptr.y)
  gl.uniform1f(gl.getUniformLocation(quadProg, 'uTime'), t)
  gl.drawArrays(gl.TRIANGLES, 0, 3)
  gl.disableVertexAttribArray(aPos)

  gl.enable(gl.BLEND)
  gl.blendFunc(gl.ONE, gl.ONE)
  gl.useProgram(dustProg)
  gl.bindBuffer(gl.ARRAY_BUFFER, dustBuf)
  const aSeed = gl.getAttribLocation(dustProg, 'aSeed')
  gl.enableVertexAttribArray(aSeed)
  gl.vertexAttribPointer(aSeed, 4, gl.FLOAT, false, 0, 0)
  gl.uniform1f(gl.getUniformLocation(dustProg, 'uTime'), t)
  gl.uniform2f(gl.getUniformLocation(dustProg, 'uPtr'), -ptr.x, ptr.y)
  gl.uniform1f(gl.getUniformLocation(dustProg, 'uPixelRatio'),
    Math.min(window.devicePixelRatio || 1, 1.6))
  gl.drawArrays(gl.POINTS, 0, DUST_COUNT)
  gl.disableVertexAttribArray(aSeed)
}

const animate = (now) => {
  raf = 0
  if (disposed || props.paused || document.hidden || !inView || failed.value) {
    lastTick = 0
    return
  }
  if (lastTick) elapsed += Math.min(now - lastTick, 100) / 1000
  lastTick = now
  if (now - lastFrame >= 33) {
    lastFrame = now
    renderFrame(elapsed)
  }
  raf = requestAnimationFrame(animate)
}

const syncPlayback = () => {
  cancelAnimationFrame(raf)
  raf = 0
  lastTick = 0
  lastFrame = 0
  if (disposed || !gl || props.paused || document.hidden || !inView || failed.value) return
  if (reduced) {
    renderFrame(0.6)
    return
  }
  raf = requestAnimationFrame(animate)
}

watch(() => props.paused, () => syncPlayback())

const onVisibility = () => syncPlayback()

const onMove = (e) => {
  if (props.paused) return
  ptr.seen = true
  ptr.tx = (e.clientX / window.innerWidth - 0.5) * 2
  ptr.ty = (e.clientY / window.innerHeight - 0.5) * 2
}

onMounted(() => {
  try {
    initGL()
  } catch (err) {
    console.warn('[hero-field] WebGL 初始化失败，照片兜底', err)
    fail()
    return
  }

  const resize = () => {
    if (!root.value || !cv.value) return
    const w = root.value.clientWidth || 1
    const h = root.value.clientHeight || 1
    if (w === lastW && h === lastH) return
    lastW = w
    lastH = h
    const dpr = Math.min(window.devicePixelRatio || 1, 1.6)
    cv.value.width = Math.round(w * dpr)
    cv.value.height = Math.round(h * dpr)
    if (reduced || props.paused) renderFrame(elapsed)
  }
  resize()
  ro = new ResizeObserver(resize)
  ro.observe(root.value)

  io = new IntersectionObserver(([entry]) => {
    inView = entry.isIntersecting
    syncPlayback()
  }, { rootMargin: '120px' })
  io.observe(root.value)

  /* 开场期间预渲染一帧暖机，揭示时不卡 */
  if (props.paused) renderFrame(0)

  if (finePointer) window.addEventListener('pointermove', onMove, { passive: true })
  document.addEventListener('visibilitychange', onVisibility)
  syncPlayback()
})

onBeforeUnmount(() => {
  disposed = true
  cancelAnimationFrame(raf)
  ro?.disconnect()
  io?.disconnect()
  document.removeEventListener('visibilitychange', onVisibility)
  window.removeEventListener('pointermove', onMove)
  if (gl) {
    gl.deleteTexture(texture)
    gl.deleteBuffer(quadBuf)
    gl.deleteBuffer(dustBuf)
    gl.deleteProgram(quadProg)
    gl.deleteProgram(dustProg)
    gl.getExtension('WEBGL_lose_context')?.loseContext()
  }
  gl = null
})
</script>

<style scoped>
.hero-field {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
  background: linear-gradient(180deg, #e9d9ae, #c9a45e);
}
.hf-canvas {
  display: block;
  width: 100%;
  height: 100%;
}
.hf-fallback {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: 50% 62%;
  display: block;
}
</style>
