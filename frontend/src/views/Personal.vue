<template>
  <div class="page-container personal-page paper-page" v-fit>
    <ChapterRail no="06" title="归仓" />
    <SceneBackdrop variant="barn" />

    <PageBar kicker="PERSONAL ARCHIVE · 个人主页" title="我的田野档案" mark="我"
      :note="isAdmin ? '管理员巡检：可验证答题等功能，但不计积分、不进排行榜与统计。' : '积分来自答题闯关；问答内容由 AI 依据知识库生成，学习建议仅供复习参考。'"
      v-gather="{ dir: 'down', fx: 'fly' }">
      <template #desc>账号资料、答题积累与每一次提问，都收在这份持续更新的个人记录里。</template>
      <template #tools><button type="button" class="paper-tool" @click="moreOpen = true">学习数据 <span aria-hidden="true">↗</span></button></template>
    </PageBar>

    <PersonalIdentityHero ref="heroRef" :user="user" :is-admin="isAdmin" :total="total"
      :total-answered="profile?.totalAnswered ?? 0" :before-avatar="beforeAvatar" :upload-avatar="uploadAvatar"
      @edit-nickname="openNickname" @change-password="pwdDialog = true" @open-flashcards="openFlashcards" />

    <PersonalArchiveSheets :user="user" :is-admin="isAdmin" :gender-text="genderText" :history="history"
      :total="total" v-model:page-num="pageNum" :page-size="pageSize" @edit-nickname="openNickname"
      @change-password="pwdDialog = true" @edit-profile="openProfile" @page-change="loadHistory" />

    <!-- 掌握度 / 周报 / 词云 / 学习画像收进同一纸本抽屉，首屏一屏读完档案 -->
    <PersonalLearningDrawer v-model="moreOpen" :is-admin="isAdmin" :profile="profile"
      :profile-loading="profileLoading" :mastery="mastery" :mastery-loading="masteryLoading"
      :weekly="weekly" :weekly-loading="weeklyLoading" :cloud-data="cloudData" :cloud-loading="cloudLoading" />

    <!-- 记忆闪卡复习 -->
    <el-dialog append-to-body v-model="fcDialog" title="记忆闪卡 · 切换复习" width="440px" @closed="resetFlashcards">
      <div v-if="fcList.length === 0" class="fc-empty"><p>今天的卡片已复习完毕，明天再来巩固。</p></div>
      <template v-else>
        <div class="fc-progress">{{ fcIdx + 1 }} / {{ fcList.length }}<span v-if="fcForgottenCount" class="fc-fc-hint">（含 {{ fcForgottenCount }} 张之前没记住的）</span></div>
        <div class="fc-stage" role="button" tabindex="0" aria-label="翻转记忆卡片" @click="fcFlipped = !fcFlipped" @keydown.enter.prevent="fcFlipped = !fcFlipped" @keydown.space.prevent="fcFlipped = !fcFlipped">
          <div class="fc-flip" :class="{ flipped: fcFlipped }">
            <div class="fc-face front"><span class="fc-tag">{{ currentCard?.tag }}</span><p class="fc-question">{{ currentCard?.front }}</p><span class="fc-tip">点击卡片看答案</span></div>
            <div class="fc-face back"><p class="fc-answer">{{ currentCard?.back }}</p></div>
          </div>
        </div>
        <div class="fc-actions" v-if="fcFlipped"><button class="fc-btn forgot" @click="reviewCard(false)">没记住（明天再来）</button><button class="fc-btn got" @click="reviewCard(true)">记住了</button></div>
      </template>
      <template #footer><el-button @click="fcDialog = false">关闭</el-button></template>
    </el-dialog>

    <el-dialog append-to-body v-model="nicknameDialog" title="修改昵称" width="360px">
      <el-input v-model="nicknameInput" maxlength="50" show-word-limit placeholder="请输入新昵称" />
      <template #footer><el-button @click="nicknameDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveNickname">保存</el-button></template>
    </el-dialog>

    <el-dialog append-to-body v-model="profileDialog" title="编辑资料" width="460px">
      <el-form label-width="76px">
        <el-form-item label="性别">
          <el-radio-group v-model="profileForm.gender">
            <el-radio-button :value="0">保密</el-radio-button>
            <el-radio-button :value="1">男</el-radio-button>
            <el-radio-button :value="2">女</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="出生年份">
          <el-select v-model="profileForm.birthYear" clearable placeholder="未填" style="width:100%">
            <el-option v-for="y in yearOptions" :key="y" :label="y + ' 年'" :value="y" />
          </el-select>
        </el-form-item>
        <el-form-item label="所在地区">
          <el-select v-model="profileForm.region" filterable allow-create clearable placeholder="如 广东·广州" style="width:100%">
            <el-option v-for="r in regionOptions" :key="r" :label="r" :value="r" />
          </el-select>
        </el-form-item>
        <el-form-item label="身份">
          <el-select v-model="profileForm.identity" clearable placeholder="未填" style="width:100%">
            <el-option v-for="i in identityOptions" :key="i" :label="i" :value="i" />
          </el-select>
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="profileForm.bio" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="一句话介绍自己" />
        </el-form-item>
      </el-form>
      <template #footer><el-button @click="profileDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveProfile">保存</el-button></template>
    </el-dialog>

    <el-dialog append-to-body v-model="pwdDialog" title="修改密码" width="400px" @closed="resetPwd">
      <el-form label-width="80px">
        <el-form-item label="原密码"><el-input v-model="pwd.old" type="password" show-password placeholder="请输入原密码" /></el-form-item>
        <el-form-item label="新密码"><el-input v-model="pwd.new1" type="password" show-password placeholder="至少 8 位，含字母和数字" /></el-form-item>
        <el-form-item label="确认新密码"><el-input v-model="pwd.new2" type="password" show-password placeholder="再次输入新密码" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="pwdDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="savePassword">确认修改</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import gsap from 'gsap'
import { ElMessage } from 'element-plus/es/components/message/index'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { qaHistory, getInfo, updateProfile, changePassword, fileUpload, logout, learningProfile,
  weeklyReport, wordcloudData, flashcards, flashcardReview, smartMastery } from '../api'
import SceneBackdrop from '../components/SceneBackdrop.vue'
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'
import PersonalIdentityHero from '../components/PersonalIdentityHero.vue'
import PersonalArchiveSheets from '../components/PersonalArchiveSheets.vue'
import PersonalLearningDrawer from '../components/PersonalLearningDrawer.vue'

const moreOpen = ref(false)
/* 数字滚动：积分/问答/答题三处从 0 滚到目标值（归仓·收获的仪式感） */
const heroRef = ref(null)
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const counted = { points: false, qa: false, answered: false }
const animateCount = (el, target) => {
  if (!el) return
  if (reduced || !Number.isFinite(target) || target <= 0) { el.textContent = target ?? '0'; return }
  const o = { n: 0 }
  gsap.to(o, { n: target, duration: 1.4, ease: 'expo.out', onUpdate: () => { el.textContent = Math.round(o.n) } })
}
const maybeCount = () => {
  nextTick(() => {
    if (!counted.points && !isAdmin.value) { animateCount(heroRef.value?.statPoints, user.value?.points ?? 0); counted.points = true }
    if (!counted.qa && total.value > 0) { animateCount(heroRef.value?.statQa, total.value); counted.qa = true }
    if (!counted.answered && profile.value?.totalAnswered > 0) { animateCount(heroRef.value?.statAnswered, profile.value.totalAnswered); counted.answered = true }
  })
}
const store = useUserStore()
const router = useRouter()
const route = useRoute()
const user = computed(() => store.user)
const isAdmin = computed(() => user.value?.userType === 1)
const history = ref([])
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const saving = ref(false)

const profile = ref(null)
const profileLoading = ref(true)
watch([() => user.value?.points, total, () => profile.value?.totalAnswered], maybeCount, { flush: 'post' })
const loadProfile = async () => {
  profileLoading.value = true
  try { profile.value = await learningProfile() } catch { /* 请求层已提示 */ }
  profileLoading.value = false
}

const weekly = ref({})
const weeklyLoading = ref(true)
const mastery = ref({ total: 0, dueToday: 0, items: [] })
const masteryLoading = ref(true)
const loadMastery = async () => {
  masteryLoading.value = true
  try { mastery.value = await smartMastery() } catch { /* 请求层已提示 */ }
  masteryLoading.value = false
}
const loadWeekly = async () => {
  weeklyLoading.value = true
  try { weekly.value = await weeklyReport() } catch { /* 请求层已提示 */ }
  weeklyLoading.value = false
}

const cloudData = ref([])
const cloudLoading = ref(true)
const loadCloud = async () => {
  cloudLoading.value = true
  try { cloudData.value = await wordcloudData() } catch { /* 请求层已提示 */ }
  cloudLoading.value = false
}

const fcDialog = ref(false)
const fcList = ref([])
const fcIdx = ref(0)
const fcFlipped = ref(false)
const currentCard = computed(() => fcList.value[fcIdx.value] || null)
const fcForgottenCount = computed(() => fcList.value.filter(card => card.forgotten).length)
const openFlashcards = async () => {
  try { fcList.value = await flashcards() } catch { fcList.value = [] }
  fcIdx.value = 0
  fcFlipped.value = false
  fcDialog.value = true
}
const reviewCard = async (remembered) => {
  const card = currentCard.value
  if (card) flashcardReview(card.questionId, remembered).catch(() => {})
  fcFlipped.value = false
  if (fcIdx.value < fcList.value.length - 1) fcIdx.value++
  else { fcList.value = []; ElMessage.success('今日复习完成，知识点记得更牢了！') }
}
const resetFlashcards = () => { fcIdx.value = 0; fcFlipped.value = false }

const nicknameDialog = ref(false)
const nicknameInput = ref('')
const pwdDialog = ref(false)
const pwd = reactive({ old: '', new1: '', new2: '' })
const loadHistory = async () => {
  const res = await qaHistory({ pageNum: pageNum.value, pageSize })
  history.value = res.records
  total.value = res.total
}
const syncUser = (value) => {
  store.user = value
  localStorage.setItem('user', JSON.stringify(value))
}

const beforeAvatar = (file) => {
  const ok = ['image/jpeg', 'image/png', 'image/webp'].includes(file.type)
  if (!ok) { ElMessage.error('仅支持 jpg、png、webp 图片'); return false }
  if (file.size > 5 * 1024 * 1024) { ElMessage.error('图片不能超过 5MB'); return false }
  return true
}
const uploadAvatar = async ({ file }) => {
  saving.value = true
  try {
    const { url } = await fileUpload(file, 'avatar')
    const value = await updateProfile({ avatar: url })
    syncUser(value)
    ElMessage.success('头像已更新')
  } catch { /* 请求层已提示 */ }
  saving.value = false
}

const openNickname = () => { nicknameInput.value = user.value?.nickname || ''; nicknameDialog.value = true }

/* ---- 扩展资料：性别 / 出生年 / 地区 / 身份 / 简介 ---- */
const profileDialog = ref(false)
const profileForm = reactive({ gender: 0, birthYear: null, region: '', identity: '', bio: '' })
const yearOptions = Array.from({ length: 76 }, (_, i) => 2015 - i)
const regionOptions = ['广东·广州', '广东·佛山', '广东·汕头', '广东·韶关', '广东·梅州', '广东·湛江', '广东·肇庆', '广东·清远', '广西·南宁', '湖南·长沙', '其他']
const identityOptions = ['学生', '稻农', '农技人员', '消费者', '其他']
const genderText = computed(() => ({ 1: '男', 2: '女' }[user.value?.gender] || '保密'))
const openProfile = () => {
  profileForm.gender = user.value?.gender ?? 0
  profileForm.birthYear = user.value?.birthYear ?? null
  profileForm.region = user.value?.region || ''
  profileForm.identity = user.value?.identity || ''
  profileForm.bio = user.value?.bio || ''
  profileDialog.value = true
}
const saveProfile = async () => {
  saving.value = true
  try {
    const value = await updateProfile({
      gender: profileForm.gender,
      birthYear: profileForm.birthYear ?? 0,
      region: profileForm.region || '',
      identity: profileForm.identity || '',
      bio: profileForm.bio || ''
    })
    syncUser(value)
    ElMessage.success('资料已更新')
    profileDialog.value = false
  } catch { /* 请求层已提示 */ }
  saving.value = false
}
const saveNickname = async () => {
  if (!nicknameInput.value.trim()) return ElMessage.warning('昵称不能为空')
  saving.value = true
  try {
    const value = await updateProfile({ nickname: nicknameInput.value.trim() })
    syncUser(value)
    ElMessage.success('昵称已更新')
    nicknameDialog.value = false
  } catch { /* 请求层已提示 */ }
  saving.value = false
}

const resetPwd = () => { pwd.old = ''; pwd.new1 = ''; pwd.new2 = '' }
const savePassword = async () => {
  if (!pwd.old || !pwd.new1 || !pwd.new2) return ElMessage.warning('请填写完整')
  if (!/^(?=.*[A-Za-z])(?=.*\d).{8,64}$/.test(pwd.new1)) return ElMessage.warning('新密码至少 8 位，且需包含字母和数字')
  if (pwd.new1 !== pwd.new2) return ElMessage.warning('两次输入的新密码不一致')
  saving.value = true
  try {
    await changePassword({ oldPassword: pwd.old, newPassword: pwd.new1 })
    pwdDialog.value = false
    ElMessage.success('密码已修改，请重新登录')
    try { await logout() } catch { /* 本地登录态始终清理 */ }
    store.logout()
    router.push('/login')
  } catch { /* 请求层已提示 */ }
  saving.value = false
}

onMounted(async () => {
  if (route.query.forcePassword) {
    ElMessage.warning('当前仍是初始口令，请先修改密码')
    pwdDialog.value = true
  }
  try { syncUser(await getInfo()) } catch { /* 请求层已提示 */ }
  loadHistory()
  loadProfile()
  loadWeekly()
  loadCloud()
  loadMastery()
  maybeCount()
})
</script>

<style scoped>
.personal-page { --field-accent: var(--gold-ink); }
.paper-page { padding-bottom: 20px; }

/* ---------- 闪卡与弹窗 ---------- */
.fc-empty { padding: 28px 0; color: var(--muted); text-align: center; }
.fc-progress { margin-bottom: 12px; color: var(--muted); font-family: var(--mono); font-size: 11px; text-align: center; }
.fc-fc-hint { color: var(--cinnabar-deep); }
.fc-stage { cursor: pointer; }
.fc-flip { position: relative; height: 220px; }
.fc-face {
  position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 12px; padding: 24px; border: 1px solid var(--line-strong);
  transition: opacity 200ms var(--ease-out), transform 200ms var(--ease-out);
}
.fc-face.front { background: var(--green-deep); color: var(--paper-warm); }
.fc-face.back { background: var(--paper); color: var(--ink); opacity: 0; transform: translateY(4px); pointer-events: none; }
.fc-flip.flipped .fc-face.front { opacity: 0; transform: translateY(-4px); pointer-events: none; }
.fc-flip.flipped .fc-face.back { opacity: 1; transform: none; pointer-events: auto; }
.fc-tag { padding: 2px 10px; border: 1px solid rgba(250, 246, 234, .35); font-size: 10px; }
.fc-question { margin: 0; font-family: var(--serif); font-size: 16px; line-height: 1.8; text-align: center; }
.fc-tip { color: rgba(250, 246, 234, .65); font-size: 10px; }
.fc-answer { max-height: 100%; margin: 0; overflow-y: auto; font-size: 13px; line-height: 1.9; white-space: pre-wrap; }
.fc-actions { display: flex; gap: 10px; margin-top: 16px; }
.fc-btn { flex: 1; min-height: 44px; border: 1px solid var(--line-strong); cursor: pointer; }
.fc-btn.forgot { background: var(--paper); color: var(--cinnabar-deep); }
.fc-btn.got { background: var(--green-deep); color: var(--paper-warm); }

@media (prefers-reduced-motion: reduce) {
  .fc-flip { transition: none; }
}

/* ===== 归仓档案（重设计追加）：闪卡如仓签 ===== */
.fc-face{box-shadow:inset 0 0 0 6px transparent,inset 0 0 0 7px rgba(143,106,44,.45)}
.fc-face.front{background:linear-gradient(160deg,var(--green-deep),#26382a)}
.fc-tag{border-color:rgba(253,250,241,.75);color:var(--paper-warm);font-size:11px}
.fc-tip{color:rgba(253,250,241,.92);font-size:11.5px}
.fc-face.back{background:repeating-linear-gradient(180deg,transparent 0 27px,rgba(52,71,79,.1) 27px 28px),var(--paper-warm)}
.fc-progress{color:var(--ink-3);font-size:12px}
.fc-stage:focus-visible{outline:2px solid var(--cinnabar);outline-offset:3px}
.fc-btn{font-size:14px;font-weight:600}
.fc-btn:focus-visible{outline:2px solid var(--cinnabar);outline-offset:2px}
@media (prefers-reduced-motion:reduce){.fc-face{transition:none}}


/* ===== 归仓 3D：记忆闪卡如仓签翻面，进度金线如稻谷入仓 ===== */
.fc-stage{perspective:1200px}
.fc-flip{transform-style:preserve-3d;transition:transform .72s cubic-bezier(.2,.7,.25,1.08)}
.fc-flip.flipped{transform:rotateY(180deg)}
.fc-face{backface-visibility:hidden;-webkit-backface-visibility:hidden;overflow:hidden;
  box-shadow:0 24px 38px -22px rgba(33,31,25,.65),inset 0 0 0 6px transparent,inset 0 0 0 7px rgba(208,165,95,.55)}
.fc-face.front{
  background-image:
    radial-gradient(circle at 82% 12%,rgba(240,220,176,.34),transparent 42%),
    radial-gradient(rgba(240,220,176,.16) 1px,transparent 1.7px),
    linear-gradient(160deg,var(--green-deep),#22331f);
  background-size:auto,16px 16px,auto;
  opacity:1;transform:none;pointer-events:auto}
.fc-face.back{transform:rotateY(180deg);opacity:1;pointer-events:none}
.fc-flip.flipped .fc-face.front{opacity:1;transform:none;pointer-events:none}
.fc-flip.flipped .fc-face.back{opacity:1;transform:rotateY(180deg);pointer-events:auto}
/* 翻面时一道稻金光扫过仓签 */
.fc-face::after{content:"";position:absolute;inset:0;pointer-events:none;
  background:linear-gradient(105deg,transparent 32%,rgba(240,220,176,.4) 50%,transparent 68%);
  transform:translateX(-130%)}
.fc-flip.flipped .fc-face.back::after{animation:bin-shine .85s var(--ease-out) .18s both}
@keyframes bin-shine{to{transform:translateX(130%)}}
.fc-tag{box-shadow:0 0 0 1px rgba(240,220,176,.35),0 6px 14px -8px rgba(0,0,0,.7)}
.fc-question{text-shadow:0 2px 10px rgba(0,0,0,.4)}
/* 进度：金色稻流沿仓槽流动 */
.fc-progress{position:relative;padding-bottom:10px}
.fc-progress::after{content:"";position:absolute;left:8%;right:8%;bottom:0;height:3px;border-radius:2px;
  background:repeating-linear-gradient(90deg,#d0a55f 0 10px,#f0dcb0 10px 16px,var(--green-deep) 16px 22px);
  background-size:44px 100%;animation:grain-in 1.6s linear infinite;box-shadow:0 1px 5px rgba(208,165,95,.55)}
@keyframes grain-in{to{background-position:44px 0}}
.fc-btn{transition:transform .22s var(--ease-out),box-shadow .22s}
.fc-btn:hover{transform:translateY(-2px);box-shadow:0 14px 22px -14px rgba(33,31,25,.65)}
.fc-btn:active{transform:translateY(0)}
@media (prefers-reduced-motion:reduce){
  .fc-flip{transition:none}
  .fc-face::after{display:none}
  .fc-progress::after{animation:none}
  .fc-btn{transition:none}
  .fc-btn:hover{transform:none}
}

</style>
