<template>
  <div class="page-container contribute-page paper-page">
    <ChapterRail no="05" title="记田" />
    <SceneBackdrop variant="dusk" />

    <PageBar kicker="FIELD NOTES · 稻香投稿" title="写一封寄给稻田的信" mark="投"
      :note="isAdmin ? '管理员巡检：管理员账号不参与投稿，官方内容请直接在「文章管理」中发布，本页只作功能形态演示' : '投稿通过审核后会发布到「田野档案」，并自动进入 AI 知识库。'"
      v-gather="{ dir: 'left', fx: 'fly' }">
      <template #desc>种植经验、时令观察、稻食技艺——把你在田间与餐桌边的真实记录，写进这封信里。</template>
      <template #tools>
        <button type="button" class="paper-tool" @click="moreOpen = true">我的投稿 <b>{{ mineTotal }}</b> <span aria-hidden="true">↗</span></button>
      </template>
    </PageBar>

    <!-- 寄信进度：稻穗抽穗 -->
    <div class="growth-strip" v-gather="{ dir: 'up', fx: 'fly', delay: 40 }">
      <div class="growth-ear" aria-hidden="true">
        <i class="growth-stem"></i>
        <i v-for="n in 7" :key="n" class="growth-grain" :class="{ ripe: grainRipe(n), left: n % 2 }"
          :style="{ bottom: `${1 + n * 4}px` }"></i>
      </div>
      <div class="growth-copy">
        <p><b>{{ growthText }}</b><span class="mono">本稿完成度 {{ completion }}%</span></p>
        <div class="growth-meter" aria-hidden="true"><i :style="{ width: `${completion}%` }"></i></div>
        <ul class="growth-checks">
          <li :class="{ done: !!form.title.trim() }">抬头·标题</li>
          <li :class="{ done: !!form.categoryId }">邮票·栏目</li>
          <li :class="{ done: !!form.content.trim() }">正文·{{ form.content.length }} 字</li>
          <li class="optional" :class="{ done: !!form.summary.trim() }">附言·摘要（选填）</li>
        </ul>
      </div>
      <button type="button" class="mine-summary" @click="moreOpen = true">
        <span><small class="mono">MY SUBMISSIONS</small><strong>我的投稿</strong></span>
        <b class="font-display">{{ mineTotal }}</b><i aria-hidden="true">↗</i>
      </button>
    </div>

    <!-- 信笺 -->
    <section class="letter" :class="{ 'is-sealed': sealed }" v-gather="{ dir: 'up', fx: 'fly', delay: 90 }">
      <header class="letter-head">
        <div class="letter-head-main">
          <p class="paper-kicker">致 · 从化香米田野档案</p>
          <h2 class="font-callig">见字如面，稻香安好</h2>
        </div>
        <span class="draft-state mono"><i aria-hidden="true"></i>{{ submitting ? '正在寄出…' : '草稿编辑中' }}</span>
        <figure class="polaroid" aria-hidden="true">
          <img src="/images/banner-dawn.webp" alt="" loading="lazy">
          <figcaption>流溪河畔 · 晚造稻田</figcaption>
        </figure>
      </header>

      <!-- 寄出动画：信封 + 邮戳 -->
      <transition name="post">
        <div v-if="sealed" class="post-overlay" aria-live="polite">
          <div class="envelope" aria-hidden="true">
            <i class="env-flap"></i>
            <span class="env-stamp">稻</span>
            <span class="env-postmark">从化<br>已收讫</span>
            <span class="env-addr">寄 · 田野档案</span>
          </div>
          <p class="post-receipt">信已寄出，落在稻田的案头。<br><small>审核通过后，它会进入「田野档案」与 AI 知识库。</small></p>
        </div>
      </transition>

      <el-form label-position="top" :model="form" :disabled="submitting || isAdmin">
        <el-form-item label="信的抬头 · 稿件标题 *" required class="title-field">
          <el-input v-model="form.title" maxlength="120" show-word-limit placeholder="例如：雨季稻田管理三招" />
          <p v-if="attempted && !form.title.trim()" class="anno">批注：抬头还空着，先给这封信起个名字。</p>
        </el-form-item>

        <div class="stamp-field">
          <p class="field-label">贴一张邮票 · 归入栏目 <em>*</em></p>
          <div class="stamp-row" role="radiogroup" aria-label="归入栏目">
            <button v-for="(category, i) in categories" :key="category.id" type="button" role="radio"
              :aria-checked="form.categoryId === category.id" class="stamp"
              :class="[`tone-${i % 4}`, { picked: form.categoryId === category.id }]"
              :disabled="submitting || isAdmin" @click="form.categoryId = category.id">
              <span class="stamp-face">
                <small class="mono">CONGHUA · {{ String(i + 1).padStart(2, '0') }}</small>
                <b>{{ category.name }}</b>
                <i class="stamp-ear" aria-hidden="true"></i>
              </span>
              <span v-if="form.categoryId === category.id" class="stamp-cancel" aria-hidden="true">从化</span>
            </button>
          </div>
          <p v-if="attempted && !form.categoryId" class="anno">批注：没贴邮票的信寄不出去，选一个栏目吧。</p>
        </div>

        <el-form-item label="附言 · 内容摘要（选填）" class="summary-field">
          <el-input v-model="form.summary" maxlength="300" show-word-limit type="textarea" :rows="1"
            placeholder="用一两句话概括这篇稿件，会显示在文章列表中" />
        </el-form-item>

        <el-form-item label="正文 *" required class="content-field">
          <el-input v-model="form.content" type="textarea" :rows="10" maxlength="20000" show-word-limit
            placeholder="从一个真实的细节写起：那天的天气、田里的水层、下秧的手法，或一锅饭的火候……" />
          <p v-if="attempted && !form.content.trim()" class="anno">批注：信纸还空着，写下第一行吧。</p>
        </el-form-item>

        <footer class="letter-actions">
          <div class="action-note">
            <span class="mono">{{ completedRequired }} / 3 项必填已完成</span>
            <p>提交即送管理员审核；审核中可在「我的投稿」撤回。落款：{{ todayText }}</p>
          </div>
          <div class="action-buttons">
            <el-button :disabled="submitting || isAdmin" @click="reset">清空重写</el-button>
            <button type="button" class="seal-send" :disabled="submitting || isAdmin" @click="submit">
              <span class="font-callig">{{ submitting ? '寄出中' : '寄出' }}</span>
            </button>
          </div>
        </footer>
      </el-form>
    </section>

    <StageDrawer v-model="moreOpen" title="我的投稿" kicker="MY SUBMISSIONS · 投稿" theme="paper-drawer" handle="我的投稿">
      <section class="sd-sec">
        <p class="sd-sec-t">投稿记录 · 共 {{ mineTotal }} 篇 <button type="button" class="sd-refresh" @click="loadMine">刷新 ↻</button></p>
        <el-empty v-if="!mine.length" description="还没有投稿，写下第一篇吧" :image-size="72" />
        <div v-else class="mine-list">
          <article v-for="submission in mine" :key="submission.id" class="mine-item" :class="`status-${submission.status}`">
            <div class="mine-top">
              <span class="mine-index mono">NO. {{ String(submission.id).padStart(4, '0') }}</span>
              <span class="mine-status" :class="`s${submission.status}`">{{ statusText(submission.status) }}</span>
            </div>
            <h3 :title="submission.title">{{ submission.title }}</h3>
            <p class="mine-meta">{{ submission.categoryName || '未分类' }} · {{ fmt(submission.createTime) }}</p>
            <p v-if="submission.status === 2 && submission.rejectReason" class="mine-reason">驳回原因：{{ submission.rejectReason }}</p>
            <div class="mine-actions">
              <router-link v-if="submission.status === 1 && submission.articleId" :to="`/article/${submission.articleId}`">查看已发布文章 →</router-link>
              <span v-if="submission.status === 1" class="mine-kb">{{ submission.kbDocId ? '已加入 AI 知识库' : '知识库索引处理中' }}</span>
              <el-button v-if="submission.status === 0" size="small" text type="danger" @click="withdraw(submission)">撤回投稿</el-button>
            </div>
          </article>
        </div>
        <el-pagination v-if="mineTotal > minePageSize" v-model:current-page="minePage" :page-size="minePageSize"
          :total="mineTotal" layout="prev, pager, next" @current-change="loadMine" class="mine-pager" />
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">投稿说明</p>
        <p class="sd-note">提交 → 管理员审核 → 发布后进入「田野档案」对应栏目 → 自动进入 AI 知识库。审核中可撤回；被驳回会给出原因，可修改后重新提交。</p>
      </section>
    </StageDrawer>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus/es/components/message/index'
import { ElMessageBox } from 'element-plus/es/components/message-box/index'
import { categoryList, submissionSubmit, submissionMine, submissionWithdraw } from '../api'
import SceneBackdrop from '../components/SceneBackdrop.vue'
import StageDrawer from '../components/StageDrawer.vue'
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'

const moreOpen = ref(false)
const categories = ref([])
const submitting = ref(false)
const form = reactive({ title: '', summary: '', categoryId: null, content: '' })
const sealed = ref(false)
const attempted = ref(false)
let sealTimer = 0

const isAdmin = (() => {
  const user = JSON.parse(localStorage.getItem('user') || 'null')
  return !!user && user.userType === 1
})()

const mine = ref([])
const minePage = ref(1)
const minePageSize = 6
const mineTotal = ref(0)
const completedRequired = computed(() => [form.title.trim(), form.categoryId, form.content.trim()].filter(Boolean).length)
const completion = computed(() => Math.round(completedRequired.value / 3 * 100))
const growthText = computed(() => ['稻苗待发', '抽穗中', '灌浆中', '金穗垂头，可以寄出了'][completedRequired.value])
const grainRipe = (n) => completion.value >= n * 100 / 7
const todayText = computed(() => {
  const d = new Date()
  return `${d.getFullYear()} 年 ${d.getMonth() + 1} 月 ${d.getDate()} 日`
})

const loadCats = async () => { categories.value = await categoryList() }
const loadMine = async () => {
  const res = await submissionMine({ pageNum: minePage.value, pageSize: minePageSize })
  mine.value = res.records || []
  mineTotal.value = res.total || 0
}

const stamp = () => {
  sealed.value = false
  clearTimeout(sealTimer)
  requestAnimationFrame(() => {
    sealed.value = true
    sealTimer = setTimeout(() => { sealed.value = false }, 3400)
  })
}
const clearForm = () => { form.title = ''; form.summary = ''; form.categoryId = null; form.content = ''; attempted.value = false }

const submit = async () => {
  attempted.value = true
  if (!form.title.trim()) return ElMessage.warning('请填写标题')
  if (!form.categoryId) return ElMessage.warning('请选择分类')
  if (!form.content.trim()) return ElMessage.warning('请填写正文')
  submitting.value = true
  try {
    await submissionSubmit({ ...form })
    stamp()
    ElMessage.success('投稿成功，等待管理员审核')
    clearForm()
    minePage.value = 1
    await loadMine()
  } finally {
    submitting.value = false
  }
}

const reset = async () => {
  if (!form.title && !form.summary && !form.categoryId && !form.content) return
  try {
    await ElMessageBox.confirm('当前填写的内容会被清空，确定重新写吗？', '清空稿件', {
      type: 'warning', confirmButtonText: '清空', cancelButtonText: '继续编辑'
    })
    clearForm()
  } catch { /* 保留当前稿件 */ }
}

const withdraw = async (submission) => {
  await ElMessageBox.confirm('确定撤回这篇稿件吗？撤回后需重新提交。', '撤回投稿', { type: 'warning' })
  await submissionWithdraw(submission.id)
  ElMessage.success('已撤回')
  loadMine()
}
const statusText = (status) => ({ 0: '待审核', 1: '已通过', 2: '已驳回', 3: '已撤回' }[status] || '未知')
const fmt = (value) => value ? String(value).replace('T', ' ').slice(0, 16) : '时间待记录'

onMounted(() => { loadCats(); loadMine() })
onBeforeUnmount(() => clearTimeout(sealTimer))
</script>

<style scoped>
.contribute-page { --field-accent: var(--gold-ink); }
/* 层级：页头退后，信笺是唯一主角 */
.contribute-page :deep(.pb) { margin-bottom: 6px; }
.contribute-page :deep(.pb-title) { font-size: clamp(19px, 1.7vw, 23px); }
.contribute-page :deep(.pb-desc) { font-size: 12px; }
.contribute-page :deep(.pb-note) { font-size: 10.5px; }

/* ---------- 抽穗进度条 ---------- */
.growth-strip { display: flex; align-items: center; gap: 14px; max-width: 980px; margin: 2px auto 12px; padding: 2px 4px; }
.growth-ear { position: relative; flex: none; width: 22px; height: 36px; transform: scale(.62); transform-origin: left center; }
.growth-stem { position: absolute; left: 16px; bottom: 0; width: 2px; height: 54px; background: linear-gradient(180deg, #d0a55f, #5b7353); border-radius: 2px; transform: rotate(4deg); transform-origin: bottom; }
.growth-grain { position: absolute; left: 18px; width: 9px; height: 15px; border-radius: 50% 50% 50% 50% / 62% 62% 38% 38%; background: #e3d9bd; border: 1px solid rgba(143,106,44,.4); transform: rotate(28deg); transition: background .45s ease, transform .45s cubic-bezier(.2,1.6,.4,1); }
.growth-grain.left { left: 7px; transform: rotate(-28deg); }
.growth-grain.ripe { background: radial-gradient(circle at 38% 30%, #f0d492, #c99a4a 78%); transform: rotate(38deg) scale(1.12); }
.growth-grain.left.ripe { transform: rotate(-38deg) scale(1.12); }
.growth-copy { flex: 1; min-width: 0; display: flex; align-items: center; gap: 16px; flex-wrap: wrap; }
.growth-copy p { display: flex; align-items: baseline; gap: 10px; margin: 0; color: var(--ink-2, var(--ink)); font-family: var(--serif); font-size: 12.5px; white-space: nowrap; }
.growth-copy p span { color: var(--ink-3); font-size: 11px; }
.growth-meter { flex: 1 1 90px; min-width: 70px; height: 3px; border-radius: 3px; background: var(--paper-deep); overflow: hidden; }
.growth-meter i { display: block; height: 100%; border-radius: 3px; background: linear-gradient(90deg, #7a9a6d, #d0a55f 70%, #e8c476); box-shadow: 0 0 8px rgba(208,165,95,.55); transition: width .55s cubic-bezier(.2,.9,.3,1.1); }
.growth-checks { display: flex; flex-wrap: wrap; gap: 4px 14px; margin: 0; padding: 0; list-style: none; color: var(--ink-3); font-size: 11.5px; white-space: nowrap; }
.growth-checks li::before { content: "○ "; }
.growth-checks li.done { color: var(--green-ink); font-weight: 600; }
.growth-checks li.done::before { content: "● "; }
.mine-summary { display: inline-flex; align-items: baseline; gap: 6px; flex: none; min-height: 44px; padding: 6px 4px; border: 0; background: transparent; color: var(--ink-3); cursor: pointer; }
.mine-summary small { display: none; }
.mine-summary strong { font-family: var(--serif); font-size: 12.5px; font-weight: 600; }
.mine-summary > b { color: var(--gold-ink); font-size: 15px; font-weight: 600; }
.mine-summary > i { font-style: normal; font-size: 11px; }
.mine-summary:hover { color: var(--green-ink); }
.mine-summary:focus-visible, .stamp:focus-visible, .seal-send:focus-visible, .sd-refresh:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 2px; }

/* ---------- 信笺 ---------- */
.letter { position: relative; max-width: 980px; margin: 0 auto 44px; padding: clamp(28px, 3.6vw, 48px) clamp(24px, 4.6vw, 60px) 30px;
  background:
    repeating-linear-gradient(90deg, transparent 0 71px, rgba(52,71,79,.05) 71px 72px),
    linear-gradient(100deg, rgba(235,226,205,.4), transparent 18%), var(--paper-warm);
  border: 1px solid var(--line-strong); border-radius: 3px 16px 3px 16px;
  box-shadow: -22px 0 34px -24px rgba(85,64,26,.55), 22px 0 34px -24px rgba(85,64,26,.55), 0 44px 70px -38px rgba(61,48,24,.7), inset 0 1px 0 rgba(255,255,255,.65); }
.letter::before { content: ""; position: absolute; top: 0; bottom: 0; left: 18px; width: 1px; background: rgba(166,51,31,.22); }
.polaroid { position: absolute; top: 18px; right: clamp(12px, 2.4vw, 30px); width: 92px; opacity: .94; margin: 0; padding: 7px 7px 5px; background: #fffdf6; border: 1px solid rgba(143,106,44,.3); box-shadow: 0 14px 24px -14px rgba(61,48,24,.55); transform: rotate(4deg); pointer-events: none; }
.polaroid::before { content: ""; position: absolute; top: -11px; left: 50%; width: 64px; height: 18px; transform: translateX(-50%) rotate(-3deg); background: rgba(232,215,180,.8); border: 1px solid rgba(143,106,44,.28); }
.polaroid img { display: block; width: 100%; height: 56px; object-fit: cover; }
.polaroid figcaption { padding: 5px 2px 2px; color: var(--ink-3); font-family: var(--serif); font-size: 9.5px; text-align: center; }
.letter-head { position: relative; padding-bottom: 14px; padding-right: 112px; border-bottom: 2px solid var(--ink); }
.letter-head::after { content: ""; position: absolute; left: 0; right: 0; bottom: -2px; height: 6px; background: radial-gradient(ellipse 5px 3px at 6px 3px, rgba(208,165,95,.85) 55%, transparent 62%) 0 0 / 22px 6px repeat-x; }
.letter-head h2 { margin: 6px 0 0; color: var(--ink); font-size: clamp(23px, 2.4vw, 30px); font-weight: 400; line-height: 1.25; }
.draft-state { display: inline-flex; align-items: center; gap: 7px; margin-top: 7px; color: var(--ink-3); font-size: 11px; letter-spacing: .08em; }
.draft-state i { width: 6px; height: 6px; border-radius: 50%; background: var(--green); animation: draft-pulse 1.6s ease-in-out infinite; }
@keyframes draft-pulse { 0%,100% { opacity: .4; } 50% { opacity: 1; box-shadow: 0 0 0 4px rgba(91,115,83,.16); } }

.letter :deep(.el-form) { margin-top: 20px; }
.letter :deep(.el-form-item) { margin-bottom: 16px; }
.letter :deep(.el-form-item__label), .field-label { position: relative; padding: 0 0 6px 12px; color: var(--ink); font-family: var(--serif); font-size: 13px; font-weight: 600; line-height: 22px; }
.letter :deep(.el-form-item__label)::before, .field-label::before { content: ""; position: absolute; left: 0; top: 5px; width: 4px; height: 14px; background: var(--cinnabar); }
.field-label { margin: 0; }
.field-label em { color: var(--cinnabar); font-style: normal; }
.letter :deep(.el-input__wrapper) { min-height: 46px; background: rgba(253,250,241,.92); box-shadow: 0 0 0 1px var(--line-strong) inset; }
.letter :deep(.el-input__wrapper.is-focus) { box-shadow: 0 0 0 2px var(--green-deep) inset; }
.letter :deep(.el-textarea__inner) { background: rgba(253,250,241,.92); box-shadow: 0 0 0 1px var(--line-strong) inset; color: var(--ink); line-height: 1.9; }
.letter :deep(.el-textarea__inner:focus) { box-shadow: 0 0 0 2px rgba(208,165,95,.8) inset, 0 12px 26px -20px rgba(85,64,26,.6); }
.letter :deep(.el-input__inner::placeholder), .letter :deep(.el-textarea__inner::placeholder) { color: var(--ink-3); }
.title-field :deep(.el-input__wrapper) { min-height: 56px; padding-inline: 4px; background: transparent; box-shadow: none; border-bottom: 1px solid var(--line-strong); }
.title-field :deep(.el-input__inner) { color: var(--ink); font-family: var(--display); font-size: clamp(21px, 2.2vw, 27px); letter-spacing: .03em; }
.title-field :deep(.el-input__wrapper.is-focus) { box-shadow: 0 2px 0 -1px var(--cinnabar); }
.content-field :deep(.el-textarea__inner) { min-height: 320px; padding: 14px 18px 30px; resize: vertical; font-family: var(--serif); font-size: 14.5px; line-height: 30px;
  background-color: rgba(253,250,241,.92);
  background-image: repeating-linear-gradient(180deg, transparent 0 29px, rgba(52,71,79,.15) 29px 30px), repeating-linear-gradient(90deg, transparent 0 29px, rgba(52,71,79,.05) 29px 30px);
  background-attachment: local; }
.anno { margin: 6px 0 0 12px; color: var(--cinnabar-deep); font-family: var(--serif); font-size: 12.5px; transform: rotate(-.4deg); transform-origin: left; }
.anno::before { content: "✎ "; }

/* ---------- 邮票排 ---------- */
.stamp-field { margin-bottom: 16px; }
.stamp-row { display: flex; flex-wrap: wrap; gap: 10px; padding: 2px 2px 0; }
.stamp { position: relative; min-width: 92px; min-height: 58px; padding: 4px; border: 0; cursor: pointer;
  background: radial-gradient(circle at 4px 4px, transparent 3.2px, #fffdf6 3.6px) 0 0 / 11px 11px;
  filter: drop-shadow(0 6px 10px rgba(61,48,24,.28)); transition: transform .2s ease, filter .2s ease; }
.stamp:hover:not(:disabled) { transform: translateY(-3px) rotate(-1deg); }
.stamp:disabled { cursor: not-allowed; opacity: .65; }
.stamp-face { display: flex; flex-direction: column; align-items: flex-start; justify-content: space-between; gap: 4px; height: 100%; min-height: 48px; padding: 5px 8px; color: #fff8ea; text-align: left; }
.stamp-face small { font-size: 8px; letter-spacing: .1em; opacity: .92; }
.stamp-face b { font-family: var(--serif); font-size: 13px; line-height: 1.3; }
.stamp-ear { width: 22px; height: 8px; background: radial-gradient(ellipse 4px 2.6px at 4px 4px, rgba(255,240,200,.95) 55%, transparent 62%) 0 0 / 9px 8px repeat-x; }
.tone-0 .stamp-face { background: linear-gradient(150deg, #c99a4a, #9a742f); }
.tone-1 .stamp-face { background: linear-gradient(150deg, #7a9a6d, #4c6b42); }
.tone-2 .stamp-face { background: linear-gradient(150deg, #b44a30, #8c2f1a); }
.tone-3 .stamp-face { background: linear-gradient(150deg, #5d7f83, #3c5a5e); }
.stamp.picked { transform: translateY(-4px) rotate(-1.6deg) scale(1.04); filter: drop-shadow(0 12px 16px rgba(61,48,24,.4)); }
.stamp-cancel { position: absolute; right: -7px; top: -9px; display: grid; place-items: center; width: 34px; height: 34px; border: 2px solid var(--cinnabar); border-radius: 50%; color: var(--cinnabar); background: rgba(253,250,241,.55); font-family: var(--callig); font-size: 11px; transform: rotate(-12deg); animation: cancel-in .35s cubic-bezier(.2,1.6,.4,1) both; pointer-events: none; }
@keyframes cancel-in { from { opacity: 0; transform: scale(2) rotate(-26deg); } to { opacity: 1; transform: scale(1) rotate(-12deg); } }

/* ---------- 落款与寄出印 ---------- */
.letter-actions { display: flex; align-items: center; justify-content: space-between; gap: 20px; padding-top: 20px; border-top: 1px solid var(--line); }
.action-note span { color: var(--green-ink); font-size: 11px; font-weight: 600; }
.action-note p { margin: 4px 0 0; color: var(--ink-3); font-size: 12px; }
.action-buttons { display: flex; align-items: center; gap: 16px; flex: none; }
.action-buttons :deep(.el-button) { min-height: 44px; margin: 0; box-shadow: 0 4px 0 rgba(85,64,26,.3); transition: transform .15s ease, box-shadow .15s ease; }
.action-buttons :deep(.el-button:active) { transform: translateY(3px); box-shadow: 0 1px 0 rgba(85,64,26,.3); }
.seal-send { width: 82px; height: 82px; border: 3px double rgba(255,240,220,.85); border-radius: 8px; cursor: pointer;
  background: radial-gradient(circle at 38% 32%, #c44a2f, #a6331f 62%, #8c2a17);
  color: #fff3e2; box-shadow: 0 6px 0 rgba(110,30,14,.65), 0 20px 28px -16px rgba(140,40,20,.7), inset 0 0 16px rgba(90,20,8,.45);
  transform: rotate(-3deg); transition: transform .16s ease, box-shadow .16s ease; }
.seal-send span { font-size: 24px; letter-spacing: .1em; writing-mode: vertical-rl; }
.seal-send:hover:not(:disabled) { transform: rotate(-3deg) translateY(-3px); box-shadow: 0 9px 0 rgba(110,30,14,.65), 0 26px 32px -16px rgba(140,40,20,.7), inset 0 0 16px rgba(90,20,8,.45); }
.seal-send:active:not(:disabled) { transform: rotate(-3deg) translateY(5px); box-shadow: 0 1px 0 rgba(110,30,14,.65); }
.seal-send:disabled { cursor: not-allowed; opacity: .6; }

/* ---------- 寄出动画 ---------- */
.post-overlay { position: absolute; inset: 0; z-index: 5; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 22px; background: rgba(250,246,234,.9); backdrop-filter: blur(2px); border-radius: inherit; }
.envelope { position: relative; width: min(340px, 78vw); aspect-ratio: 1.72; background: linear-gradient(160deg, #fdf8ea, #f0e2c2); border: 1px solid var(--line-strong); box-shadow: 0 30px 44px -24px rgba(61,48,24,.65); animation: env-fly 2.6s ease-in-out both; }
.envelope::before, .envelope::after { content: ""; position: absolute; inset: 0; }
.envelope::before { background: linear-gradient(28deg, transparent 49.6%, rgba(143,106,44,.35) 50%, transparent 50.4%), linear-gradient(-28deg, transparent 49.6%, rgba(143,106,44,.35) 50%, transparent 50.4%); }
.env-flap { position: absolute; left: 0; right: 0; top: 0; height: 52%; background: linear-gradient(180deg, #f6ead0, #e9d7ae); clip-path: polygon(0 0, 100% 0, 50% 100%); border-bottom: 1px solid rgba(143,106,44,.4); transform-origin: top; animation: flap-close .7s ease both; }
@keyframes flap-close { from { transform: rotateX(72deg); } to { transform: rotateX(0); } }
.env-stamp { position: absolute; top: 10px; right: 12px; display: grid; place-items: center; width: 40px; height: 48px; background: linear-gradient(150deg, #b44a30, #8c2f1a); color: #fff3e2; font-family: var(--callig); font-size: 20px; box-shadow: 0 0 0 3px #fffdf6; }
.env-postmark { position: absolute; top: 6px; right: 34px; display: grid; place-items: center; width: 62px; height: 62px; border: 2px solid var(--cinnabar); border-radius: 50%; color: var(--cinnabar); font-family: var(--serif); font-size: 12px; line-height: 1.35; text-align: center; transform: rotate(-12deg); animation: cancel-in .4s .75s cubic-bezier(.2,1.6,.4,1) both; }
.env-addr { position: absolute; left: 22px; bottom: 20px; color: var(--ink); font-family: var(--callig); font-size: 20px; letter-spacing: .06em; }
@keyframes env-fly {
  0% { transform: translateY(26px) scale(.94) rotate(-1deg); opacity: 0; }
  18% { transform: none; opacity: 1; }
  72% { transform: none; opacity: 1; }
  100% { transform: translate(46px, -64px) rotate(4deg) scale(.92); opacity: 0; }
}
.post-receipt { margin: 0; color: var(--ink); font-family: var(--serif); font-size: 17px; line-height: 1.8; text-align: center; animation: receipt-in .6s .5s ease both; }
.post-receipt small { color: var(--ink-3); font-size: 12.5px; }
@keyframes receipt-in { from { opacity: 0; transform: translateY(10px); } to { opacity: 1; transform: none; } }
.post-leave-active { transition: opacity .3s ease; }
.post-leave-to { opacity: 0; }
.is-sealed { animation: sheet-settle .5s var(--ease-out); }
@keyframes sheet-settle { 0% { transform: none; } 30% { transform: translateY(3px); } 100% { transform: none; } }

/* ---------- 投稿抽屉 ---------- */
.mine-list { display: flex; flex-direction: column; gap: 12px; }
.mine-item { padding: 14px 16px; border: 1px solid var(--line); border-left: 3px solid var(--gold); background: rgba(250,246,234,.7); }
.mine-item.status-1 { border-left-color: var(--green); }
.mine-item.status-2 { border-left-color: var(--cinnabar); }
.mine-top { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.mine-index { color: var(--ink-3); font-size: 11px; }
.mine-status { padding: 2px 8px; border: 1px solid currentColor; color: var(--gold-ink); font-size: 10px; }
.mine-status.s1 { color: var(--green-deep); }
.mine-status.s2 { color: var(--cinnabar-deep); }
.mine-status.s3 { color: var(--ink-3); }
.mine-item h3 { margin: 9px 0 4px; overflow: hidden; color: var(--ink); font-family: var(--serif); font-size: 14px; text-overflow: ellipsis; white-space: nowrap; }
.mine-meta, .mine-kb { color: var(--ink-3); font-size: 12px; }
.mine-meta { margin: 0; }
.mine-reason { margin: 8px 0 0; padding: 7px 9px; background: var(--cinnabar-soft); color: var(--cinnabar-deep); font-size: 11px; }
.mine-actions { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; margin-top: 8px; }
.mine-actions a { display: inline-flex; align-items: center; min-height: 44px; color: var(--green-ink); font-size: 11.5px; font-weight: 600; }
.mine-actions :deep(.el-button) { min-height: 44px; }
.mine-pager { justify-content: center; margin-top: 16px; }
.sd-refresh { min-height: 44px; padding: 0 8px; border: 0; background: transparent; color: var(--green-ink); font-size: 12px; font-weight: 600; cursor: pointer; }

@media (max-width: 760px) {
  .growth-strip { flex-wrap: wrap; gap: 8px; }
  .growth-copy { gap: 8px 12px; }
  .growth-checks { white-space: normal; }
  .mine-summary { margin-left: auto; }
  .letter-head { padding-right: 0; }
  .content-field :deep(.el-textarea__inner) { min-height: 260px; }
  .polaroid { display: none; }
  .letter { padding: 22px 18px 20px 26px; }
  .letter::before { left: 12px; }
  .stamp { min-width: calc(50% - 6px); }
  .letter-actions { flex-direction: column; align-items: stretch; }
  .action-buttons { justify-content: space-between; }
}
@media (prefers-reduced-motion: reduce) {
  .draft-state i, .envelope, .env-flap, .env-postmark, .post-receipt, .stamp-cancel, .is-sealed { animation: none; }
  .growth-grain, .growth-meter i, .stamp, .seal-send { transition: none; }
  .stamp:hover:not(:disabled), .seal-send:hover:not(:disabled) { transform: none; }
  .stamp.picked { transform: none; }
}

/* ---------- 一屏展示（桌面）：页头+进度带+信笺恰好一屏不滚动 ---------- */
@media (min-width: 761px) {
  .contribute-page {
    height: calc(100dvh - 56px - 14px);
    padding-bottom: 10px;
    display: flex; flex-direction: column;
  }
  .contribute-page :deep(.pb) { margin-bottom: 2px; padding-top: 2px; flex: none; }
  .contribute-page :deep(.pb-title) { font-size: 20px; }
  .contribute-page :deep(.pb-note) { margin-top: 3px; line-height: 1.45; }
  .growth-strip { flex: none; margin: 0 auto 8px; width: 100%; }
  .mine-summary { min-height: 36px; }

  .letter {
    flex: 1; min-height: 0; width: 100%;
    margin-bottom: 0;
    padding: 18px clamp(28px, 4vw, 52px) 16px;
    display: flex; flex-direction: column;
  }
  .polaroid { width: 72px; top: 12px; padding: 5px 5px 3px; }
  .polaroid img { height: 40px; }
  .polaroid figcaption { font-size: 8.5px; padding-top: 3px; }
  .letter-head {
    flex: none; display: flex; align-items: baseline; gap: 16px;
    padding-bottom: 9px; padding-right: 88px;
  }
  .letter-head h2 { margin: 0; font-size: 24px; white-space: nowrap; }
  .draft-state { margin: 0 0 0 auto; white-space: nowrap; }

  .letter :deep(.el-form) {
    flex: 1; min-height: 0; margin-top: 12px;
    display: flex; flex-direction: column;
  }
  .letter :deep(.el-form-item) { margin-bottom: 10px; flex: none; }
  .letter :deep(.el-form-item__label), .field-label { padding-bottom: 3px; font-size: 12.5px; line-height: 19px; }
  .title-field :deep(.el-input__wrapper) { min-height: 42px; }
  .title-field :deep(.el-input__inner) { font-size: 22px; }
  .stamp-field { margin-bottom: 10px; flex: none; }
  .stamp { min-height: 50px; }
  .stamp-face { min-height: 40px; padding: 4px 8px; }
  .summary-field :deep(.el-textarea__inner) { padding: 8px 12px; line-height: 1.55; }

  /* 正文区吃掉全部剩余高度：视口多高写多高，永不撑屏 */
  .content-field { flex: 1; min-height: 110px; display: flex; flex-direction: column; }
  .content-field :deep(.el-form-item__label) { flex: none; }
  .content-field :deep(.el-form-item__content) { flex: 1; min-height: 0; }
  .content-field :deep(.el-textarea) { height: 100%; }
  .content-field :deep(.el-textarea__inner) {
    height: 100%; min-height: 0; resize: none;
    padding: 10px 16px 26px;
  }
  .anno { margin-top: 4px; font-size: 12px; }

  .letter-actions { flex: none; padding-top: 12px; }
  .seal-send { width: 68px; height: 68px; }
  .seal-send span { font-size: 20px; }
}
/* 矮屏再收一档：藏拍立得与页头描述，正文保底可写 */
@media (min-width: 761px) and (max-height: 800px) {
  .polaroid { display: none; }
  .letter-head { padding-right: 0; }
  .letter-head h2 { font-size: 20px; }
  .contribute-page :deep(.pb-desc) { display: none; }
  .growth-checks { display: none; }
  .seal-send { width: 58px; height: 58px; }
  .seal-send span { font-size: 17px; }
}

/* ---------- 空隙与穿模修复：信笺用足宽度、装饰全部入流 ---------- */
.growth-strip, .letter { max-width: none; width: 100%; }
.growth-ear { width: 26px; height: 44px; transform: none; }
.growth-stem { left: 14px; height: 42px; }
.growth-grain { left: 16px; width: 8px; height: 13px; }
.growth-grain.left { left: 5px; }

.letter-head { display: flex; align-items: center; gap: 18px; padding-right: 0; }
.letter-head-main { min-width: 0; }
.draft-state { margin: 0 0 0 auto; white-space: nowrap; }
.polaroid { position: relative; top: auto; right: auto; flex: none; width: 84px; transform: rotate(2deg); }
.polaroid img { height: 44px; }

.anno { flex: 1 1 100%; }
.stamp-row { padding: 6px 4px 2px; }
.stamp.picked { transform: translateY(-2px) rotate(-1deg); }
.stamp-cancel { right: 2px; top: 2px; width: 28px; height: 28px; font-size: 10px; background: rgba(253,250,241,.88); z-index: 2; }
.action-note { flex: 1; min-width: 0; }
.seal-send { margin-right: 2px; }

@media (min-width: 761px) {
  .contribute-page {
    height: calc(100dvh - var(--nav-h, 56px) - 14px);
    padding-bottom: 12px;
    gap: 8px;
  }
  .contribute-page :deep(.pb) { margin-bottom: 0; }
  .growth-strip { margin: 0; }
  .letter { padding: 16px clamp(32px, 3.5vw, 52px) 14px; }
  .letter-head { padding-bottom: 10px; }
  .polaroid { width: 80px; }
  .polaroid img { height: 40px; }

  /* 表单网格：邮票与附言并排填满宽度，正文吃剩余高度，段距均匀 */
  .letter :deep(.el-form) {
    display: grid;
    grid-template-columns: minmax(0, 1.12fr) minmax(0, .88fr);
    grid-template-rows: auto auto minmax(0, 1fr) auto;
    column-gap: 28px; row-gap: 10px;
    margin-top: 12px;
  }
  .letter :deep(.el-form-item), .stamp-field { margin-bottom: 0; }
  .title-field { grid-column: 1 / -1; }
  .stamp-field { grid-column: 1; }
  .summary-field { grid-column: 2; display: flex; flex-direction: column; }
  .summary-field :deep(.el-form-item__content) { flex: 1; min-height: 0; }
  .summary-field :deep(.el-textarea) { height: 100%; }
  .summary-field :deep(.el-textarea__inner) { height: 100%; min-height: 50px; }
  .content-field { grid-column: 1 / -1; min-height: 0; }
  .letter-actions { grid-column: 1 / -1; }
}
@media (max-width: 760px) {
  .letter-head { flex-wrap: wrap; }
  .draft-state { margin-left: 0; }
}

@media (min-width: 761px) and (max-width: 1020px) {
  .letter-head h2 { white-space: normal; font-size: 20px; }
  .draft-state { display: none; }
}
</style>
