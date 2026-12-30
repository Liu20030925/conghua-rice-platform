<template>
  <div ref="rootEl" class="auth">
    <div class="auth-photo" aria-hidden="true"></div>
    <div class="auth-shade" aria-hidden="true"></div>
    <!-- 动态氛围层：柔雾 / 淡金光尘 / 弱阳光辉光 / 飞鸟（背景图内左右大稻穗框景即香米主题，不再叠前景稻穗层） -->
    <div class="auth-mist mist-a" aria-hidden="true"></div>
    <div class="auth-mist mist-b" aria-hidden="true"></div>
    <canvas ref="dustEl" class="auth-dust" aria-hidden="true"></canvas>
    <div class="auth-glow" aria-hidden="true"></div>
    <div class="auth-birds" aria-hidden="true">
      <svg class="bird bird-a" viewBox="0 0 24 12"><path d="M1 8 Q6 2 12 7 Q18 2 23 8" /></svg>
      <svg class="bird bird-b" viewBox="0 0 24 12"><path d="M1 8 Q6 2 12 7 Q18 2 23 8" /></svg>
      <svg class="bird bird-c" viewBox="0 0 24 12"><path d="M1 8 Q6 2 12 7 Q18 2 23 8" /></svg>
    </div>
    <!-- 从化地标意象：上方远山淡墨轮廓融入雾气 -->
    <svg class="auth-mountains" viewBox="0 0 1440 260" preserveAspectRatio="none" aria-hidden="true">
      <path class="ridge-far" d="M0 190 L150 105 L300 150 L470 70 L640 135 L820 60 L990 125 L1160 80 L1310 140 L1440 100 L1440 260 L0 260 Z" />
      <path class="ridge-near" d="M0 225 L190 150 L360 195 L560 120 L760 180 L960 115 L1150 175 L1330 135 L1440 170 L1440 260 L0 260 Z" />
    </svg>
    <p class="auth-geo-tag" aria-hidden="true">流溪河畔 · 从化</p>

    <button class="auth-back" type="button" @click="router.push('/')">
      <span class="back-arrow" aria-hidden="true">←</span>
      <span class="back-label">返回首页</span>
    </button>
    <main ref="panelEl" class="auth-panel" v-tilt="{ max: 4, lift: 3 }">
    <!-- 卡顶稻田横幅：晨光稻田窄幅渐隐入纸面，梯田等高线金描收边 -->
    <div class="card-banner" aria-hidden="true">
      <svg class="banner-contours" viewBox="0 0 560 96" preserveAspectRatio="none">
        <path d="M-10 78 Q 120 58 250 72 T 570 64" />
        <path d="M-10 88 Q 140 70 280 82 T 570 76" />
        <path d="M-10 68 Q 110 50 240 62 T 570 54" />
      </svg>
    </div>
    <aside class="auth-brand" aria-hidden="true">
      <!-- 金线稻穗图腾：与右上朱砂印左右呼应 -->
      <svg class="brand-ear" viewBox="0 0 40 64" aria-hidden="true">
        <path class="ear-stem" d="M20 62 C19 44 19 26 23 6" />
        <g class="ear-grains">
          <ellipse cx="14" cy="14" rx="3.2" ry="6.4" transform="rotate(-32 14 14)" />
          <ellipse cx="27" cy="11" rx="3.2" ry="6.4" transform="rotate(28 27 11)" />
          <ellipse cx="12.5" cy="25" rx="3.2" ry="6.4" transform="rotate(-36 12.5 25)" />
          <ellipse cx="28.5" cy="22" rx="3.2" ry="6.4" transform="rotate(32 28.5 22)" />
          <ellipse cx="12" cy="36" rx="3.2" ry="6.4" transform="rotate(-40 12 36)" />
          <ellipse cx="29" cy="33" rx="3.2" ry="6.4" transform="rotate(36 29 33)" />
          <ellipse cx="13" cy="47" rx="3" ry="6" transform="rotate(-44 13 47)" />
          <ellipse cx="28.5" cy="44" rx="3" ry="6" transform="rotate(40 28.5 44)" />
        </g>
        <path class="ear-leaf" d="M20 58 C10 54 4 46 3 36 C11 40 17 48 20 58 Z" />
      </svg>
      <p class="brand-title font-callig" data-depth style="--depth:26px">墨田长卷</p>
      <p class="brand-sub" data-depth style="--depth:16px">从化香米 · 一田两境</p>
      <span class="brand-seal" data-depth style="--depth:38px" aria-hidden="true">入</span>
    </aside>

      <div class="panel-tabs" :data-mode="mode" role="tablist" aria-label="登录注册切换">
        <button type="button" role="tab" :aria-selected="mode === 'login'"
          :class="{ on: mode === 'login' }" @click="router.push('/login')">登录</button>
        <button type="button" role="tab" :aria-selected="mode === 'register'"
          :class="{ on: mode === 'register' }" @click="router.push('/register')">注册</button>
      </div>

      <!-- 登录 -->
      <div ref="loginPanel" v-show="mode === 'login'" class="panel-form" aria-label="登录" :inert="mode !== 'login'">

        <el-form :model="loginForm" @submit.prevent="onLogin" class="frm">
          <label class="field">
            <span class="field-label mono">用户名</span>
            <el-input v-model="loginForm.username" size="default" placeholder="请输入用户名" autocomplete="username" name="username" />
          </label>
          <label class="field">
            <span class="field-label mono">密码</span>
            <el-input v-model="loginForm.password" type="password" size="default" placeholder="请输入密码" autocomplete="current-password" name="password"
              show-password @keyup.enter="onLogin" />
          </label>
          <el-button class="submit" size="default" :loading="busy" @click="onLogin">入田登录</el-button>
          <div class="panel-foot">
            <span>还没有账号？<router-link to="/register">立即注册 →</router-link></span>
          </div>
        </el-form>
      </div>

      <!-- 注册 -->
      <div ref="registerPanel" v-show="mode === 'register'" class="panel-form" aria-label="注册" :inert="mode !== 'register'">

        <el-form :model="regForm" @submit.prevent="onRegister" class="frm">
          <div class="field-row">
            <label class="field">
              <span class="field-label mono">用户名</span>
              <el-input v-model="regForm.username" size="default" placeholder="3—50 位，登录时使用" autocomplete="off" name="reg-username" />
            </label>
            <label class="field">
              <span class="field-label mono">昵称</span>
              <el-input v-model="regForm.nickname" size="default" placeholder="选填，显示在个人中心" autocomplete="off" name="reg-nickname" />
            </label>
          </div>
          <div class="field-row">
            <label class="field">
              <span class="field-label mono">性别</span>
              <el-radio-group v-model="regForm.gender" size="default">
                <el-radio-button :value="0">保密</el-radio-button>
                <el-radio-button :value="1">男</el-radio-button>
                <el-radio-button :value="2">女</el-radio-button>
              </el-radio-group>
            </label>
            <label class="field">
              <span class="field-label mono">出生年份</span>
              <el-select popper-class="auth-popper" v-model="regForm.birthYear" size="default" clearable placeholder="选填" style="width:100%">
                <el-option v-for="y in yearOptions" :key="y" :label="y + ' 年'" :value="y" />
              </el-select>
            </label>
          </div>
          <div class="field-row">
            <label class="field">
              <span class="field-label mono">所在地区</span>
              <el-select popper-class="auth-popper" v-model="regForm.region" size="default" filterable allow-create clearable placeholder="如 广东·广州" style="width:100%">
                <el-option v-for="r in regionOptions" :key="r" :label="r" :value="r" />
              </el-select>
            </label>
            <label class="field">
              <span class="field-label mono">身份</span>
              <el-select popper-class="auth-popper" v-model="regForm.identity" size="default" clearable placeholder="选填" style="width:100%">
                <el-option v-for="i in identityOptions" :key="i" :label="i" :value="i" />
              </el-select>
            </label>
          </div>
          <label class="field">
            <span class="field-label mono">一句话简介</span>
            <el-input v-model="regForm.bio" size="default" maxlength="200" show-word-limit placeholder="选填，如：想种好自家两亩稻" autocomplete="off" name="reg-bio" />
          </label>
          <label class="field">
            <span class="field-label mono">密码</span>
            <el-input v-model="regForm.password" type="password" size="default" placeholder="至少 8 位，含字母和数字" autocomplete="new-password" name="reg-password"
              show-password @keyup.enter="onRegister" />
          </label>
          <el-button class="submit" size="default" :loading="busy" @click="onRegister">入田注册</el-button>
          <div class="panel-foot">
            <span>已有账号？<router-link to="/login">直接登录 →</router-link></span>
          </div>
        </el-form>
      </div>
      <p class="card-colophon mono" aria-hidden="true">23°33′N · 113°35′E — 流溪河畔 · 北回归线上的稻田</p>
    </main>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import gsap from 'gsap'
import { ElMessage } from 'element-plus/es/components/message/index'
import { login, register } from '../api'
import { useUserStore } from '../store/user'

const router = useRouter()
const route = useRoute()
const store = useUserStore()

const mode = ref(route.path === '/register' ? 'register' : 'login')
const rootEl = ref(null)
const dustEl = ref(null)
const panelEl = ref(null)
const loginPanel = ref(null)
const registerPanel = ref(null)
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches

watch(
  () => route.path,
  (path) => {
    if (path === '/login' || path === '/register') mode.value = path === '/register' ? 'register' : 'login'
  }
)

const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', nickname: '', password: '', gender: 0, birthYear: null, region: '', identity: '', bio: '' })
const yearOptions = Array.from({ length: 76 }, (_, i) => 2015 - i)
const regionOptions = ['广东·广州', '广东·佛山', '广东·汕头', '广东·韶关', '广东·梅州', '广东·湛江', '广东·肇庆', '广东·清远', '广西·南宁', '湖南·长沙', '其他']
const identityOptions = ['学生', '稻农', '农技人员', '消费者', '其他']
const busy = ref(false)

/* 校验失败：卡片轻微摇头 + 出错字段抖动红框（克制，约 300ms） */
const shakeCard = (fieldSelectors = []) => {
  if (reduced) return
  if (panelEl.value) {
    gsap.fromTo(panelEl.value, { x: 0 }, { keyframes: [{ x: -6 }, { x: 5 }, { x: -3 }, { x: 0 }], duration: 0.3, ease: 'power1.inOut', clearProps: 'x' })
  }
  fieldSelectors.forEach((sel) => {
    const el = rootEl.value?.querySelector(sel)
    if (!el) return
    el.classList.remove('field-invalid')
    void el.offsetWidth
    el.classList.add('field-invalid')
    setTimeout(() => el.classList.remove('field-invalid'), 1400)
  })
}
const loginFieldSel = (which) => `.panel-form .field:nth-of-type(${which}) .el-input__wrapper`

const onLogin = async () => {
  if (!loginForm.username || !loginForm.password) { shakeCard([!loginForm.username && loginFieldSel(1), !loginForm.password && loginFieldSel(2)].filter(Boolean)); return ElMessage.warning('请输入用户名和密码') }
  busy.value = true
  try {
    const res = await login(loginForm)
    store.setLogin(res.token, res.user)
    if (res.mustChangePwd) {
      ElMessage.warning('当前仍在使用初始口令，请先修改密码')
      router.push('/personal?forcePassword=1')
      return
    }
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    router.push(redirect || (res.user.userType === 1 ? '/admin' : '/'))
  } catch (e) {
    shakeCard(); ElMessage.error(e?.message || '登录失败，请检查账号密码')
  } finally {
    busy.value = false
  }
}

const onRegister = async () => {
  if (!regForm.username || !regForm.password) { shakeCard(); return ElMessage.warning('请填写用户名和密码') }
  if (!/^(?=.*[A-Za-z])(?=.*\d).{8,64}$/.test(regForm.password)) {
    shakeCard()
    return ElMessage.warning('密码至少 8 位，且需包含字母和数字')
  }
  busy.value = true
  try {
    await register(regForm)
    ElMessage.success('注册成功，请登录')
    loginForm.username = regForm.username
    loginForm.password = regForm.password
    router.push('/login')
  } catch (e) {
    shakeCard(); ElMessage.error(e?.message || '注册失败，请稍后重试')
  } finally {
    busy.value = false
  }
}

/* 动态背景：金色光尘 + 指针三层视差，统一 rAF；切后台暂停，卸载清理 */
let bgRaf = 0
let bgRunning = false
const pointer = { tx: 0, ty: 0, x: 0, y: 0, tiltX: 0, tiltY: 0 }
let motes = []
let dustCtx = null
let dustW = 0
let dustH = 0

const buildMotes = () => {
  const n = dustW < 700 ? 26 : 52
  motes = Array.from({ length: n }, () => ({
    x: Math.random() * dustW,
    y: Math.random() * dustH,
    r: 0.9 + Math.random() * 1.6,
    vy: 2.5 + Math.random() * 6,
    sway: 14 + Math.random() * 26,
    ph: Math.random() * Math.PI * 2,
    tw: 0.6 + Math.random() * 1.4
  }))
}

const resizeDust = () => {
  const el = dustEl.value
  if (!el) return
  const dpr = Math.min(window.devicePixelRatio || 1, 1.6)
  dustW = el.clientWidth
  dustH = el.clientHeight
  el.width = Math.round(dustW * dpr)
  el.height = Math.round(dustH * dpr)
  dustCtx = el.getContext('2d')
  if (dustCtx) dustCtx.setTransform(dpr, 0, 0, dpr, 0, 0)
  buildMotes()
}

let lastT = 0
const bgLoop = (now) => {
  if (!bgRunning) return
  const dt = Math.min(0.05, (now - lastT) / 1000 || 0.016)
  lastT = now
  pointer.x += (pointer.tx - pointer.x) * 0.045
  pointer.y += (pointer.ty - pointer.y) * 0.045
  if (rootEl.value) {
    rootEl.value.style.setProperty('--px', pointer.x.toFixed(3))
    rootEl.value.style.setProperty('--py', pointer.y.toFixed(3))
    pointer.tiltY += (pointer.tx * 2 - pointer.tiltY) * 0.06
    pointer.tiltX += (-pointer.ty * 1.6 - pointer.tiltX) * 0.06
    rootEl.value.style.setProperty('--tilt-x', pointer.tiltX.toFixed(3) + 'deg')
    rootEl.value.style.setProperty('--tilt-y', pointer.tiltY.toFixed(3) + 'deg')
  }
  if (dustCtx) {
    dustCtx.clearRect(0, 0, dustW, dustH)
    const t = now / 1000
    for (const m of motes) {
      m.y -= m.vy * dt
      if (m.y < -6) { m.y = dustH + 6; m.x = Math.random() * dustW }
      const x = m.x + Math.sin(t * 0.5 + m.ph) * m.sway * 0.35 + pointer.x * -14
      const a = 0.03 + 0.22 * Math.pow(0.5 + 0.5 * Math.sin(t * m.tw + m.ph), 2)
      const g = dustCtx.createRadialGradient(x, m.y, 0, x, m.y, m.r * 4)
      g.addColorStop(0, `rgba(238, 220, 172, ${a})`)
      g.addColorStop(1, 'rgba(238, 220, 172, 0)')
      dustCtx.fillStyle = g
      dustCtx.beginPath()
      dustCtx.arc(x, m.y, m.r * 4, 0, Math.PI * 2)
      dustCtx.fill()
    }
  }
  bgRaf = requestAnimationFrame(bgLoop)
}

const startBg = () => {
  if (bgRunning || reduced) return
  bgRunning = true
  lastT = performance.now()
  bgRaf = requestAnimationFrame(bgLoop)
}
const stopBg = () => { bgRunning = false; cancelAnimationFrame(bgRaf) }

const onPointerMove = (e) => {
  pointer.tx = e.clientX / window.innerWidth - 0.5
  pointer.ty = e.clientY / window.innerHeight - 0.5
}
const onPointerLeave = () => { pointer.tx = 0; pointer.ty = 0 }
const onVisibility = () => { document.hidden ? stopBg() : startBg() }

onMounted(() => {
  if (reduced) return
  resizeDust()
  window.addEventListener('resize', resizeDust)
  document.addEventListener('visibilitychange', onVisibility)
  if (window.matchMedia('(pointer: fine)').matches) {
    window.addEventListener('pointermove', onPointerMove, { passive: true })
    document.addEventListener('pointerleave', onPointerLeave)
  }
  startBg()
})

onBeforeUnmount(() => {
  stopBg()
  window.removeEventListener('resize', resizeDust)
  window.removeEventListener('pointermove', onPointerMove)
  document.removeEventListener('pointerleave', onPointerLeave)
  document.removeEventListener('visibilitychange', onVisibility)
})

/* 入场：品牌与面板轻升，一次到位 */
onMounted(() => {
  if (reduced) return
  const tl = gsap.timeline({ defaults: { ease: 'expo.out' } })
  tl.fromTo('.auth-back', { autoAlpha: 0, y: -8 }, { autoAlpha: 1, y: 0, duration: 0.4 })
  tl.fromTo('.auth-brand > *:not(.brand-seal):not(.brand-ear)', { autoAlpha: 0, y: 16 }, { autoAlpha: 1, y: 0, duration: 0.55, stagger: 0.07 }, 0.05)
  tl.fromTo(panelEl.value, { autoAlpha: 0, y: 22 }, { autoAlpha: 1, y: 0, duration: 0.55, clearProps: 'transform' }, 0.1)
  tl.fromTo('.panel-tabs', { autoAlpha: 0, y: 12 },
    { autoAlpha: 1, y: 0, duration: 0.45, clearProps: 'transform' }, 0.18)
})

</script>

<style>
@import './auth-theme.css';
</style>

<style scoped>
.field-row { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; }
.field-row .field { margin-bottom: 0; }
@media (max-width: 560px) { .field-row { grid-template-columns: 1fr; } }
</style>
