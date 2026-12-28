<template>
  <div class="auth auth-night">
    <RiceScene />

    <button class="auth-back" type="button" @click="router.push('/')">
      <span class="back-arrow" aria-hidden="true">←</span>
      <span class="back-label">返回首页</span>
    </button>
    <span class="auth-coord mono">23.4°N / 113.6°E · 从化</span>

    <!-- 居中单面板：RiceScene 暗色米粒背景 + 一块玻璃卡片 -->
    <main ref="panelEl" class="auth-panel">
      <div class="panel-tabs" role="tablist" aria-label="登录注册切换">
        <button type="button" role="tab" :aria-selected="mode === 'login'"
          :class="{ on: mode === 'login' }" @click="router.push('/login')">登录</button>
        <button type="button" role="tab" :aria-selected="mode === 'register'"
          :class="{ on: mode === 'register' }" @click="router.push('/register')">注册</button>
      </div>

      <!-- 登录 -->
      <div ref="loginPanel" v-show="mode === 'login'" class="panel-form" :inert="mode !== 'login'">
        <header class="panel-head">
          <span class="kicker mono">WELCOME BACK</span>
          <h1 class="font-display">欢迎回来</h1>
          <p class="sub">登录后继续你的稻香之旅</p>
        </header>

        <el-form :model="loginForm" @submit.prevent="onLogin" class="frm">
          <label class="field">
            <span class="field-label mono"><i class="f-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="4"/><path d="M4 21c1.5-4 5-6 8-6s6.5 2 8 6"/></svg></i>用户名</span>
            <el-input v-model="loginForm.username" size="default" placeholder="请输入用户名" />
          </label>
          <label class="field">
            <span class="field-label mono"><i class="f-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="5" y="10" width="14" height="10" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/></svg></i>密码</span>
            <el-input v-model="loginForm.password" type="password" size="default" placeholder="请输入密码"
              show-password @keyup.enter="onLogin" />
          </label>
          <el-button class="submit" size="default" :loading="busy" @click="onLogin">登录</el-button>
          <p class="panel-note">账号由管理员开通；若仍用初始口令，登录后会提示先改密码。</p>
          <div class="panel-foot">
            <span>还没有账号？<router-link to="/register">立即注册 →</router-link></span>
            <span class="mono">卷 01 · 稻作档案</span>
          </div>
        </el-form>
      </div>

      <!-- 注册 -->
      <div ref="registerPanel" v-show="mode === 'register'" class="panel-form" :inert="mode !== 'register'">
        <header class="panel-head">
          <span class="kicker mono">JOIN US</span>
          <h2 class="font-display">创建账号</h2>
          <p class="sub">注册后可答题攒积分、与稻香 AI 对话</p>
        </header>

        <el-form :model="regForm" @submit.prevent="onRegister" class="frm">
          <label class="field">
            <span class="field-label mono"><i class="f-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="4"/><path d="M4 21c1.5-4 5-6 8-6s6.5 2 8 6"/></svg></i>用户名</span>
            <el-input v-model="regForm.username" size="default" placeholder="3—50 位，登录时使用" />
          </label>
          <label class="field">
            <span class="field-label mono"><i class="f-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M4 4h7l9 9-7 7-9-9z"/><circle cx="8.5" cy="8.5" r="1.5"/></svg></i>昵称</span>
            <el-input v-model="regForm.nickname" size="default" placeholder="选填，显示在个人中心" />
          </label>
          <div class="field-row">
            <label class="field">
              <span class="field-label mono"><i class="f-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><circle cx="10" cy="10" r="5"/><path d="M14 14l6 6M17 14h3v3"/></svg></i>性别</span>
              <el-radio-group v-model="regForm.gender" size="default">
                <el-radio-button :value="0">保密</el-radio-button>
                <el-radio-button :value="1">男</el-radio-button>
                <el-radio-button :value="2">女</el-radio-button>
              </el-radio-group>
            </label>
            <label class="field">
              <span class="field-label mono"><i class="f-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="4" y="5" width="16" height="16" rx="2"/><path d="M4 10h16M9 3v4M15 3v4"/></svg></i>出生年份</span>
              <el-select v-model="regForm.birthYear" size="default" clearable placeholder="选填" style="width:100%">
                <el-option v-for="y in yearOptions" :key="y" :label="y + ' 年'" :value="y" />
              </el-select>
            </label>
          </div>
          <div class="field-row">
            <label class="field">
              <span class="field-label mono"><i class="f-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M12 21s7-6.1 7-11a7 7 0 1 0-14 0c0 4.9 7 11 7 11z"/><circle cx="12" cy="10" r="2.5"/></svg></i>所在地区</span>
              <el-select v-model="regForm.region" size="default" filterable allow-create clearable placeholder="如 广东·广州" style="width:100%">
                <el-option v-for="r in regionOptions" :key="r" :label="r" :value="r" />
              </el-select>
            </label>
            <label class="field">
              <span class="field-label mono"><i class="f-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="5" y="4" width="14" height="16" rx="2"/><path d="M9 9h6M9 13h6M9 17h3"/></svg></i>身份</span>
              <el-select v-model="regForm.identity" size="default" clearable placeholder="选填" style="width:100%">
                <el-option v-for="i in identityOptions" :key="i" :label="i" :value="i" />
              </el-select>
            </label>
          </div>
          <label class="field">
            <span class="field-label mono"><i class="f-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M4 20l1-4L16 5l3 3L8 19z"/><path d="M14 7l3 3"/></svg></i>一句话简介</span>
            <el-input v-model="regForm.bio" size="default" maxlength="200" show-word-limit placeholder="选填，如：想种好自家两亩稻" />
          </label>
          <label class="field">
            <span class="field-label mono"><i class="f-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="5" y="10" width="14" height="10" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/></svg></i>密码</span>
            <el-input v-model="regForm.password" type="password" size="default" placeholder="至少 8 位，含字母和数字"
              show-password @keyup.enter="onRegister" />
          </label>
          <el-button class="submit" size="default" :loading="busy" @click="onRegister">注册</el-button>
          <div class="panel-foot">
            <span>已有账号？<router-link to="/login">直接登录 →</router-link></span>
            <span class="mono">卷 01 · 稻作档案</span>
          </div>
        </el-form>
      </div>
    </main>

    <p class="auth-folio mono">知农事 / 识好米 / 善其烹 —— 北回归线穿境而过</p>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import gsap from 'gsap'
import { ElMessage } from 'element-plus/es/components/message/index'
import { login, register } from '../api'
import { useUserStore } from '../store/user'
import RiceScene from '../components/RiceScene.vue'

const router = useRouter()
const route = useRoute()
const store = useUserStore()

const mode = ref(route.path === '/register' ? 'register' : 'login')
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

const onLogin = async () => {
  if (!loginForm.username || !loginForm.password) return ElMessage.warning('请输入用户名和密码')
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
    ElMessage.error(e?.message || '登录失败，请检查账号密码')
  } finally {
    busy.value = false
  }
}

const onRegister = async () => {
  if (!regForm.username || !regForm.password) return ElMessage.warning('请填写用户名和密码')
  if (!/^(?=.*[A-Za-z])(?=.*\d).{8,64}$/.test(regForm.password)) {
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
    ElMessage.error(e?.message || '注册失败，请稍后重试')
  } finally {
    busy.value = false
  }
}

/* 入场：卡片浮起 + 字段依次浮现 */
onMounted(() => {
  if (reduced) return
  const tl = gsap.timeline({ defaults: { ease: 'expo.out' } })
  tl.fromTo('.auth-back, .auth-coord', { autoAlpha: 0, y: -10 }, { autoAlpha: 1, y: 0, duration: 0.5, stagger: 0.06 })
  tl.fromTo(panelEl.value, { autoAlpha: 0 }, { autoAlpha: 1, duration: 0.6 }, 0.1)
  tl.fromTo('.panel-tabs', { autoAlpha: 0, y: -8 }, { autoAlpha: 1, y: 0, duration: 0.4 }, 0.4)
  tl.fromTo('.panel-head, .field', { autoAlpha: 0, y: 12 }, { autoAlpha: 1, y: 0, duration: 0.45, stagger: 0.04 }, 0.5)
  tl.fromTo('.submit, .panel-foot', { autoAlpha: 0, y: 8 }, { autoAlpha: 1, y: 0, duration: 0.4 }, 0.8)
})

/* 登录 ↔ 注册：交叉滑入 */
watch(mode, (m) => {
  if (reduced) return
  nextTick(() => {
    const el = m === 'login' ? loginPanel.value : registerPanel.value
    if (el) gsap.fromTo(el, { autoAlpha: 0, x: m === 'login' ? -28 : 28 }, { autoAlpha: 1, x: 0, duration: 0.42, ease: 'expo.out' })
  })
})
</script>

<style>
@import './auth-theme.css';
</style>

<style scoped>
.field-row { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.field-row .field { margin-bottom: 0; }
.f-ico { display: inline-block; width: 12px; height: 12px; margin-right: 6px; vertical-align: -1.5px; color: #d0a55f; }
.f-ico svg { width: 100%; height: 100%; fill: none; stroke: currentColor; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }
@media (max-width: 640px) { .field-row { grid-template-columns: 1fr; } }
</style>
