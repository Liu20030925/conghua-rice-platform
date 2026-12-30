<template>
  <div class="qa-page" :class="{ empty: isEmpty }">
    <!-- 主流 AI 顶栏：产品名 + 工具入口，一条窄带 -->
    <header class="qa-top">
      <div class="qa-brand">
        <span class="rice-orb sm" aria-hidden="true">
          <svg viewBox="0 0 48 48"><path class="orb-stem" d="M24 44C23 32 23 20 24 8"/><g class="orb-grains">
            <ellipse cx="17" cy="14" rx="3.4" ry="6.4" transform="rotate(-26 17 14)"/><ellipse cx="31" cy="12" rx="3.4" ry="6.4" transform="rotate(24 31 12)"/>
            <ellipse cx="16" cy="24" rx="3.4" ry="6.4" transform="rotate(-28 16 24)"/><ellipse cx="32" cy="22" rx="3.4" ry="6.4" transform="rotate(26 32 22)"/>
            <ellipse cx="17" cy="34" rx="3.4" ry="6.4" transform="rotate(-24 17 34)"/><ellipse cx="31" cy="32" rx="3.4" ry="6.4" transform="rotate(22 31 32)"/>
          </g></svg>
        </span>
        <div class="qa-brand-text">
          <strong>稻香 AI 问答</strong>
          <span>基于知识库回答 · 附溯源来源</span>
        </div>
      </div>
      <button type="button" class="top-tool" @click="moreOpen = true">知识延伸 <span aria-hidden="true">↗</span></button>
    </header>

    <!-- 对话区：独立滚动 -->
    <div class="chat">
      <div class="chat-col" ref="chatRef">
        <!-- 空状态：居中问候 + 建议卡 -->
        <div v-if="isEmpty" class="qa-hero">
          <span class="rice-orb lg" aria-hidden="true">
            <svg viewBox="0 0 48 48"><path class="orb-stem" d="M24 44C23 32 23 20 24 8"/><g class="orb-grains">
              <ellipse cx="17" cy="14" rx="3.4" ry="6.4" transform="rotate(-26 17 14)"/><ellipse cx="31" cy="12" rx="3.4" ry="6.4" transform="rotate(24 31 12)"/>
              <ellipse cx="16" cy="24" rx="3.4" ry="6.4" transform="rotate(-28 16 24)"/><ellipse cx="32" cy="22" rx="3.4" ry="6.4" transform="rotate(26 32 22)"/>
              <ellipse cx="17" cy="34" rx="3.4" ry="6.4" transform="rotate(-24 17 34)"/><ellipse cx="31" cy="32" rx="3.4" ry="6.4" transform="rotate(22 31 32)"/>
            </g></svg>
          </span>
          <h1>你好，我是稻香 AI</h1>
          <p>问我关于从化香米的品种、产地、种植、储存与烹饪，每条回答都附知识库出处。</p>
          <div class="suggest-grid">
            <button v-for="(q, i) in quicks" :key="q" type="button" class="suggest-card" @click="quickAsk(q)">
              <span class="sc-badge" aria-hidden="true">{{ ['香', '煮', '存', '季'][i] }}</span>
              <span class="sc-text">{{ q }}</span>
              <span class="sc-arrow" aria-hidden="true">↗</span>
            </button>
          </div>
        </div>

        <!-- 对话态 -->
        <template v-else>
          <div v-for="(m, i) in visibleMessages" :key="m.key ?? i" class="msg" :class="m.role">
            <template v-if="m.role === 'user'">
              <div class="user-bubble">{{ m.content }}</div>
            </template>
            <template v-else>
              <span class="rice-orb" aria-hidden="true">
                <svg viewBox="0 0 48 48"><path class="orb-stem" d="M24 44C23 32 23 20 24 8"/><g class="orb-grains">
                  <ellipse cx="17" cy="14" rx="3.4" ry="6.4" transform="rotate(-26 17 14)"/><ellipse cx="31" cy="12" rx="3.4" ry="6.4" transform="rotate(24 31 12)"/>
                  <ellipse cx="16" cy="24" rx="3.4" ry="6.4" transform="rotate(-28 16 24)"/><ellipse cx="32" cy="22" rx="3.4" ry="6.4" transform="rotate(26 32 22)"/>
                  <ellipse cx="17" cy="34" rx="3.4" ry="6.4" transform="rotate(-24 17 34)"/><ellipse cx="31" cy="32" rx="3.4" ry="6.4" transform="rotate(22 31 32)"/>
                </g></svg>
              </span>
              <div class="ai-body">
                <div class="ai-name">稻香 AI <span class="ai-tag">AI 生成</span></div>
                <div class="ai-text md" :class="{ 'cancelled-text': m.cancelled }" v-html="renderMd(m.content)"></div>

                <div v-if="m.citations?.length" class="citations">
                  <span class="cite-label">来源</span>
                  <button v-for="c in m.citations" :key="c.index" type="button" class="cite-chip"
                    :title="`查看《${c.title}》的命中片段`" @click="openCitation(c)">
                    <span class="cite-no">{{ c.index }}</span>{{ c.title }}
                  </button>
                </div>

                <div v-if="!m.cancelled" class="msg-actions">
                  <button type="button" class="act-btn" @click="copyAnswer(m.content)" title="复制回答" aria-label="复制回答">
                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="9" y="9" width="12" height="12" rx="2"/><path d="M5 15V5a2 2 0 0 1 2-2h10"/></svg>
                    复制
                  </button>
                  <template v-if="m.qaId">
                    <button type="button" class="act-btn" @click="feedback(m.qaId, 1)">回答正确</button>
                    <button type="button" class="act-btn" @click="feedback(m.qaId, 2)">回答错误</button>
                    <button type="button" class="act-btn" @click="feedback(m.qaId, 3)">信息不全</button>
                  </template>
                </div>

                <div v-if="m.followups?.length" class="followup-row">
                  <button v-for="f in m.followups" :key="f" type="button" class="fu-chip" @click="quickAsk(f)">{{ f }}</button>
                </div>
              </div>
            </template>
          </div>

          <!-- 思考中 -->
          <div v-if="loading" class="msg assistant typing-row">
            <span class="rice-orb thinking" aria-hidden="true">
              <svg viewBox="0 0 48 48"><path class="orb-stem" d="M24 44C23 32 23 20 24 8"/><g class="orb-grains">
                <ellipse cx="17" cy="14" rx="3.4" ry="6.4" transform="rotate(-26 17 14)"/><ellipse cx="31" cy="12" rx="3.4" ry="6.4" transform="rotate(24 31 12)"/>
                <ellipse cx="16" cy="24" rx="3.4" ry="6.4" transform="rotate(-28 16 24)"/><ellipse cx="32" cy="22" rx="3.4" ry="6.4" transform="rotate(26 32 22)"/>
                <ellipse cx="17" cy="34" rx="3.4" ry="6.4" transform="rotate(-24 17 34)"/><ellipse cx="31" cy="32" rx="3.4" ry="6.4" transform="rotate(22 31 32)"/>
              </g></svg>
            </span>
            <div class="ai-body">
              <div class="ai-name">稻香 AI</div>
              <div class="typing-line">
                <span class="dots" aria-hidden="true"><i></i><i></i><i></i></span>
                <span>正在翻阅档案…{{ waitSec > 2 ? ` 已等待 ${waitSec} 秒，深度检索约需 20 秒` : '' }}</span>
              </div>
            </div>
          </div>
        </template>
      </div>
    </div>

    <!-- 输入区：固定对话列底部 -->
    <div class="composer-wrap">
      <div class="composer" :class="{ listening }">
        <el-input v-model="question" type="textarea" :autosize="{ minRows: 1, maxRows: 6 }" resize="none"
          placeholder="问问从化香米，如：香米为什么香？" class="composer-input"
          @keydown="onComposerKeydown" />
        <div class="composer-bar">
          <div class="composer-tools">
            <button type="button" class="tool-btn mic-btn" :class="{ on: listening }" :title="listening ? '停止录音' : '语音提问'"
              @click="toggleMic" aria-label="语音提问">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <rect x="9" y="2" width="6" height="12" rx="3" />
                <path d="M5 10a7 7 0 0 0 14 0" />
                <path d="M12 19v3" />
              </svg>
              <span v-if="listening" class="mic-wave" aria-hidden="true"><i></i><i></i><i></i></span>
            </button>
            <span v-if="listening" class="listening-tip">正在聆听…</span>
          </div>
          <button v-if="!loading" type="button" class="send-btn" :disabled="!question.trim()" @click="ask" aria-label="发送" title="发送">
            <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 19V5"/><path d="m5 12 7-7 7 7"/></svg>
          </button>
          <button v-else type="button" class="send-btn stop" @click="stopAsk" aria-label="停止回答" title="停止回答">
            <span class="stop-icon" aria-hidden="true"></span>
          </button>
        </div>
      </div>
      <p class="composer-note">内容由 AI 依据知识库生成，仅供科普参考，请以官方公开资料为准 · Enter 发送，Shift + Enter 换行</p>
    </div>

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
import { ref, computed, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus/es/components/message/index'
import { qaAsk, qaFeedback, qaFollowups } from '../api'
import StageDrawer from '../components/StageDrawer.vue'

const moreOpen = ref(false)

const route = useRoute()

const messages = ref([])
const question = ref('')
const loading = ref(false)
const waitSec = ref(0)
let waitTimer = null
const chatRef = ref(null)
const abortCtrl = ref(null)
let msgKey = 0
/* 打字机流式输出：回答逐字打出，长文约 2s 内落定 */
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
let typeTimers = []

/* 轻量 Markdown 渲染：先转义再处理加粗/标题/列表/段落，防 XSS */
const renderMd = (text) => {
  if (!text) return ''
  const esc = String(text).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  const inline = (t) => t
    .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
    .replace(/(^|[^*])\*([^*\n]+)\*/g, '$1<em>$2</em>')
    .replace(/`([^`]+)`/g, '<code>$1</code>')
  const lines = esc.split(/\n/)
  let html = '', inUl = false, inOl = false
  const closeLists = () => { if (inUl) { html += '</ul>'; inUl = false } if (inOl) { html += '</ol>'; inOl = false } }
  for (const raw of lines) {
    const line = raw.trim()
    if (!line) { closeLists(); continue }
    const h = line.match(/^(#{1,4})\s+(.*)$/)
    const ul = line.match(/^[-*•]\s+(.*)$/)
    const ol = line.match(/^\d+[.、)]\s+(.*)$/)
    if (h) { closeLists(); html += `<h${Math.min(h[1].length + 2, 6)}>${inline(h[2])}</h${Math.min(h[1].length + 2, 6)}>` }
    else if (ul) { if (!inUl) { closeLists(); html += '<ul>'; inUl = true } html += `<li>${inline(ul[1])}</li>` }
    else if (ol) { if (!inOl) { closeLists(); html += '<ol>'; inOl = true } html += `<li>${inline(ol[1])}</li>` }
    else { closeLists(); html += `<p>${inline(line)}</p>` }
  }
  closeLists()
  return html
}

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
  question.value = q
  ask()
}

/* 主流 AI 布局：首条是挂载时写入的问候语，空状态用居中问候替代、不进对话流 */
const isEmpty = computed(() => messages.value.length <= 1 && !loading.value)
const visibleMessages = computed(() => messages.value.slice(1))

/* 输入框：Enter 发送，Shift+Enter 换行（中文输入法组字中不触发） */
const onComposerKeydown = (e) => {
  if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
    e.preventDefault()
    ask()
  }
}

/* 复制回答 */
const copyAnswer = async (text) => {
  try {
    await navigator.clipboard.writeText(text || '')
    ElMessage.success('已复制')
  } catch {
    ElMessage.warning('复制失败，请手动选择文本')
  }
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
  waitSec.value = 0
  clearInterval(waitTimer)
  waitTimer = setInterval(() => { waitSec.value += 1 }, 1000)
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
    /* 必须用数组里的响应式代理改 content，改原始对象界面不更新（正文被吞的根因） */
    const rmsg = messages.value[messages.value.length - 1]
    typeOut(rmsg, res.answer || res.content || '')
    /* 智能追问链：回答底部生成 3 个延伸问题 */
    qaFollowups(q).then(fs => {
      if (fs?.length) {
        rmsg.followups = fs
        scrollBottom()
      }
    }).catch(() => {})
  } catch (e) {
    /* 用户主动停止：标记为已取消，问题放回输入框方便修改后重问 */
    if (e?.code === 'ERR_CANCELED' || e?.name === 'CanceledError' || e?.name === 'AbortError') {
      messages.value.push({ key: ++msgKey, role: 'assistant', content: '已停止本次回答。', cancelled: true })
      question.value = q
    } else {
      const hint = e?.response?.status === 401 ? '登录已过期，请重新登录后再问。'
        : e?.code === 'ECONNABORTED' ? '回答超时了，请再问一次。'
        : '回答失败，请稍后再问一次。'
      messages.value.push({ key: ++msgKey, role: 'assistant', content: hint, cancelled: true })
      question.value = q
    }
  } finally {
    clearInterval(waitTimer)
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
/* ============ 主流 AI 布局 · 稻香主题点缀 ============ */
/* 问答页占满导航以下视口：内容区去边距去限宽（与地图页同法） */
:global(body:has(.qa-page) .content) { max-width: none; padding: 0; }
:global(body:has(.qa-page)) { overflow: hidden; }

.qa-page {
  --col: 800px;
  height: calc(100dvh - var(--nav-h, 56px));
  display: flex; flex-direction: column;
  /* 暖纸主题背景：晨光金晕 + 稻青/稻金侧晕 + 极淡稿纸横线 + 纸纤维，
     与全站 body 氛围同源。背景挂在不滚动的页面壳上，对话在 .chat 内滚动，
     故空状态/对话态背景都固定不动；各层透明度克制，不影响文字对比度。 */
  background:
    radial-gradient(56rem 30rem at 50% -12%, rgba(227, 188, 109, .22), transparent 62%),
    radial-gradient(40rem 28rem at -6% 88%, rgba(91, 115, 83, .10), transparent 62%),
    radial-gradient(44rem 30rem at 104% 96%, rgba(201, 154, 74, .14), transparent 62%),
    repeating-linear-gradient(180deg, transparent 0 35px, rgba(143, 106, 44, .045) 35px 36px),
    var(--paper-fiber),
    linear-gradient(180deg, var(--paper-warm, #fdfaf1) 0%, var(--paper, #faf6ea) 46%, #f4ecd6 100%);
  color: var(--ink, #211f19);
}

/* ---- 顶栏 ---- */
.qa-top {
  flex: none; height: 54px; padding: 0 20px;
  display: flex; align-items: center; justify-content: space-between; gap: 16px;
  border-bottom: 1px solid rgba(143, 106, 44, .16);
  background: rgba(253, 250, 241, .55);
  backdrop-filter: blur(6px);
}
.qa-brand { display: flex; align-items: center; gap: 10px; min-width: 0; }
.qa-brand-text { display: flex; flex-direction: column; line-height: 1.25; }
.qa-brand-text strong { font-size: 15px; font-weight: 650; }
.qa-brand-text span { font-size: 12px; color: var(--paper-muted, #4c4638); }
.top-tool {
  flex: none; height: 36px; padding: 0 14px; border-radius: 999px;
  border: 1px solid var(--ink-15, rgba(33,31,25,.15)); background: transparent;
  color: var(--ink-3, #3c362a); font-size: 13px; cursor: pointer;
  transition: background .18s, border-color .18s;
}
.top-tool:hover { background: var(--gold-soft, #f1e6cb); border-color: rgba(143,106,44,.4); }

/* ---- 稻穗光球头像 ---- */
.rice-orb {
  flex: none; width: 32px; height: 32px; border-radius: 50%;
  display: grid; place-items: center;
  background: radial-gradient(circle at 35% 30%, #f7e3ae, #e3bc6d 58%, #c99a4a);
  box-shadow: 0 2px 8px rgba(143,106,44,.28), inset 0 0 0 1px rgba(143,106,44,.25);
}
.rice-orb svg { width: 72%; height: 72%; }
.rice-orb.sm { width: 34px; height: 34px; }
.rice-orb.lg { width: 60px; height: 60px; box-shadow: 0 6px 22px rgba(201,154,74,.4), inset 0 0 0 1px rgba(143,106,44,.25); }
.orb-stem { fill: none; stroke: #7a5a1e; stroke-width: 2; stroke-linecap: round; }
.orb-grains ellipse { fill: #8f6a2c; }
.rice-orb.thinking { animation: orb-breathe 1.6s ease-in-out infinite; }
@keyframes orb-breathe { 0%,100% { transform: scale(1); } 50% { transform: scale(1.08); } }

/* ---- 对话滚动区 ---- */
.chat { flex: 1; min-height: 0; overflow-y: auto; scrollbar-width: thin; scrollbar-color: rgba(143,106,44,.45) transparent; }
.chat::-webkit-scrollbar { width: 6px; }
.chat::-webkit-scrollbar-thumb { background: rgba(143,106,44,.4); border-radius: 3px; }
.chat-col { max-width: var(--col); margin: 0 auto; padding: 28px 24px 24px; }

/* 空状态：问候+建议卡与输入框成组居中（chat 不撑满，composer 跟随其下） */
.qa-page.empty .chat { flex: 0 1 auto; margin-top: auto; }
.qa-page.empty .composer-wrap { margin-bottom: auto; padding-top: 18px; background: none; }
.qa-hero { text-align: center; padding: 8px 0 4px; }
.qa-hero .rice-orb { margin: 0 auto 18px; }
.qa-hero h1 { margin: 0 0 10px; font-size: clamp(26px, 4vw, 34px); font-weight: 700; letter-spacing: .01em; }
.qa-hero p { margin: 0 auto 28px; max-width: 520px; font-size: 14.5px; line-height: 1.7; color: var(--paper-muted, #4c4638); }
.suggest-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; max-width: 680px; margin: 0 auto; text-align: left; }
.suggest-card {
  display: flex; align-items: center; gap: 12px; min-height: 58px; padding: 12px 16px;
  border-radius: 16px; border: 1px solid var(--ink-06, rgba(33,31,25,.08));
  background: #fffdf6; color: var(--ink-2, #2a261f); font-size: 14.5px; cursor: pointer; text-align: left;
  transition: border-color .18s, background .18s, transform .18s;
}
.suggest-card:hover { border-color: rgba(143,106,44,.45); background: var(--gold-soft, #f1e6cb); transform: translateY(-1px); }
.sc-badge {
  flex: none; width: 30px; height: 30px; border-radius: 9px; display: grid; place-items: center;
  background: var(--gold-soft, #f1e6cb); color: var(--gold-ink, #55401a); font-size: 14px; font-weight: 650;
}
.sc-text { flex: 1; line-height: 1.45; }
.sc-arrow { color: var(--gold, #8f6a2c); opacity: 0; transition: opacity .18s; }
.suggest-card:hover .sc-arrow { opacity: 1; }

/* ---- 消息 ---- */
.msg { margin-bottom: 30px; animation: msg-in .32s ease both; }
@keyframes msg-in { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: none; } }
.msg.user { display: flex; justify-content: flex-end; }
.user-bubble {
  max-width: 75%; padding: 11px 17px; border-radius: 20px 20px 6px 20px;
  background: #f3e8cf; color: var(--ink, #211f19);
  font-size: 15.5px; line-height: 1.65; white-space: pre-wrap; word-break: break-word;
}
.msg.assistant { display: flex; gap: 14px; }
.ai-body { flex: 1; min-width: 0; padding-top: 2px; }
.ai-name { display: flex; align-items: center; gap: 8px; font-size: 13px; font-weight: 650; margin-bottom: 7px; }
.ai-tag {
  font-size: 11px; font-weight: 500; color: var(--gold-ink, #55401a);
  background: var(--gold-soft, #f1e6cb); border-radius: 999px; padding: 1px 8px;
}
.ai-text { font-size: 15.5px; line-height: 1.85; color: var(--ink-2, #2a261f); word-break: break-word; }
.cancelled-text { color: var(--paper-muted, #4c4638); }

/* 来源 chips */
.citations { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-top: 16px; }
.cite-label { font-size: 12px; color: var(--paper-muted, #4c4638); margin-right: 2px; }
.cite-chip {
  display: inline-flex; align-items: center; gap: 7px; max-width: 100%;
  height: 32px; padding: 0 12px 0 5px; border-radius: 999px;
  border: 1px solid var(--ink-06, rgba(33,31,25,.1)); background: #fffdf6;
  color: var(--ink-3, #3c362a); font-size: 13px; cursor: pointer;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  transition: border-color .18s, background .18s;
}
.cite-chip:hover { border-color: rgba(143,106,44,.5); background: var(--gold-soft, #f1e6cb); }
.cite-no {
  flex: none; width: 21px; height: 21px; border-radius: 50%; display: grid; place-items: center;
  background: var(--cinnabar, #a6331f); color: #fff7ea; font-size: 11.5px; font-weight: 650;
}

/* 操作行：hover 显示 */
.msg-actions { display: flex; gap: 4px; margin-top: 10px; opacity: 0; transition: opacity .18s; }
.msg.assistant:hover .msg-actions, .msg-actions:focus-within { opacity: 1; }
@media (hover: none) { .msg-actions { opacity: 1; } }
.act-btn {
  display: inline-flex; align-items: center; gap: 5px; height: 30px; padding: 0 10px;
  border: none; border-radius: 8px; background: transparent;
  color: var(--paper-muted, #4c4638); font-size: 12.5px; cursor: pointer;
}
.act-btn:hover { background: var(--ink-06, rgba(33,31,25,.06)); color: var(--ink, #211f19); }

/* 追问 */
.followup-row { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 14px; }
.fu-chip {
  min-height: 36px; padding: 7px 14px; border-radius: 999px;
  border: 1px solid rgba(143,106,44,.35); background: transparent;
  color: var(--gold-ink, #55401a); font-size: 13.5px; cursor: pointer; text-align: left;
  transition: background .18s;
}
.fu-chip:hover { background: var(--gold-soft, #f1e6cb); }

/* 思考中 */
.typing-line { display: flex; align-items: center; gap: 10px; font-size: 14px; color: var(--paper-muted, #4c4638); padding-top: 2px; }
.dots { display: inline-flex; gap: 4px; }
.dots i { width: 7px; height: 7px; border-radius: 50%; background: #c99a4a; animation: dot-bounce 1.2s ease-in-out infinite; }
.dots i:nth-child(2) { animation-delay: .15s; }
.dots i:nth-child(3) { animation-delay: .3s; }
@keyframes dot-bounce { 0%,60%,100% { transform: translateY(0); opacity: .45; } 30% { transform: translateY(-4px); opacity: 1; } }

/* ---- 输入区 ---- */
.composer-wrap {
  flex: none; padding: 10px 24px 14px;
  /* 底部渐隐纸色：对话滚到输入框上方时自然淡出，不硬切 */
  background: linear-gradient(180deg, transparent, rgba(246, 238, 218, .82) 38%, rgba(244, 236, 214, .96));
}
.composer {
  max-width: var(--col); margin: 0 auto; padding: 12px 14px 10px;
  border-radius: 24px; border: 1px solid var(--ink-15, rgba(33,31,25,.15));
  background: #fffdf8; box-shadow: 0 4px 24px rgba(85,64,26,.08);
  transition: border-color .18s, box-shadow .18s;
}
.composer:focus-within { border-color: rgba(143,106,44,.55); box-shadow: 0 4px 24px rgba(85,64,26,.12), 0 0 0 3px rgba(201,154,74,.16); }
.composer.listening { border-color: rgba(166,51,31,.5); }
.composer-input :deep(.el-textarea__inner) {
  border: none; box-shadow: none; background: transparent; resize: none;
  font-size: 15.5px; line-height: 1.6; color: var(--ink, #211f19); padding: 2px 4px;
}
.composer-input :deep(.el-textarea__inner::placeholder) { color: rgba(76,70,56,.55); }
.composer-bar { display: flex; align-items: center; justify-content: space-between; margin-top: 6px; }
.composer-tools { display: flex; align-items: center; gap: 8px; }
.tool-btn {
  position: relative; width: 38px; height: 38px; border-radius: 50%;
  border: none; background: transparent; color: var(--ink-3, #3c362a);
  display: grid; place-items: center; cursor: pointer; transition: background .18s, color .18s;
}
.tool-btn:hover { background: var(--ink-06, rgba(33,31,25,.06)); }
.mic-btn.on { background: var(--cinnabar-soft, #f6ded2); color: var(--cinnabar, #a6331f); }
.mic-wave { position: absolute; right: -14px; display: inline-flex; gap: 2px; align-items: center; }
.mic-wave i { width: 3px; border-radius: 2px; background: var(--cinnabar, #a6331f); animation: wave 0.9s ease-in-out infinite; }
.mic-wave i:nth-child(1) { height: 8px; } .mic-wave i:nth-child(2) { height: 13px; animation-delay: .15s; } .mic-wave i:nth-child(3) { height: 8px; animation-delay: .3s; }
@keyframes wave { 0%,100% { transform: scaleY(.55); } 50% { transform: scaleY(1); } }
.listening-tip { font-size: 13px; color: var(--cinnabar, #a6331f); margin-left: 16px; }
.send-btn {
  flex: none; width: 38px; height: 38px; border-radius: 50%; border: none;
  background: var(--cinnabar, #a6331f); color: #fff7ea;
  display: grid; place-items: center; cursor: pointer;
  transition: background .18s, opacity .18s, transform .12s;
}
.send-btn:hover:not(:disabled) { background: var(--cinnabar-deep, #7f2414); }
.send-btn:active:not(:disabled) { transform: scale(.94); }
.send-btn:disabled { opacity: .32; cursor: default; }
.stop-icon { width: 12px; height: 12px; border-radius: 3px; background: currentColor; }
.composer-note {
  max-width: var(--col); margin: 10px auto 0; text-align: center;
  font-size: 12px; color: rgba(76,70,56,.75); line-height: 1.5;
}

/* ---- 抽屉（知识延伸 / 引用依据） ---- */
.sd-sec { margin-bottom: 26px; }
.sd-sec-t { font-size: 13px; font-weight: 650; letter-spacing: .06em; color: var(--gold-ink, #55401a); margin: 0 0 12px; }
.sd-row {
  display: flex; align-items: baseline; gap: 12px; padding: 12px 4px;
  border-bottom: 1px solid var(--ink-06, rgba(33,31,25,.07));
  color: var(--ink-2, #2a261f); text-decoration: none;
}
.sd-row b { color: var(--cinnabar, #a6331f); font-size: 13px; }
.sd-row span { flex: 1; display: flex; flex-direction: column; gap: 3px; font-size: 14px; line-height: 1.55; }
.sd-row em { font-style: normal; font-size: 12.5px; color: var(--paper-muted, #4c4638); }
.sd-note { font-size: 14px; line-height: 1.8; color: var(--ink-3, #3c362a); margin: 0; }
.paper-tool {
  height: 40px; padding: 0 18px; margin-right: 10px; border-radius: 999px;
  border: 1px solid var(--ink-15, rgba(33,31,25,.15)); background: transparent;
  color: var(--ink-2, #2a261f); font-size: 14px; cursor: pointer;
}
.paper-tool.primary { background: #2e4a38; border-color: #2e4a38; color: #f7efdb; }
.cite-head { display: flex; align-items: baseline; gap: 8px; }
.cite-index { color: var(--cinnabar, #a6331f); font-weight: 650; }
.cite-head h3 { margin: 0; font-size: 19px; }
.cite-unit { color: var(--paper-muted, #4c4638); font-size: 13px; }
.cite-snippet { font-size: 14.5px; line-height: 1.85; color: var(--ink-2, #2a261f); }
.cite-empty { color: var(--paper-muted, #4c4638); font-size: 14px; }
.cite-link { color: var(--gold-ink, #55401a); font-size: 14px; }
.cite-note { margin-top: 18px; font-size: 12.5px; line-height: 1.7; color: var(--paper-muted, #4c4638); }

/* ---- 移动端 ---- */
@media (max-width: 640px) {
  .qa-top { padding: 0 14px; }
  .qa-brand-text span { display: none; }
  .chat-col { padding: 20px 16px 16px; }
  .composer-wrap { padding: 8px 12px 10px; }
  .suggest-grid { grid-template-columns: 1fr; }
  .user-bubble { max-width: 86%; }
  .msg.assistant { gap: 10px; }
  .rice-orb { width: 28px; height: 28px; }
  .rice-orb.lg { width: 52px; height: 52px; }
  .composer-note { font-size: 11px; }
}

@media (prefers-reduced-motion: reduce) {
  .msg, .rice-orb.thinking, .dots i, .mic-wave i { animation: none; }
  .suggest-card, .send-btn, .composer { transition: none; }
}

/* 对话区边界：成卡与背景分层（用户反馈融为一体看不出边界） */
.qa-page:not(.empty) .chat { padding: 18px 20px 6px; }
.qa-page:not(.empty) .chat-col {
  min-height: 100%;
  background: linear-gradient(180deg, rgba(255,253,247,.96), rgba(253,249,238,.96));
  border: 1px solid rgba(143,106,44,.32);
  border-radius: 20px;
  box-shadow: 0 18px 44px rgba(85,64,26,.16), 0 2px 8px rgba(85,64,26,.08), inset 0 0 0 1px rgba(255,255,255,.7);
  padding: 30px 34px 28px;
}
.qa-page:not(.empty) .composer-wrap { padding-left: 20px; padding-right: 20px; }
@media (max-width: 760px) {
  .qa-page:not(.empty) .chat { padding: 12px 12px 4px; }
  .qa-page:not(.empty) .chat-col { padding: 22px 18px 20px; border-radius: 16px; }
}

.ai-text.md p { margin: 0 0 10px; }
.ai-text.md p:last-child { margin-bottom: 0; }
.ai-text.md strong { color: var(--ink, #211f19); font-weight: 700; }
.ai-text.md h3, .ai-text.md h4, .ai-text.md h5, .ai-text.md h6 { margin: 16px 0 8px; font-size: 16px; color: var(--ink, #211f19); }
.ai-text.md ul, .ai-text.md ol { margin: 4px 0 12px; padding-left: 22px; }
.ai-text.md li { margin-bottom: 6px; }
.ai-text.md li::marker { color: #a6331f; font-weight: 700; }
.ai-text.md code { background: rgba(201,154,74,.16); padding: 1px 5px; border-radius: 4px; font-size: .92em; }

/* 卡片固定大小，内部滚动（用户要求） */
.qa-page:not(.empty) .chat { overflow: hidden; display: flex; }
.qa-page:not(.empty) .chat-col {
  flex: 1; height: 100%; min-height: 0;
  overflow-y: auto;
  scrollbar-width: thin; scrollbar-color: rgba(143,106,44,.45) transparent;
}
.qa-page:not(.empty) .chat-col::-webkit-scrollbar { width: 6px; }
.qa-page:not(.empty) .chat-col::-webkit-scrollbar-thumb { background: rgba(143,106,44,.4); border-radius: 3px; }
.qa-page.empty .chat { overflow-y: auto; }

/* 输入框去内框：全局焦点环不进 composer（用户判丑） */
.composer .composer-input :deep(.el-textarea__inner),
.composer .composer-input :deep(.el-textarea__inner:hover),
.composer .composer-input :deep(.el-textarea__inner:focus) {
  border: none !important;
  box-shadow: none !important;
  outline: none !important;
  background: transparent !important;
  border-radius: 0 !important;
}
</style>
