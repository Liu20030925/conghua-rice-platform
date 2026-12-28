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

    <main class="auth-desk">
      <article class="plate">
        <span class="plate-spine">
          <strong class="spine-title">从化香米</strong>
          <span class="spine-en">CONGHUA RICE</span>
          <em class="spine-seal font-callig" aria-hidden="true">稻</em>
        </span>

        <div class="plate-body">
          <header class="plate-head">
            <span class="kicker mono">JOIN US</span>
            <h1 class="font-display">创建账号</h1>
            <p class="sub">注册后可答题攒积分、与稻香 AI 对话</p>
          </header>

          <el-form :model="form" @submit.prevent="onSubmit" class="frm">
            <label class="field">
              <span class="field-label mono">用户名</span>
              <el-input v-model="form.username" size="large" placeholder="3—50 位，登录时使用" />
            </label>
            <label class="field">
              <span class="field-label mono">昵称</span>
              <el-input v-model="form.nickname" size="large" placeholder="选填，显示在个人中心" />
            </label>
            <div class="field-row">
              <label class="field">
                <span class="field-label mono">性别</span>
                <el-radio-group v-model="form.gender" size="large">
                  <el-radio-button :value="0">保密</el-radio-button>
                  <el-radio-button :value="1">男</el-radio-button>
                  <el-radio-button :value="2">女</el-radio-button>
                </el-radio-group>
              </label>
              <label class="field">
                <span class="field-label mono">出生年份</span>
                <el-select v-model="form.birthYear" size="large" clearable placeholder="选填" style="width:100%">
                  <el-option v-for="y in yearOptions" :key="y" :label="y + ' 年'" :value="y" />
                </el-select>
              </label>
            </div>
            <div class="field-row">
              <label class="field">
                <span class="field-label mono">所在地区</span>
                <el-select v-model="form.region" size="large" filterable allow-create clearable placeholder="如 广东·广州" style="width:100%">
                  <el-option v-for="r in regionOptions" :key="r" :label="r" :value="r" />
                </el-select>
              </label>
              <label class="field">
                <span class="field-label mono">身份</span>
                <el-select v-model="form.identity" size="large" clearable placeholder="选填" style="width:100%">
                  <el-option v-for="i in identityOptions" :key="i" :label="i" :value="i" />
                </el-select>
              </label>
            </div>
            <label class="field">
              <span class="field-label mono">一句话简介</span>
              <el-input v-model="form.bio" size="large" maxlength="200" show-word-limit placeholder="选填，如：想种好自家两亩稻" />
            </label>
            <label class="field">
              <span class="field-label mono">密码</span>
              <el-input v-model="form.password" type="password" size="large" placeholder="至少 8 位，含字母和数字"
                show-password @keyup.enter="onSubmit" />
            </label>
            <el-button class="submit" size="large" @click="onSubmit">注册</el-button>
            <div class="plate-foot">
              <span>已有账号？<router-link to="/login">直接登录 →</router-link></span>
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
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus/es/components/message/index'
import { register } from '../api'

const router = useRouter()
const form = reactive({ username: '', nickname: '', password: '', gender: 0, birthYear: null, region: '', identity: '', bio: '' })
const yearOptions = Array.from({ length: 76 }, (_, i) => 2015 - i)
const regionOptions = ['广东·广州', '广东·佛山', '广东·汕头', '广东·韶关', '广东·梅州', '广东·湛江', '广东·肇庆', '广东·清远', '广西·南宁', '湖南·长沙', '其他']
const identityOptions = ['学生', '稻农', '农技人员', '消费者', '其他']

const onSubmit = async () => {
  if (!form.username || !form.password) return ElMessage.warning('请填写用户名和密码')
  if (!/^(?=.*[A-Za-z])(?=.*\d).{8,64}$/.test(form.password)) return ElMessage.warning('密码至少 8 位，且需包含字母和数字')
  await register(form)
  ElMessage.success('注册成功，请登录')
  router.push('/login')
}
</script>

<style>
@import './auth-theme.css';
</style>

<style scoped>
.field-row { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.field-row .field { margin-bottom: 0; }
@media (max-width: 640px) { .field-row { grid-template-columns: 1fr; } }
</style>
