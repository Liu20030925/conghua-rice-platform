<template>
  <div class="page-container qa-page paper-page" v-fit>
    <ChapterRail no="04" title="问田" />
    <SceneBackdrop variant="station" />

    <PageBar kicker="AI ASSISTANT · 智能问答" title="稻香 AI 问答" mark="问"
      note="每条回答都附知识库来源 · 点「来源」可展开命中的原文片段"
      v-gather="{ dir: 'left', fx: 'fly' }">
      <template #desc>基于知识库回答，附溯源来源——知其然，更知其所以然</template>
      <template #tools>
        <button type="button" class="paper-tool" @click="moreOpen = true">知识延伸 <span aria-hidden="true">↗</span></button>
      </template>
    </PageBar>

    <el-card class="qa-card fx-card" v-gather="{ dir: 'up', fx: 'zoom', delay: 160 }" :body-style="{ padding: '0' }">
      <!-- 主题元素：挂在卷首两角的干稻穗，纸面下隐现谷粒水印 -->
      <svg class="qa-ear left" viewBox="0 0 60 150" aria-hidden="true">
        <path d="M30 0v34" class="string" />
        <path d="M30 34C28 70 26 104 22 140" class="stem" />
        <g class="grains">
          <ellipse cx="20" cy="52" rx="5" ry="11" transform="rotate(-22 20 52)" />
          <ellipse cx="34" cy="44" rx="5" ry="11" transform="rotate(14 34 44)" />
          <ellipse cx="18" cy="76" rx="5" ry="11" transform="rotate(-26 18 76)" />
          <ellipse cx="32" cy="68" rx="5" ry="11" transform="rotate(12 32 68)" />
          <ellipse cx="17" cy="100" rx="5" ry="11" transform="rotate(-24 17 100)" />
          <ellipse cx="30" cy="92" rx="5" ry="11" transform="rotate(10 30 92)" />
        </g>
      </svg>
      <svg class="qa-ear right" viewBox="0 0 60 150" aria-hidden="true">
        <path d="M30 0v30" class="string" />
        <path d="M30 30C32 66 34 100 38 136" class="stem" />
        <g class="grains">
          <ellipse cx="40" cy="48" rx="5" ry="11" transform="rotate(22 40 48)" />
          <ellipse cx="26" cy="40" rx="5" ry="11" transform="rotate(-14 26 40)" />
          <ellipse cx="42" cy="72" rx="5" ry="11" transform="rotate(26 42 72)" />
          <ellipse cx="28" cy="64" rx="5" ry="11" transform="rotate(-12 28 64)" />
          <ellipse cx="43" cy="96" rx="5" ry="11" transform="rotate(24 43 96)" />
        </g>
      </svg>

      <!-- 常问入口：插在田里的木牌，点一下「拔起」直接问 -->
      <div class="quick-row">
        <span class="qr-label mono">常问</span>
        <button v-for="(q, i) in quicks" :key="q" class="q-chip wood-tag" :class="{ pulled: pulledTag === q }"
          @click="quickAsk(q)"><i class="wt-nail" aria-hidden="true"></i>{{ q }}</button>
      </div>
      <div class="chat" ref="chatRef">
        <transition-group name="msg-pop">
          <div v-for="(m, i) in messages" :key="m.key ?? i" class="msg" :class="m.role">
            <div class="avatar-col" aria-hidden="true">
              <el-avatar v-if="m.role === 'assistant'" :size="40" :src="farmerImg" class="ai-avatar farmer" />
            </div>
            <div class="bubble" :class="{ 'cancelled-bubble': m.cancelled }">
              <div v-if="m.role === 'assistant'" style="white-space: pre-wrap">{{ m.content }}</div>
              <div v-else>{{ m.content }}</div>
              <div v-if="m.role === 'assistant' && m.citations?.length" class="citations">
                <span class="cite-label">来源 · 点开看依据</span>
                <button v-for="c in m.citations" :key="c.index" type="button" class="cite-chip"
                  :title="`查看《${c.title}》的命中片段`" @click="openCitation(c)">
                  <span class="cite-no">{{ c.index }}</span>《{{ c.title }}》
                </button>
              </div>
              <div v-if="m.role === 'assistant' && !m.cancelled" class="qa-footer">
                <el-tag size="small" type="warning">AI 生成</el-tag>
                <span class="disclaimer">内容由 AI 依据知识库生成，仅供科普参考，请以官方公开资料为准</span>
                <div class="feedback" v-if="m.qaId">
                  <el-button size="small" text @click="feedback(m.qaId, 1)">回答正确</el-button>
                  <el-button size="small" text @click="feedback(m.qaId, 2)">回答错误</el-button>
                  <el-button size="small" text @click="feedback(m.qaId, 3)">信息不全</el-button>
                </div>
              </div>
              <div v-if="m.role === 'assistant' && m.followups?.length" class="followup-row">
                <span class="fu-label">你可能还想问：</span>
                <button v-for="f in m.followups" :key="f" class="fu-chip" @click="quickAsk(f)">{{ f }}</button>
              </div>
            </div>
          </div>
        </transition-group>

        <!-- AI 思考中：农技员点头，头顶农具轮换，像在回想经验 -->
        <div v-if="loading" class="msg assistant typing-row">
          <div class="avatar-col" aria-hidden="true">
            <span class="tool-ring">
              <svg v-for="(t, ti) in tools" :key="t" class="tool-icon" :style="{ animationDelay: (ti * 0.9) + 's' }"
                viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">
                <path v-if="ti === 0" d="M5 19 15 9M13 4l7 7-3 3-7-7z" />
                <path v-else-if="ti === 1" d="M6 20 14 12M14 12c4-1 6-4 6-8-4 0-7 2-8 6" />
                <path v-else d="M7 9h10l-1.5 10h-7zM9 9V6a3 3 0 0 1 6 0v3" />
              </svg>
            </span>
            <el-avatar :size="40" :src="farmerImg" class="ai-avatar farmer nodding" />
          </div>
          <div class="bubble typing-bubble">
            <span class="dot"></span><span class="dot"></span><span class="dot"></span>
            <span class="typing-text">稻香小助手正在翻经验、查知识库…</span>
          </div>
        </div>
      </div>

      <div class="input-row ink-panel">
        <el-input v-model="question" placeholder="请输入关于从化香米的问题，如：香米为什么香？" size="large" clearable
          @keyup.enter="ask">
          <template #prefix>
            <span class="s-icon">
              <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                stroke-linecap="round">
                <circle cx="11" cy="11" r="7" />
                <path d="m20 20-3.5-3.5" />
              </svg>
            </span>
          </template>
        </el-input>
        <button type="button" class="mic-btn" :class="{ on: listening }" :title="listening ? '停止录音' : '语音提问'"
          @click="toggleMic" aria-label="语音提问">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
            stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <rect x="9" y="2" width="6" height="12" rx="3" />
            <path d="M5 10a7 7 0 0 0 14 0" />
            <path d="M12 19v3" />
          </svg>
          <span v-if="listening" class="mic-wave" aria-hidden="true"><i></i><i></i><i></i></span>
        </button>
        <el-button v-if="!loading" size="large" round class="ask-btn btn-ink" @click="ask">提 问</el-button>
        <el-button v-else size="large" round class="stop-btn" @click="stopAsk">
          <span class="stop-icon" aria-hidden="true"></span>停 止
        </el-button>
      </div>
    </el-card>

    <!-- 覆盖式侧栏：知识延伸入口 + 问答说明 -->
    <StageDrawer v-model="moreOpen" title="知识延伸" kicker="READ MORE · 延伸" theme="paper-drawer" handle="知识延伸">
      <section class="sd-sec">
        <p class="sd-sec-t">在百科里读得更深入</p>
        <router-link v-for="(e, i) in extensions" :key="e.title" to="/articles" class="sd-row ext" @click="moreOpen = false">
          <b>{{ String(i + 1).padStart(2, '0') }}</b>
          <span><strong>{{ e.title }}</strong><em style="font-style:normal;opacity:.75">{{ e.text }}</em></span>
          <em>{{ e.tag }} →</em>
        </router-link>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">怎么问</p>
        <p class="sd-note">问得具体，答得准确：可以问品种、产地、种植、储存、烹饪，也可以把题目里看不懂的词直接贴进来。每条回答下面都挂着「来源」，点开能看到命中的知识库原文；觉得答得不对，点「回答错误」会进入知识缺口记录，供后续补库。</p>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">继续</p>
        <button class="paper-tool primary" @click="$router.push('/articles')">去稻米百科 →</button>
        <button class="paper-tool" @click="$router.push('/search')">全站搜索 →</button>
      </section>
    </StageDrawer>

    <!-- 引用依据抽屉：点开看命中的原文片段与来源 -->
    <el-drawer v-model="citationVisible" title="这条回答的依据" direction="rtl" size="440px"
      class="cite-drawer" :append-to-body="true">
      <div v-if="citation" class="cite-body">
        <div class="cite-head">
          <span class="cite-index">【{{ citation.index }}】</span>
          <h3 class="font-display">{{ citation.title }}</h3>
        </div>
        <p v-if="citation.sourceUnit" class="cite-unit">{{ citation.sourceUnit }}</p>
        <p v-if="citation.snippet" class="cite-snippet">{{ citation.snippet }}</p>
        <p v-else class="cite-empty">这条引用来自知识库文档，暂未取到原文片段。</p>
        <a v-if="safeUrl(citation.sourceUrl)" :href="safeUrl(citation.sourceUrl)" target="_blank" rel="noopener" class="cite-link">
          查看原始来源 ↗
        </a>
        <p class="cite-note">
          回答由 AI 依据该段知识生成，原句与表述仍以知识库文档为准。
        </p>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus/es/components/message/index'
import { qaAsk, qaFeedback, qaFollowups } from '../api'
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'
import SceneBackdrop from '../components/SceneBackdrop.vue'
import StageDrawer from '../components/StageDrawer.vue'
import farmerImg from '../assets/farmer.webp'

const moreOpen = ref(false)

/* 田埂上的农技员：思考时头顶轮换的三件农具（锄 / 镰 / 桶） */
const tools = ['hoe', 'sickle', 'bucket']
/* 快捷木牌「拔起」动效：点击后短暂抬起再落下 */
const pulledTag = ref('')

const route = useRoute()

const messages = ref([])
const question = ref('')
const loading = ref(false)
const chatRef = ref(null)
const abortCtrl = ref(null)
let msgKey = 0
/* 打字机流式输出：回答逐字打出，长文约 2s 内落定 */
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
let typeTimers = []
const typeOut = (msg, text) => {
  if (reduced || !text) { msg.content = text || ''; scrollBottom(); return }
  msg.content = ''
  const total = text.length
  const duration = Math.min(2000, 500 + total * 6)
  const steps = Math.max(24, Math.ceil(duration / 24))
  const per = Math.ceil(total / steps)
  let i = 0
  const timer = setInterval(() => {
    i += per
    msg.content = text.slice(0, i)
    if (i >= total) {
      msg.content = text
      clearInterval(timer)
      typeTimers = typeTimers.filter((t) => t !== timer)
      scrollBottom()
    }
  }, 24)
  typeTimers.push(timer)
  scrollBottom()
}

/* 快捷提问：点一下直接问 */
const quicks = ['从化香米为什么香？', '香米怎么煮更好吃？', '香米如何储存不变质？', '早造稻和晚造稻有什么区别？']
const quickAsk = (q) => {
  pulledTag.value = q
  setTimeout(() => { if (pulledTag.value === q) pulledTag.value = '' }, 180)
  question.value = q
  ask()
}

/* 知识延伸（静态推荐，链到百科列表） */
const extensions = [
  { tag: '品种', cls: 'c0', title: '从化香米从哪来', text: '丝苗米血统 + 流溪河山水，一篇看懂品种来路。' },
  { tag: '烹饪', cls: 'c1', title: '煮饭的水米诀窍', text: '不同香米的吸水率不同，火候和比例都有讲究。' },
  { tag: '选购', cls: 'c2', title: '真假香米怎么辨', text: '看产地标识、闻香气、试蒸煮，三步避开调香米。' }
]

/* 引用依据：点开抽屉看命中片段 */
const citation = ref(null)
const citationVisible = ref(false)
const openCitation = (c) => { citation.value = c; citationVisible.value = true }
// 只放行 http/https：知识库若录入了 javascript: 之类的地址，点在抽屉里也不会执行
const safeUrl = (u) => (typeof u === 'string' && /^https?:\/\//i.test(u) ? u : '')

const scrollBottom = async () => {
  await nextTick()
  if (chatRef.value) chatRef.value.scrollTo({ top: chatRef.value.scrollHeight, behavior: 'smooth' })
}

const ask = async () => {
  if (loading.value) return
  if (!question.value.trim()) return ElMessage.warning('请输入问题')
  const q = question.value
  messages.value.push({ key: ++msgKey, role: 'user', content: q })
  question.value = ''
  loading.value = true
  abortCtrl.value = new AbortController()
  scrollBottom()
  try {
    const res = await qaAsk(q, abortCtrl.value.signal)
    const msg = {
      key: ++msgKey,
      role: 'assistant',
      content: '',
      citations: res.citations,
      qaId: res.qaId,
      degraded: res.degraded
    }
    messages.value.push(msg)
    typeOut(msg, res.answer)
    /* 智能追问链：回答底部生成 3 个延伸问题 */
    qaFollowups(q).then(fs => {
      if (fs?.length) {
        msg.followups = fs
        scrollBottom()
      }
    }).catch(() => {})
  } catch (e) {
    /* 用户主动停止：标记为已取消，问题放回输入框方便修改后重问 */
    if (e?.code === 'ERR_CANCELED' || e?.name === 'CanceledError' || e?.name === 'AbortError') {
      messages.value.push({ key: ++msgKey, role: 'assistant', content: '已停止本次回答。', cancelled: true })
      question.value = q
    }
  } finally {
    loading.value = false
    abortCtrl.value = null
    scrollBottom()
  }
}

/* 停止回答：取消进行中的请求 */
const stopAsk = () => {
  abortCtrl.value?.abort()
}

const feedback = async (qaId, fb) => {
  await qaFeedback({ qaId, feedback: fb })
  ElMessage.success('感谢反馈')
}

/* ---- 语音提问：浏览器 Speech API，识别结果填入输入框，可编辑后再发送 ---- */
const listening = ref(false)
let recognition = null
const SpeechRec = window.SpeechRecognition || window.webkitSpeechRecognition

const toggleMic = () => {
  if (!SpeechRec) return ElMessage.warning('当前浏览器不支持语音识别，请使用 Chrome / Edge 浏览器')
  if (listening.value) { recognition?.stop(); return }
  recognition = new SpeechRec()
  recognition.lang = 'zh-CN'
  recognition.interimResults = true
  recognition.continuous = false
  let finalText = ''
  recognition.onresult = (e) => {
    let interim = ''
    for (const r of e.results) {
      if (r.isFinal) finalText += r[0].transcript
      else interim += r[0].transcript
    }
    question.value = (finalText + interim).trim()
  }
  recognition.onend = () => { listening.value = false }
  recognition.onerror = (e) => {
    listening.value = false
    ElMessage.error(e.error === 'not-allowed' ? '请在浏览器中允许麦克风权限' : '语音识别失败，请重试')
  }
  recognition.start()
  listening.value = true
  ElMessage.success('正在聆听，请说出你的问题…')
}

onBeforeUnmount(() => { try { recognition?.abort?.() } catch { /* ignore */ } typeTimers.forEach(clearInterval); typeTimers = [] })

onMounted(() => {
  messages.value.push({ key: ++msgKey, role: 'assistant', content: '你好，我是从化香米知识科普助手，请问有什么可以帮你？' })
  /* 支持从文章划重点等页面带问题直达 */
  const q = route.query.q
  if (q) {
    question.value = String(q)
    ask()
  }
})
</script>

<style scoped>
/* ============ 宣纸工作台 · 问答 ============ */
.qa-page { --field-accent: var(--green-deep); }
.qa-card { position: relative; overflow: hidden; }

/* 卷首干稻穗：纸感页上的实物押角 */
.qa-ear { position: absolute; top: -6px; width: 44px; height: 110px; z-index: 2; pointer-events: none; opacity: .8; }
.qa-ear.left { left: 10px; transform: rotate(4deg); }
.qa-ear.right { right: 10px; transform: rotate(-5deg); }
.qa-ear .string { stroke: var(--line-strong); stroke-width: 1.4; fill: none; }
.qa-ear .stem { stroke: var(--green-deep); stroke-width: 1.6; fill: none; }
.qa-ear .grains ellipse { fill: rgba(143, 106, 44, .34); stroke: rgba(85, 64, 26, .5); stroke-width: .8; }
.qa-ear.right .grains ellipse { fill: rgba(91, 115, 83, .3); stroke: rgba(61, 81, 56, .5); }

/* 常问木牌：浅木色田签，钉在纸卷上 */
.quick-row {
  position: relative; z-index: 1;
  display: flex; align-items: center; gap: 8px;
  padding: 12px 64px; overflow-x: auto;
  border-bottom: 1px solid var(--line);
  background: linear-gradient(180deg, rgba(143, 106, 44, .06), transparent);
}
.quick-row::-webkit-scrollbar { display: none; }
.qr-label { flex: none; color: var(--muted); font-size: 9.5px; letter-spacing: .2em; margin-right: 2px; }
.q-chip {
  flex: none; position: relative; min-height: 36px; padding: 0 14px 0 20px;
  border: 1px solid rgba(85, 64, 26, .4); border-radius: 2px;
  background:
    repeating-linear-gradient(92deg, rgba(85, 64, 26, .08) 0 2px, transparent 2px 9px),
    linear-gradient(180deg, #e8d7b4, #d9c39a);
  color: #4a3a20; font-size: 12px; cursor: pointer;
  box-shadow: 0 2px 0 rgba(85, 64, 26, .28), 0 6px 12px -8px rgba(33, 31, 25, .5);
  transition: transform .18s var(--ease-out), box-shadow .18s ease;
}
.q-chip:hover { transform: translateY(-2px); box-shadow: 0 4px 0 rgba(85, 64, 26, .28), 0 10px 16px -8px rgba(33, 31, 25, .5); }
.q-chip.pulled { animation: tag-pull .18s var(--ease-out); }
@keyframes tag-pull {
  0% { transform: translateY(0); }
  50% { transform: translateY(-3px); }
  100% { transform: translateY(0); }
}
.wt-nail { position: absolute; left: 7px; top: 50%; width: 5px; height: 5px; margin-top: -2.5px; border-radius: 50%; background: #6b4a2b; box-shadow: 0 0 0 1px rgba(253, 250, 241, .7); }

/* 聊天区：稿纸横格 + 谷粒水印，高度随卡片伸缩，在卡内自滚动 */
.chat {
  flex: 1; height: auto; min-height: 220px;
  overflow-y: auto; padding: 20px 26px 10px;
  background:
    url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 160 520' fill='none'%3E%3Cpath d='M84 8C78 96 74 188 66 268C60 330 52 402 40 508' stroke='%238f6a2c' stroke-opacity='.14' stroke-width='2.2'/%3E%3Cg stroke='%238f6a2c' stroke-opacity='.12' stroke-width='1.5' fill='%238f6a2c' fill-opacity='.05'%3E%3Cellipse cx='66' cy='40' rx='7' ry='16' transform='rotate(-24 66 40)'/%3E%3Cellipse cx='92' cy='30' rx='7' ry='16' transform='rotate(16 92 30)'/%3E%3Cellipse cx='62' cy='76' rx='7' ry='16' transform='rotate(-26 62 76)'/%3E%3Cellipse cx='90' cy='66' rx='7' ry='16' transform='rotate(14 90 66)'/%3E%3Cellipse cx='58' cy='112' rx='7' ry='16' transform='rotate(-24 58 112)'/%3E%3Cellipse cx='86' cy='102' rx='7' ry='16' transform='rotate(12 86 102)'/%3E%3Cellipse cx='56' cy='148' rx='7' ry='16' transform='rotate(-22 56 148)'/%3E%3Cellipse cx='82' cy='138' rx='7' ry='16' transform='rotate(10 82 138)'/%3E%3C/g%3E%3C/svg%3E") center 40px / 150px auto no-repeat,
    radial-gradient(rgba(143, 106, 44, .05) 1px, transparent 1.4px),
    repeating-linear-gradient(180deg, transparent 0 31px, rgba(33, 31, 25, .075) 31px 32px);
  background-size: 150px auto, 26px 26px, auto;
  border-left: 1px solid rgba(166, 51, 31, .18);
  box-shadow: inset 14px 0 24px -22px rgba(166, 51, 31, .5);
}
/* 一屏：问答卡吃掉书眉以下的全部高度，聊天区在卡内自滚动；矮屏由 v-fit 整体等比缩小，
   不再按视口高度改聊天区高度 */
.paper-page { padding-bottom: 20px; }
.qa-card { flex: 1; min-height: 0; display: flex; flex-direction: column; }
.qa-card > :deep(.el-card__body) { flex: 1; display: flex; flex-direction: column; min-height: 0; }
/* 墨绿输入台：金铜麦克风 + 金底提问钮，参考深绿金穗版 */
.input-row.ink-panel {
  background: linear-gradient(160deg, #26382a, #1c2b1f 80%);
  border: 1px solid #3d5438;
  outline: 1px solid rgba(143, 106, 44, .35);
  outline-offset: 2px;
  padding: 10px 12px;
}
.input-row.ink-panel :deep(.el-input__wrapper) { background: rgba(250, 246, 234, .95); box-shadow: 0 0 0 1px rgba(85, 64, 26, .4) inset; }
.input-row.ink-panel .mic-btn { color: #e3c894; border-color: rgba(227, 200, 148, .5); background: transparent; }
.input-row.ink-panel .mic-btn.on { color: #f2c1a8; border-color: #c46a4a; }
.input-row.ink-panel .ask-btn.btn-ink {
  --el-button-bg-color: #e3c894; --el-button-border-color: #e3c894; --el-button-text-color: #1c2b1f;
  --el-button-hover-bg-color: #f0dcb0; --el-button-hover-border-color: #f0dcb0; --el-button-hover-text-color: #1c2b1f;
  font-weight: 600;
}
.quick-row .tag-pull { box-shadow: 0 0 0 1px rgba(143, 106, 44, .4) inset; }
.msg { margin-bottom: 18px; display: flex; gap: 10px; align-items: flex-start; }
.msg.user { justify-content: flex-end; }
.msg-pop-enter-active { transition: opacity .3s var(--ease-out), transform .34s var(--ease-out); }
.msg-pop-enter-from { opacity: 0; transform: translateY(18px) scale(.97); }
.avatar-col { position: relative; flex: none; }
/* 草帽檐环：编织纹压在头像外圈 */
.avatar-col::before {
  content: ""; position: absolute; inset: -5px; border-radius: 50%;
  background: repeating-conic-gradient(from 0deg, rgba(143, 106, 44, .55) 0 5deg, rgba(232, 215, 180, .9) 5deg 10deg);
  -webkit-mask-image: radial-gradient(circle, transparent 0 64%, #000 65% 100%);
  mask-image: radial-gradient(circle, transparent 0 64%, #000 65% 100%);
  pointer-events: none;
}
.msg.user .avatar-col::before { display: none; }
.ai-avatar.farmer { border: 2px solid var(--paper-warm); background: var(--green-soft); box-shadow: 0 0 0 1px var(--line-strong); transform-origin: 50% 90%; }
.ai-avatar.nodding { animation: farmer-nod 1.1s ease-in-out infinite; }
@keyframes farmer-nod { 0%, 100% { transform: rotate(0); } 30% { transform: rotate(4deg) translateY(1px); } 60% { transform: rotate(-2deg); } }
.tool-ring { position: absolute; left: 50%; top: -24px; width: 20px; height: 20px; margin-left: -10px; color: var(--gold-ink); pointer-events: none; }
.tool-icon { position: absolute; inset: 0; width: 20px; height: 20px; opacity: 0; animation: tool-cycle 2.7s ease-in-out infinite; }
@keyframes tool-cycle { 0%, 28% { opacity: 0; transform: translateY(3px); } 10%, 20% { opacity: 1; transform: translateY(0); } 33%, 100% { opacity: 0; transform: translateY(-3px); } }

/* 气泡：助手=宣纸笺（右下角微卷），用户=墨绿笺 */
.bubble { max-width: 80%; padding: 12px 16px; border-radius: 2px 10px 10px 2px; font-size: 14px; line-height: 1.8; }
.msg.assistant .bubble {
  position: relative;
  background: linear-gradient(160deg, rgba(253, 250, 241, .96), rgba(241, 230, 203, .9));
  border: 1px solid var(--line); border-left: 3px solid var(--green-deep);
  color: var(--ink);
  box-shadow: 2px 2px 0 rgba(33, 31, 25, .08), 0 10px 20px -16px rgba(33, 31, 25, .6);
}
.msg.assistant .bubble::after {
  content: ""; position: absolute; right: 0; bottom: 0; width: 16px; height: 16px;
  background: linear-gradient(315deg, transparent 46%, rgba(143, 106, 44, .3) 50%, rgba(253, 250, 241, .95) 66%, rgba(241, 230, 203, .95) 100%);
  clip-path: polygon(100% 0, 0 100%, 100% 100%);
  transform: rotate(180deg);
  border-radius: 0 0 8px 0;
  pointer-events: none;
}
.msg.user .bubble {
  background: var(--green-deep); color: var(--paper-warm);
  border-radius: 10px 2px 2px 10px;
  box-shadow: 2px 2px 0 rgba(33, 31, 25, .16);
}
.cancelled-bubble { opacity: .7; border-left-color: var(--muted) !important; }
.citations { margin-top: 10px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.cite-label { color: var(--muted); font-size: 10px; letter-spacing: .12em; }
.cite-chip {
  display: inline-flex; align-items: center; gap: 6px;
  min-height: 32px; padding: 0 10px;
  border: 1px solid var(--line-strong); border-radius: 2px;
  background: rgba(250, 246, 234, .8); color: var(--ink-2);
  font-size: 11.5px; cursor: pointer;
  transition: border-color .2s, color .2s, transform .2s;
}
.cite-chip:hover { border-color: var(--cinnabar); color: var(--cinnabar-deep); transform: translateY(-1px); }
.cite-no { font-family: var(--mono); font-size: 10px; line-height: 16px; min-width: 16px; text-align: center; background: var(--cinnabar); color: var(--paper-warm); }
.qa-footer { margin-top: 8px; font-size: 12px; color: var(--muted); display: flex; align-items: center; flex-wrap: wrap; gap: 6px; }
.disclaimer { font-size: 10.5px; }
.feedback { display: flex; gap: 2px; }
.followup-row { margin-top: 10px; display: flex; align-items: center; gap: 7px; flex-wrap: wrap; }
.fu-label { color: var(--muted); font-size: 10.5px; }
.fu-chip {
  min-height: 30px; padding: 0 12px; border: 1px dashed var(--line-strong); border-radius: 999px;
  background: transparent; color: var(--green-deep); font-size: 11.5px; cursor: pointer;
  transition: background .2s, border-color .2s;
}
.fu-chip:hover { background: var(--green-soft); border-style: solid; }
.followup-row .fu-chip { animation: fu-in .3s var(--ease-out) both; }
.followup-row .fu-chip:nth-child(2) { animation-delay: .05s; }
.followup-row .fu-chip:nth-child(3) { animation-delay: .1s; }
.followup-row .fu-chip:nth-child(4) { animation-delay: .15s; }
@keyframes fu-in { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: none; } }
.typing-bubble { display: flex; align-items: center; gap: 6px; }
.dot { width: 7px; height: 7px; border-radius: 50%; background: var(--green); animation: dot-bounce 1.2s ease-in-out infinite; }
.dot:nth-child(2) { animation-delay: .15s; }
.dot:nth-child(3) { animation-delay: .3s; }
@keyframes dot-bounce { 0%, 100% { transform: translateY(0); opacity: .5; } 50% { transform: translateY(-4px); opacity: 1; } }
.typing-text { color: var(--muted); font-size: 12px; margin-left: 4px; }

/* 输入区：纸卷压脚的一条墨线 */
.input-row {
  position: relative; z-index: 1;
  display: flex; gap: 12px; padding: 14px 18px;
  border-top: 2px solid var(--ink);
  background: rgba(250, 246, 234, .9);
}
.s-icon { display: inline-flex; color: var(--muted); align-items: center; }
.mic-btn {
  position: relative; flex: none; width: 46px; height: 46px; border-radius: 50%;
  display: flex; align-items: center; justify-content: center; cursor: pointer;
  border: 1px solid var(--line-strong); background: rgba(253, 250, 241, .9); color: var(--ink-2);
  transition: border-color .2s, color .2s, background .2s, transform .2s;
}
.mic-btn:hover { border-color: var(--cinnabar); color: var(--cinnabar-deep); transform: translateY(-1px); }
.mic-btn.on { border-color: var(--cinnabar); background: var(--cinnabar); color: var(--paper-warm); }
.mic-wave { position: absolute; right: -26px; display: flex; gap: 3px; align-items: flex-end; height: 18px; }
.mic-wave i { width: 3px; background: var(--cinnabar); animation: mic-bar .9s ease-in-out infinite; }
.mic-wave i:nth-child(1) { height: 8px; animation-delay: 0s; }
.mic-wave i:nth-child(2) { height: 15px; animation-delay: .15s; }
.mic-wave i:nth-child(3) { height: 10px; animation-delay: .3s; }
@keyframes mic-bar { 0%, 100% { transform: scaleY(.5); } 50% { transform: scaleY(1); } }
.ask-btn.el-button {
  --el-button-bg-color: var(--green-deep); --el-button-border-color: var(--green-deep);
  --el-button-text-color: var(--paper-warm); --el-button-hover-bg-color: var(--green);
  --el-button-hover-border-color: var(--green); --el-button-hover-text-color: var(--paper-warm);
  letter-spacing: .2em; font-weight: 600;
}
.stop-btn.el-button { letter-spacing: .15em; display: inline-flex; align-items: center; gap: 8px; }
.stop-icon { width: 10px; height: 10px; border-radius: 1px; background: currentColor; display: inline-block; }

/* 引用抽屉（append-to-body，需自带纸感） */
.cite-drawer { --el-drawer-bg-color: var(--paper-warm); }
.cite-body { display: flex; flex-direction: column; gap: 10px; }
.cite-head { display: flex; align-items: baseline; gap: 8px; }
.cite-head h3 { margin: 0; font-size: 20px; color: var(--ink); line-height: 1.5; }
.cite-index { color: var(--cinnabar); font-family: var(--mono); }
.cite-unit { margin: 0; color: var(--muted); font-size: 11px; letter-spacing: .08em; }
.cite-snippet {
  margin: 0; padding: 14px 16px;
  border: 1px solid var(--line); border-left: 3px solid var(--gold-ink);
  background: rgba(241, 230, 203, .5);
  font-size: 13px; line-height: 1.95; color: var(--ink-2);
}
.cite-empty { color: var(--muted); font-size: 12.5px; }
.cite-link { min-height: 40px; display: inline-flex; align-items: center; font-size: 12.5px; color: var(--green-deep); }
.cite-note { margin: 6px 0 0; padding-top: 10px; border-top: 1px dashed var(--line); font-size: 11.5px; color: var(--muted); line-height: 1.8; }

@media (max-width: 768px) {
  .quick-row { padding: 10px 14px; }
  .qa-ear { display: none; }
  .chat { padding: 14px 14px 8px; }
  .bubble { max-width: 92%; }
  .input-row { flex-wrap: wrap; }
}
@media (prefers-reduced-motion: reduce) {
  .ai-avatar.farmer, .ai-avatar.nodding, .tool-icon, .dot, .q-chip.pulled, .mic-wave i { animation: none; }
  .msg-pop-enter-active { transition: none; }
}

/* ===== 茶席对谈（重设计追加）：笺纸气泡 · 脚注签来源 · 案头输入 ===== */
.qa-card{border:1px solid var(--line-strong);box-shadow:var(--shadow-hover),inset 0 0 0 6px var(--paper),inset 0 0 0 7px var(--line)}
.quick-row{background:linear-gradient(180deg,rgba(143,106,44,.1),rgba(250,246,234,.4));border-bottom:1px dashed var(--line-strong)}
.qr-label{color:var(--gold-ink);font-size:11px;font-weight:600}
.q-chip{min-height:44px;font-size:12.5px}
.q-chip:focus-visible,.cite-chip:focus-visible,.fu-chip:focus-visible,.mic-btn:focus-visible{outline:2px solid var(--cinnabar);outline-offset:2px}
.msg.assistant .bubble{outline:1px solid rgba(61,81,56,.28);outline-offset:-6px;padding:16px 20px}
.msg.user .bubble{outline:1px solid rgba(250,246,234,.35);outline-offset:-6px;padding:14px 18px}
.cancelled-bubble{opacity:1;color:var(--ink-3)}
.citations{margin-top:14px;padding-top:10px;border-top:1px dashed var(--line-strong)}
.cite-label{color:var(--gold-ink);font-size:11px;font-weight:600}
.cite-chip{min-height:44px;padding:4px 12px;background:var(--gold-soft);border-color:rgba(85,64,26,.55);color:var(--ink-2);font-size:12px;box-shadow:0 2px 0 rgba(85,64,26,.25)}
.cite-chip:nth-child(odd){transform:rotate(-.6deg)}
.cite-chip:nth-child(even){transform:rotate(.6deg)}
.cite-chip:hover{transform:translateY(-2px) rotate(0)}
.cite-no{background:var(--cinnabar-deep);padding:1px 5px}
.qa-footer{color:var(--ink-3)}
.disclaimer{font-size:11px;color:var(--ink-3)}
.qa-footer :deep(.el-tag){--el-tag-bg-color:var(--gold-soft);--el-tag-border-color:var(--gold-ink);--el-tag-text-color:var(--gold-ink);font-weight:600}
.feedback :deep(.el-button){min-height:44px;padding:0 10px;color:var(--green-deep);font-size:12px}
.fu-label{color:var(--ink-3);font-size:11.5px}
.fu-chip{min-height:44px;padding:4px 14px;color:var(--green-ink);font-size:12px;background:rgba(250,246,234,.75)}
.typing-bubble{animation:tea-breathe 2.4s ease-in-out infinite;transform-origin:left center}
@keyframes tea-breathe{0%,100%{opacity:.82;transform:scale(.995)}50%{opacity:1;transform:scale(1.005)}}
.typing-text{color:var(--ink-3);font-size:12.5px}
.dot{background:var(--green-deep)}
.input-row.ink-panel{border-top:4px solid #141f16;box-shadow:inset 0 1px 0 rgba(227,200,148,.55),inset 0 10px 18px -14px rgba(0,0,0,.8)}
.input-row.ink-panel :deep(.el-input__wrapper){min-height:48px}
.input-row.ink-panel :deep(.el-input__inner){color:var(--ink);font-size:15px}
.input-row.ink-panel :deep(.el-input__inner::placeholder){color:var(--ink-3)}
.ask-btn.el-button,.stop-btn.el-button{min-height:48px;padding-inline:26px}
.cite-link{min-height:44px;color:var(--green-ink);font-weight:600}
.cite-unit,.cite-empty,.cite-note{color:var(--ink-3);font-size:12px}
.cite-index{color:var(--cinnabar-deep);font-weight:700}
@media (max-width:768px){.msg.assistant .bubble,.msg.user .bubble{padding:13px 15px}.input-row{gap:8px}.ask-btn.el-button,.stop-btn.el-button{flex:1}}
@media (prefers-reduced-motion:reduce){.typing-bubble,.cite-chip{animation:none;transform:none;transition:none}}

</style>