<template>
  <div class="page-container contribute-page paper-page" v-fit>
    <ChapterRail no="05" title="记田" />
    <SceneBackdrop variant="dusk" />

    <PageBar kicker="FIELD NOTES · 稻香投稿" title="写下你与稻米的故事" mark="投"
      :note="isAdmin ? '管理员巡检：管理员账号不参与投稿，官方内容请直接在「文章管理」中发布，本页只作功能形态演示' : '投稿通过审核后会发布到「田野档案」，并自动进入 AI 知识库。'"
      v-gather="{ dir: 'left', fx: 'fly' }">
      <template #desc>种植经验、时令观察、稻食技艺——把你在田间与餐桌边的真实记录，写进这座档案。</template>
      <template #tools>
        <button type="button" class="paper-tool" @click="moreOpen = true">我的投稿 <b>{{ mineTotal }}</b> <span aria-hidden="true">↗</span></button>
      </template>
    </PageBar>

    <div class="contribute-layout">
      <!-- 主写作面：保留稿纸横线与册页装订；所有输入都在一屏内，正文框吃掉剩余高度。 -->
      <section class="writing-sheet" :class="{ 'is-sealed': sealed }" v-gather="{ dir: 'up', fx: 'fly', delay: 60 }">
        <header class="writing-head">
          <div>
            <p class="paper-kicker">NEW FIELD NOTE / 新稿</p>
            <h2 class="font-callig">一封寄往田野档案的信</h2>
          </div>
          <span class="draft-state mono"><i aria-hidden="true"></i>{{ submitting ? '正在送审' : '草稿编辑中' }}</span>
        </header>

        <i class="pressed-ear" aria-hidden="true">
          <svg viewBox="0 0 60 150">
            <path d="M30 6C28 46 26 84 22 128" class="stem" />
            <g class="grains">
              <ellipse cx="20" cy="30" rx="5" ry="11" transform="rotate(-22 20 30)" />
              <ellipse cx="34" cy="22" rx="5" ry="11" transform="rotate(14 34 22)" />
              <ellipse cx="18" cy="56" rx="5" ry="11" transform="rotate(-26 18 56)" />
              <ellipse cx="32" cy="48" rx="5" ry="11" transform="rotate(12 32 48)" />
              <ellipse cx="17" cy="82" rx="5" ry="11" transform="rotate(-24 17 82)" />
              <ellipse cx="30" cy="74" rx="5" ry="11" transform="rotate(10 30 74)" />
              <ellipse cx="18" cy="106" rx="5" ry="11" transform="rotate(-22 18 106)" />
            </g>
          </svg>
        </i>

        <transition name="stamp-in">
          <div v-if="sealed" class="submission-stamp" aria-live="polite">已送审</div>
        </transition>

        <el-form label-position="top" :model="form" :disabled="submitting || isAdmin">
          <el-form-item label="稿件标题 *" required class="title-field">
            <el-input v-model="form.title" maxlength="120" show-word-limit placeholder="例如：雨季稻田管理三招" />
          </el-form-item>

          <div class="form-meta-row">
            <el-form-item label="归入栏目 *" required>
              <el-select v-model="form.categoryId" placeholder="选择一个合适的栏目" style="width: 100%" popper-class="ct-drawer-popper">
                <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="内容摘要（选填）" class="summary-field">
              <el-input v-model="form.summary" maxlength="300" show-word-limit type="textarea" :rows="2"
                placeholder="用一两句话概括这篇稿件，会显示在文章列表中" />
            </el-form-item>
          </div>

          <el-form-item label="正文 *" required class="content-field">
            <el-input v-model="form.content" type="textarea" :rows="5" maxlength="20000" show-word-limit
              placeholder="从一个真实的细节写起：那天的天气、田里的水层、下秧的手法，或一锅饭的火候……" />
          </el-form-item>

          <footer class="writing-actions">
            <div class="action-note">
              <span class="mono">{{ completedRequired }} / 3 项必填已完成</span>
              <p>提交即送管理员审核；审核中可在「我的投稿」撤回。</p>
            </div>
            <div class="action-buttons">
              <el-button :disabled="submitting || isAdmin" @click="reset">清空重写</el-button>
              <el-button type="primary" class="btn-ink" :loading="submitting" :disabled="isAdmin" @click="submit">提交审核 ↗</el-button>
            </div>
          </footer>
        </el-form>
      </section>

      <!-- 辅助栏：只放真实进度与最近投稿；审核流程写在抽屉的「投稿说明」里，不在这里重复。 -->
      <aside class="contribute-aside" v-gather="{ dir: 'right', fx: 'fly', delay: 140 }">

        <section class="completion-panel corner-marks" aria-labelledby="completion-title">
          <div class="aside-heading"><h3 id="completion-title">本稿完成度</h3><b>{{ completion }}%</b></div>
          <div class="completion-meter" aria-hidden="true"><i :style="{ width: `${completion}%` }"></i></div>
          <ul class="completion-list">
            <li :class="{ done: !!form.title.trim() }"><i aria-hidden="true"></i><span>填写稿件标题</span><b>{{ form.title.length }}/120</b></li>
            <li :class="{ done: !!form.categoryId }"><i aria-hidden="true"></i><span>选择归入栏目</span><b>{{ form.categoryId ? '已选择' : '待选择' }}</b></li>
            <li :class="{ done: !!form.content.trim() }"><i aria-hidden="true"></i><span>写下正文</span><b>{{ form.content.length }}/20000</b></li>
            <li class="optional" :class="{ done: !!form.summary.trim() }"><i aria-hidden="true"></i><span>补充内容摘要（选填）</span><b>{{ form.summary.length }}/300</b></li>
          </ul>
        </section>

        <button type="button" class="mine-summary" @click="moreOpen = true">
          <span><small class="mono">MY SUBMISSIONS</small><strong>我的投稿</strong></span>
          <b class="font-display">{{ mineTotal }}</b><i aria-hidden="true">↗</i>
        </button>
      </aside>
    </div>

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
    sealTimer = setTimeout(() => { sealed.value = false }, 3200)
  })
}
const clearForm = () => { form.title = ''; form.summary = ''; form.categoryId = null; form.content = '' }

const submit = async () => {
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

/* ---------- 主稿纸：细分栏线、真实输入、清晰动作 ---------- */
.contribute-layout { display: grid; grid-template-columns: minmax(0, 1fr) 300px; gap: clamp(24px, 3vw, 42px); }
.writing-sheet { position: relative; min-width: 0; padding: clamp(22px, 3vw, 38px) clamp(20px, 3.4vw, 46px) 24px; background: linear-gradient(100deg, rgba(235, 226, 205, .36), transparent 18%), var(--paper-warm); border: 1px solid var(--line-strong); border-radius: 2px 14px 2px 14px; box-shadow: var(--shadow-hover); }
.writing-sheet::before { content: ""; position: absolute; top: 0; bottom: 0; left: 18px; width: 1px; background: rgba(166, 51, 31, .22); }
.writing-sheet::after { content: ""; position: absolute; top: 0; bottom: 0; left: 22px; width: 1px; background: rgba(166, 51, 31, .08); }
.writing-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 18px; padding-bottom: 20px; border-bottom: 2px solid var(--ink); }
.writing-head h2 { margin: 9px 0 0; color: var(--ink); font-size: clamp(28px, 3vw, 40px); font-weight: 400; line-height: 1.25; }
.draft-state { display: inline-flex; align-items: center; gap: 7px; flex: none; padding-top: 4px; color: var(--muted); font-size: 9px; letter-spacing: .08em; }
.draft-state i { width: 6px; height: 6px; border-radius: 50%; background: var(--green); animation: draft-pulse 1.6s ease-in-out infinite; }
@keyframes draft-pulse { 0%, 100% { opacity: .4; box-shadow: 0 0 0 0 rgba(91, 115, 83, 0); } 50% { opacity: 1; box-shadow: 0 0 0 4px rgba(91, 115, 83, .16); } }
.writing-sheet :deep(.el-form) { margin-top: 22px; }
.writing-sheet :deep(.el-form-item) { margin-bottom: 18px; }
.writing-sheet :deep(.el-form-item__label) { padding-bottom: 6px; color: var(--ink-2); font-family: var(--serif); font-size: 13px; font-weight: 600; }
.writing-sheet :deep(.el-input__wrapper),
.writing-sheet :deep(.el-select__wrapper) { min-height: 46px; background: rgba(250, 246, 234, .64); box-shadow: 0 0 0 1px var(--line) inset; }
.writing-sheet :deep(.el-textarea__inner) { background: rgba(250, 246, 234, .64); box-shadow: 0 0 0 1px var(--line) inset; line-height: 1.9; }
.title-field :deep(.el-input__wrapper) { min-height: 58px; padding-inline: 4px; background: transparent; box-shadow: 0 0 0 0 inset; border-bottom: 1px solid var(--line-strong); }
.title-field :deep(.el-input__inner) { color: var(--ink); font-family: var(--display); font-size: clamp(19px, 2vw, 24px); letter-spacing: .03em; }
.title-field :deep(.el-input__wrapper.is-focus) { background: transparent; box-shadow: 0 2px 0 -1px var(--cinnabar); }
.form-meta-row { display: grid; grid-template-columns: minmax(220px, .8fr) 1.2fr; gap: 18px; align-items: stretch; }
.content-field :deep(.el-textarea__inner) { min-height: 250px !important; padding: 16px 18px 30px; background-image: repeating-linear-gradient(transparent 0 31px, rgba(33, 31, 25, .055) 31px 32px); background-attachment: local; font-family: var(--serif); font-size: 14px; line-height: 32px; resize: vertical; }
.writing-actions { display: flex; align-items: center; justify-content: space-between; gap: 20px; padding-top: 18px; border-top: 1px solid var(--line); }
.action-note span { color: var(--green-deep); font-size: 9.5px; letter-spacing: .08em; }
.action-note p { margin: 4px 0 0; color: var(--muted); font-size: 10.5px; }
.action-buttons { display: flex; gap: 10px; flex: none; }
.action-buttons :deep(.el-button) { min-height: 46px; margin: 0; }
.submission-stamp { position: absolute; top: 88px; right: 34px; z-index: 3; display: grid; place-items: center; width: 84px; height: 84px; border: 3px double var(--cinnabar); border-radius: 4px; color: var(--cinnabar); font-family: var(--callig); font-size: 23px; letter-spacing: .08em; transform: rotate(-8deg); pointer-events: none; }
.stamp-in-enter-active { transition: opacity .2s ease, transform .24s var(--ease-out); }
.stamp-in-leave-active { transition: opacity .16s ease; }
.stamp-in-enter-from { opacity: 0; transform: scale(1.04) rotate(-10deg); }
.stamp-in-leave-to { opacity: 0; }
.is-sealed { animation: sheet-settle .24s var(--ease-out); }
@keyframes sheet-settle { 0% { transform: translateY(0); } 40% { transform: translateY(2px); } 100% { transform: none; } }

/* ---------- 右侧：完成度 + 我的投稿 ---------- */
.contribute-aside { display: flex; flex-direction: column; gap: 20px; }

.aside-heading { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; }
.aside-heading h3 { margin: 0; color: var(--ink); font-family: var(--display); font-size: 16px; font-weight: 600; }
.aside-heading > b { color: var(--cinnabar-deep); font-family: var(--mono); font-size: 20px; font-weight: 400; }
.completion-meter { height: 2px; margin: 14px 0 12px; background: var(--line); }
.completion-meter i { display: block; height: 100%; background: var(--cinnabar); transition: width .4s var(--ease-out); }
.completion-list { margin: 0; padding: 0; list-style: none; }
.completion-list li { display: grid; grid-template-columns: 12px 1fr auto; align-items: center; gap: 8px; min-height: 34px; color: var(--muted); font-size: 11px; }
.completion-list li > i { width: 8px; height: 8px; border: 1px solid var(--line-strong); border-radius: 50%; }
.completion-list li > b { font-family: var(--mono); font-size: 9px; font-weight: 400; }
.completion-list li.done { color: var(--green-deep); }
.completion-list li.done > i { border-color: var(--green); background: var(--green); box-shadow: 0 0 0 3px rgba(91, 115, 83, .1); }
.completion-list li.optional { color: var(--paper-muted); }
.mine-summary { display: grid; grid-template-columns: 1fr auto 20px; align-items: center; gap: 12px; min-height: 74px; padding: 12px 16px; border: 1px solid var(--ink); background: var(--ink); color: var(--paper-warm); text-align: left; cursor: pointer; }
.mine-summary small { display: block; color: rgba(250, 246, 234, .55); font-size: 8px; letter-spacing: .12em; }
.mine-summary strong { display: block; margin-top: 3px; font-family: var(--display); font-size: 15px; font-weight: 500; }
.mine-summary > b { color: var(--gold-soft); font-size: 28px; font-weight: 400; }
.mine-summary > i { font-style: normal; }
.mine-summary:hover { background: var(--green-deep); border-color: var(--green-deep); transform: translateY(-2px); }

/* ---------- 主题元素：稿纸右上角的压穗标本（两条纸胶带固定） ---------- */
.pressed-ear { position: absolute; top: 74px; right: 20px; width: 46px; height: 112px; transform: rotate(6deg); pointer-events: none; opacity: .85; }
.pressed-ear svg { width: 100%; height: 100%; }
.pressed-ear .stem { stroke: var(--green-deep); stroke-width: 1.6; fill: none; }
.pressed-ear .grains ellipse { fill: rgba(143, 106, 44, .3); stroke: rgba(85, 64, 26, .45); stroke-width: .8; }
.pressed-ear::before, .pressed-ear::after {
  content: ""; position: absolute; left: -6px; width: 58px; height: 14px;
  background: rgba(232, 215, 180, .75); border: 1px solid rgba(143, 106, 44, .25);
  transform: rotate(-3deg);
}
.pressed-ear::before { top: 6px; }
.pressed-ear::after { bottom: 10px; transform: rotate(2deg); }

/* ---------- 一屏：尺寸只有这一套，矮屏由 v-fit 整体等比缩小，不按视口高度逐项去挤 ---------- */
/* 稿纸吃掉书眉以下的全部高度；正文框是唯一会伸缩的区块（flex: 1），其余保持设计尺寸 */
.contribute-layout { flex: 1; align-items: stretch; padding-top: 6px; }
.writing-sheet { display: flex; flex-direction: column; padding: 20px 34px 20px; }
.writing-head { padding-bottom: 14px; }
.writing-head h2 { margin: 6px 0 0; font-size: clamp(24px, 2.3vw, 32px); }
.writing-sheet :deep(.el-form) { flex: 1; display: flex; flex-direction: column; margin-top: 14px; }
.writing-sheet :deep(.el-form-item) { margin-bottom: 10px; }
.writing-sheet :deep(.el-form-item__label) { padding-bottom: 2px; font-size: 12.5px; line-height: 22px; }
.writing-sheet :deep(.el-input__wrapper),
.writing-sheet :deep(.el-select__wrapper) { min-height: 44px; }
.title-field :deep(.el-input__wrapper) { min-height: 50px; }
.content-field { flex: 1; margin-bottom: 10px; }
.content-field :deep(.el-form-item__content) { display: flex; flex-direction: column; flex: 1; min-height: 0; }
.content-field :deep(.el-textarea) { display: flex; flex-direction: column; flex: 1; min-height: 160px; }
.summary-field { margin-bottom: 0; }
.summary-field :deep(.el-textarea__inner) { line-height: 22px; }
.content-field :deep(.el-textarea__inner) { height: 100% !important; min-height: 160px !important; padding: 14px 18px 30px; resize: none; line-height: 28px;
  background-image: repeating-linear-gradient(transparent 0 27px, rgba(33, 31, 25, .055) 27px 28px); background-attachment: local; font-size: 14px; }
.writing-actions { padding-top: 12px; }
.action-buttons :deep(.el-button) { min-height: 44px; }
.paper-page { padding-bottom: 20px; }
/* 辅助栏：完成度在上、我的投稿垫底，中间留白 */
.contribute-aside { justify-content: space-between; gap: 16px; }
.completion-panel { padding: 4px 0 14px; border-bottom: 1px solid var(--line); }
.aside-heading h3 { font-size: 17px; }
.aside-heading > b { font-size: 28px; }
.completion-meter { height: 3px; margin: 14px 0 10px; }
.completion-list li { min-height: 40px; font-size: 12px; }
.mine-summary { min-height: 78px; }
@media (max-width: 980px) {
  .contribute-layout { grid-template-columns: 1fr; }
  .contribute-aside { gap: 14px; }
  .content-field :deep(.el-textarea__inner) { height: 260px !important; }
}


/* ---------- 投稿抽屉：档案记录而非信封道具 ---------- */
.mine-list { display: flex; flex-direction: column; gap: 12px; }
.mine-item { padding: 14px 16px; border: 1px solid var(--line); border-left: 3px solid var(--gold); background: rgba(250, 246, 234, .7); }
.mine-item.status-1 { border-left-color: var(--green); }
.mine-item.status-2 { border-left-color: var(--cinnabar); }
.mine-item.status-3 { opacity: .68; }
.mine-top { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.mine-index { color: var(--muted); font-size: 9px; }
.mine-status { padding: 2px 8px; border: 1px solid currentColor; color: var(--gold-ink); font-size: 10px; }
.mine-status.s1 { color: var(--green-deep); }
.mine-status.s2 { color: var(--cinnabar-deep); }
.mine-status.s3 { color: var(--muted); }
.mine-item h3 { margin: 9px 0 4px; overflow: hidden; color: var(--ink); font-family: var(--serif); font-size: 14px; text-overflow: ellipsis; white-space: nowrap; }
.mine-meta { margin: 0; color: var(--muted); font-size: 11px; }
.mine-reason { margin: 8px 0 0; padding: 7px 9px; background: var(--cinnabar-soft); color: var(--cinnabar-deep); font-size: 11px; }
.mine-actions { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; margin-top: 8px; }
.mine-actions a { color: var(--green-deep); font-size: 11.5px; }
.mine-kb { color: var(--gold-ink); font-size: 10.5px; }
.mine-pager { justify-content: center; margin-top: 16px; }
.sd-refresh { min-height: 32px; border: 0; background: transparent; color: var(--green-deep); font-size: 10px; cursor: pointer; }

@media (max-width: 1020px) {
  .contribute-layout { grid-template-columns: minmax(0, 1fr) 250px; gap: 24px; }
  .writing-sheet { padding-inline: 30px; }
  .form-meta-row { grid-template-columns: 1fr; gap: 12px; }
}
@media (max-width: 780px) {
  .contribute-layout { grid-template-columns: 1fr; }
  .contribute-aside { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
  .mine-summary { grid-column: 1 / -1; }
  .completion-panel { border-top: 1px solid var(--line); }
}
@media (max-width: 560px) {
  .writing-sheet { padding: 20px 18px 20px 26px; }
  .writing-sheet::before { left: 12px; }
  .writing-sheet::after { left: 15px; }
  .writing-head { flex-direction: column; gap: 8px; }
  .writing-head h2 { font-size: 30px; }
  .writing-actions { flex-direction: column; align-items: stretch; }
  .action-buttons { display: grid; grid-template-columns: 1fr 1fr; }
  .contribute-aside { grid-template-columns: 1fr; }
  .submission-stamp { top: 110px; right: 20px; width: 68px; height: 68px; font-size: 19px; }
}
@media (prefers-reduced-motion: reduce) {
  .is-sealed, .stamp-in-enter-active { animation: none; transition: none; }
  .completion-meter i { transition: none; }
}

/* ===== 记田投稿（重设计追加）：稿纸竖栏 · 墨量完成度 · 稿签表单 ===== */
.writing-sheet{background:
 repeating-linear-gradient(90deg,transparent 0 71px,rgba(52,71,79,.07) 71px 72px),
 linear-gradient(100deg,rgba(235,226,205,.36),transparent 18%),var(--paper-warm)}
.writing-sheet :deep(.el-form-item__label){position:relative;padding-left:12px;color:var(--ink);font-size:13px}
.writing-sheet :deep(.el-form-item__label)::before{content:"";position:absolute;left:0;top:5px;width:4px;height:14px;background:var(--cinnabar)}
.writing-sheet :deep(.el-input__wrapper),.writing-sheet :deep(.el-select__wrapper){background:rgba(253,250,241,.92);box-shadow:0 0 0 1px var(--line-strong) inset}
.writing-sheet :deep(.el-input__wrapper.is-focus),.writing-sheet :deep(.el-select__wrapper.is-focused){box-shadow:0 0 0 2px var(--green-deep) inset}
.writing-sheet :deep(.el-input__inner),.writing-sheet :deep(.el-textarea__inner){color:var(--ink)}
.writing-sheet :deep(.el-input__inner::placeholder),.writing-sheet :deep(.el-textarea__inner::placeholder){color:var(--ink-3)}
.content-field :deep(.el-textarea__inner){background-color:rgba(253,250,241,.92);background-image:repeating-linear-gradient(180deg,transparent 0 27px,rgba(52,71,79,.14) 27px 28px),repeating-linear-gradient(90deg,transparent 0 27px,rgba(52,71,79,.05) 27px 28px)}
.draft-state{color:var(--ink-3);font-size:11px}
.action-note span{color:var(--green-ink);font-size:11px;font-weight:600}
.action-note p{color:var(--ink-3);font-size:12px}
.completion-panel{padding:16px;border:1px solid var(--line-strong);background:rgba(253,250,241,.85);box-shadow:var(--shadow-soft)}
.completion-meter{position:relative;height:14px;border:1px solid var(--ink-3);background:repeating-linear-gradient(90deg,transparent 0 calc(10% - 1px),rgba(33,31,25,.35) calc(10% - 1px) 10%),var(--paper-deep);overflow:hidden}
.completion-meter i{background:linear-gradient(90deg,var(--ink-3),var(--green-deep) 70%,var(--gold-ink));transition:none}
.completion-list li{color:var(--ink-3);font-size:12.5px}
.completion-list li.optional{color:var(--ink-3)}
.completion-list li.done{color:var(--green-ink);font-weight:600}
.completion-list li>b{font-size:11px;color:var(--ink-3)}
.mine-summary small{color:rgba(253,250,241,.92);font-size:10px}
.mine-summary:focus-visible,.sd-refresh:focus-visible{outline:2px solid var(--cinnabar);outline-offset:2px}
.mine-item.status-3{opacity:1}
.mine-index{color:var(--ink-3);font-size:11px}
.mine-meta,.mine-kb{color:var(--ink-3);font-size:12px}
.mine-actions a{display:inline-flex;align-items:center;min-height:44px;color:var(--green-ink);font-weight:600}
.mine-actions :deep(.el-button){min-height:44px}
.sd-refresh{min-height:44px;padding:0 8px;color:var(--green-ink);font-size:12px;font-weight:600}
@media (prefers-reduced-motion:reduce){.draft-state i{animation:none}.mine-summary:hover{transform:none}}

</style>
