<template>
  <div class="auth">

    <div class="auth-topper">
      <router-link class="auth-back" to="/">
        <span class="back-arrow" aria-hidden="true">←</span>
        <span class="back-label">返回首页</span>
        <span class="back-en" aria-hidden="true">归</span>
      </router-link>
      <span class="auth-coord mono">23.4°N / 113.6°E · 从化</span>
    </div>

    <!-- 一张立起来的册页：书脊窄边 + 纸内页 -->
    <main class="auth-desk">
      <article class="plate">
        <span class="plate-spine">
          <strong class="spine-title">从化香米</strong>
          <span class="spine-en">CONGHUA RICE</span>
          <em class="spine-seal font-callig" aria-hidden="true">稻</em>
        </span>

        <div class="plate-body">
          <header class="plate-head">
            <span class="kicker mono">WELCOME BACK</span>
            <h1 class="font-display">欢迎回来</h1>
            <p class="sub">登录后继续你的稻香之旅</p>
          </header>

          <el-form :model="form" @submit.prevent="onSubmit" class="frm">
            <label class="field">
              <span class="field-label mono">用户名</span>
              <el-input v-model="form.username" size="large" placeholder="请输入用户名" />
            </label>
            <label class="field">
              <span class="field-label mono">密码</span>
              <el-input v-model="form.password" type="password" size="large" placeholder="请输入密码"
                show-password @keyup.enter="onSubmit" />
            </label>
            <el-button class="submit" size="large" @click="onSubmit">登录</el-button>
            <p class="plate-note">账号由管理员开通；若仍在用初始口令，登录后会提示先改密码。</p>
            <div class="plate-foot">
              <span>还没有账号？<router-link to="/register">立即注册 →</router-link></span>
              <span class="mono">卷 01 · 稻作档案</span>
            </div>
          </el-form>
        </div>
      </article>
    </main>

    <p class="auth-folio mono">知农事 / 识好米 / 善其烹 —— 北回归线穿境而过</p>
  </div>
</template>

<script setup>
import { reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus/es/components/message/index'
import { login } from '../api'
import { useUserStore } from '../store/user'

const router = useRouter()
const route = useRoute()
const store = useUserStore()
const form = reactive({ username: '', password: '' })

const onSubmit = async () => {
  if (!form.username || !form.password) return ElMessage.warning('请输入用户名和密码')
  const res = await login(form)
  store.setLogin(res.token, res.user)
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
  if (res.mustChangePwd) {
    ElMessage.warning('当前仍在使用初始口令，请先修改密码')
    router.push({ path: '/personal', query: { forcePassword: 1 } })
    return
  }
  ElMessage.success('登录成功')
  router.push(redirect || (res.user.userType === 1 ? '/admin' : '/'))
}
</script>

<style>
@import './auth-theme.css';
</style>
