<template>
  <div class="detail-page page-container" v-if="article">
    <div class="read-progress" aria-hidden="true"><span></span></div>
    <article class="main-card fx-card" v-gather="{ dir: 'up', fx: 'zoom', delay: 60 }">
      <div class="cat-chip" v-if="article.categoryName">{{ article.categoryName }}</div>
      <h1 class="title font-display">
        {{ article.title }}
        <el-tag v-if="article.aiLabel === 1" type="warning" effect="plain" round class="ai-tag">AI 生成</el-tag>
      </h1>
      <div class="meta">
        <span class="meta-item">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" /><circle cx="12" cy="7" r="4" /></svg>
          {{ article.authorName }}
        </span>
        <span class="meta-item">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z" /><circle cx="12" cy="12" r="3" /></svg>
          阅读 {{ article.viewCount }}
        </span>
        <span class="meta-item">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="3" y="4" width="18" height="18" rx="2" /><path d="M16 2v4M8 2v4M3 10h18" /></svg>
          {{ article.createTime?.replace('T', ' ').slice(0, 16) }}
        </span>
      </div>
      <div class="cover" v-if="article.coverImage">
        <el-image :src="article.coverImage" :alt="article.title" fit="cover" class="cover-img" />
      </div>
      <!-- eslint-disable-next-line vue/no-v-html -- 正文已经 DOMPurify.sanitize 消毒（USE_PROFILES: html） -->
      <div class="content" v-html="sanitizedContent"></div>
      <div class="orn" aria-hidden="true">— ◆ —</div>

      <!-- AI 划重点 -->
      <div class="hl-card" v-tilt="{ max: 2.5, lift: 4 }">
        <div class="hl-head">
          <span class="hl-title">AI 划重点</span>
          <button class="hl-btn" :disabled="hlLoading" @click="loadHighlight">
            {{ hl ? '重新生成' : '一键提炼' }}
          </button>
        </div>
        <p v-if="!hl && !hlLoading" class="hl-hint">AI 提炼核心摘要与知识点，还能直接跳去追问</p>
        <p v-else-if="hlLoading" class="hl-hint loading">AI 正在精读这篇文章…</p>
        <div v-else-if="hl" class="hl-body">
          <p class="hl-summary">{{ hl.summary }}</p>
          <ul v-if="hl.points?.length" class="hl-points">
            <li v-for="p in hl.points" :key="p">{{ p }}</li>
          </ul>
          <div v-if="hl.followups?.length" class="hl-follow">
            <span class="hl-f-label">你可能还想问：</span>
            <button v-for="f in hl.followups" :key="f" class="hl-f-chip"
              @click="$router.push({ path: '/qa', query: { q: f } })">
{{ f }}
</button>
          </div>
        </div>
      </div>

      <div class="actions">
        <button class="act-btn like" :class="{ active: article.liked === 1 }" @click="toggleLike">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M7 10v12" /><path d="M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z" /></svg>
          点赞 {{ article.likeCount }}
        </button>
        <button class="act-btn fav" :class="{ active: article.favorited === 1 }" @click="toggleFavorite">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2" /></svg>
          收藏 {{ article.favoriteCount }}
        </button>
        <button class="act-btn share" @click="openShare">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8" /><path d="m16 6-4-4-4 4" /><path d="M12 2v13" /></svg>
          生成分享卡片
        </button>
      </div>
    </article>

    <section class="comment-card fx-card" v-gather="{ dir: 'left', fx: 'fly', delay: 100 }">
      <h3 class="c-title font-display">评论</h3>
      <el-input v-model="comment" type="textarea" :rows="3" placeholder="发表评论（需审核后显示）" />
      <div class="c-submit">
        <el-button type="primary" round @click="submitComment">提交评论</el-button>
      </div>
      <el-divider />
      <transition-group name="c-pop" tag="div">
        <div v-for="c in comments" :key="c.id" class="comment">
          <el-avatar :size="32" class="c-avatar">{{ (c.nickname || '匿').slice(0, 1) }}</el-avatar>
          <div class="c-body">
            <div class="c-head">{{ c.nickname }} <span class="c-time">{{ c.createTime?.replace('T', ' ').slice(0, 16) }}</span></div>
            <div class="c-content">{{ c.content }}</div>
          </div>
        </div>
      </transition-group>
      <el-empty v-if="comments.length === 0" description="还没有评论，来抢沙发" :image-size="70" />
    </section>

    <!-- 相关阅读（语义推荐） -->
    <section v-if="related.length" class="related-card fx-card" v-gather="{ dir: 'right', fx: 'fly', delay: 160 }">
      <h3 class="r-title font-display">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true"><path d="M12 3v3M12 18v3M3 12h3M18 12h3" /><circle cx="12" cy="12" r="4" /></svg>
        相关阅读
        <span class="r-sub">基于语义相似度推荐</span>
      </h3>
      <div class="r-grid">
        <router-link v-for="(r, i) in related" :key="r.id" :to="`/article/${r.id}`" class="r-item fx-card" v-tilt="{ max: 6, lift: 7 }"
          v-gather="{ dir: i % 2 ? 'right' : 'left', fx: 'fly', delay: 100 + i * 60 }">
          <div class="r-cover">
            <img v-if="r.coverImage" :src="r.coverImage" :alt="r.title" loading="lazy" decoding="async" />
          </div>
          <div class="r-body" data-depth style="--depth:18px">
            <h4>{{ r.title }}</h4>
            <span class="r-meta">{{ r.categoryName }} · {{ r.viewCount || 0 }} 阅读</span>
          </div>
        </router-link>
      </div>
    </section>

    <el-dialog append-to-body v-model="shareDialog" title="知识溯源分享卡片" width="420px">
      <div ref="cardRef" class="share-card">
        <div class="share-title">{{ shareData.title }}</div>
        <div class="share-summary">{{ shareData.summary }}</div>
        <div class="share-meta" v-if="shareData.sourceMeta">
          <div v-for="(c, i) in shareData.sourceMeta.citations || []" :key="i">[{{ c.index }}] 《{{ c.title }}》（{{ c.sourceUnit }}）</div>
        </div>
        <div class="share-ai">AI 生成</div>
        <div class="share-disclaimer">{{ shareData.disclaimer }}</div>
      </div>
      <div class="share-link">分享链接：{{ shareUrl }}</div>
      <template #footer>
        <el-button @click="downloadCard">下载 PNG</el-button>
        <el-button @click="copyLink">复制链接</el-button>
      </template>
    </el-dialog>
  </div>
  <div v-else-if="loadError" class="detail-page page-container">
    <el-empty description="这篇文章暂时取不到，可能已下架或网络不畅" :image-size="110">
      <el-button type="primary" round @click="load">重新加载</el-button>
      <el-button round @click="$router.push('/articles')">回档案列表</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus/es/components/message/index'
import DOMPurify from 'dompurify'
import { articleDetail, articleLike, articleFavorite, commentList, commentCreate, shareCreate, shareSaveImage, relatedArticles, articleHighlight } from '../api'

const route = useRoute()
const article = ref(null)
const loadError = ref(false)
const comments = ref([])
const comment = ref('')
const shareDialog = ref(false)
const shareData = ref({})
const shareUrl = ref('')
const cardRef = ref(null)
const related = ref([])
const hl = ref(null)
const hlLoading = ref(false)

const loadHighlight = async () => {
  hlLoading.value = true
  try {
    hl.value = await articleHighlight(route.params.id)
  } catch {
    ElMessage.warning('AI 划重点暂时不可用')
  } finally {
    hlLoading.value = false
  }
}

// XSS 防护：文章内容（含 AI 生成）经 DOMPurify 消毒后再渲染，剥掉 script/事件属性等
const sanitizedContent = computed(() => {
  if (!article.value?.content) return ''
  return DOMPurify.sanitize(article.value.content, { USE_PROFILES: { html: true } })
})

const load = async () => {
  try {
    article.value = await articleDetail(route.params.id)
    loadError.value = false
  } catch {
    loadError.value = true
    return
  }
  try { comments.value = await commentList(route.params.id) } catch { comments.value = [] }
  // 相关文章推荐（语义相似度），失败静默
  relatedArticles(route.params.id, 4).then((d) => { related.value = d || [] }).catch(() => {})
}

const toggleLike = async () => { await articleLike(article.value.id); load() }
const toggleFavorite = async () => { await articleFavorite(article.value.id); load() }

const submitComment = async () => {
  if (!comment.value.trim()) return ElMessage.warning('请输入评论内容')
  await commentCreate(article.value.id, comment.value)
  comment.value = ''
  ElMessage.success('评论已提交，等待审核')
}

const openShare = async () => {
  const data = await shareCreate({ cardType: 1, sourceId: article.value.id })
  shareData.value = data
  shareUrl.value = window.location.origin + '/share/' + data.shareToken
  shareDialog.value = true
}

const downloadCard = async () => {
  if (!cardRef.value) return
  const { default: html2canvas } = await import('html2canvas') /* 只在点下载时加载 */
  const canvas = await html2canvas(cardRef.value)
  const blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/png'))
  if (!blob) return ElMessage.error('生成图片失败，请重试')
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = 'share-card.png'
  a.click()
  URL.revokeObjectURL(a.href)
  // 同步到服务端：访客打开分享链接时才能看到卡片图片
  try {
    const file = new File([blob], 'share-card.png', { type: 'image/png' })
    await shareSaveImage(shareData.value.shareToken, file)
    shareData.value.imageUrl = `/api/share/card/${shareData.value.shareToken}/image`
    ElMessage.success('图片已保存，并同步到分享页')
  } catch {
    ElMessage.warning('图片已下载，但同步到分享页失败')
  }
}

const copyLink = async () => {
  await navigator.clipboard.writeText(shareUrl.value)
  ElMessage.success('链接已复制')
}

onMounted(load)
</script>

<style scoped>
/* 容器与页头统一走全局（style.css）；正文用稍窄的阅读宽度 */
.detail-page { max-width: 960px !important; }

.main-card {
  border: 1px solid var(--line); border-radius: var(--radius-md);
  box-shadow: var(--shadow-soft);
  padding: 22px 26px;
  position: relative;
  /* 顶部一道压边墨线 */
  background-color: var(--paper);
  background-image: linear-gradient(90deg, var(--ink) 40%, transparent);
  background-size: 100% 2px;
  background-position: top;
  background-repeat: no-repeat;
}
.cat-chip {
  display: inline-block; background: var(--green-soft); color: var(--green-deep);
  border: 1px solid var(--line); border-radius: var(--radius-sm);
  font-family: var(--sans); font-size: 11.5px; font-weight: 600;
  padding: 4px 12px; margin-bottom: 14px; letter-spacing: .14em;
}
.title {
  font-family: var(--serif); font-weight: 900; letter-spacing: -.04em;
  font-size: clamp(24px, 3vw, 32px); line-height: 1.35;
  margin: 0 0 14px; color: var(--ink);
}
.ai-tag { margin-left: 10px; vertical-align: middle; }
.meta {
  display: flex; gap: 20px; flex-wrap: wrap;
  font-family: var(--mono); font-size: 12px; letter-spacing: .05em; color: var(--muted);
  padding-bottom: 16px; border-bottom: 2px solid var(--ink);
}
.meta-item { display: inline-flex; align-items: center; gap: 5px; }

.cover { position: relative; margin: 14px 0; border: 1px solid var(--line); border-radius: var(--radius-sm); overflow: hidden; }
.cover-veil { position: absolute; inset: 0; z-index: 2; background: var(--paper); pointer-events: none; }
.cover-img { width: 100%; max-height: 300px; display: block; }
.cover :deep(img) { transition: transform .6s var(--ease-out); }
.cover:hover :deep(img) { transform: scale(1.03); }

.content { line-height: 1.9; font-size: 15px; color: var(--ink); margin-top: 22px; }
.content :deep(h2), .content :deep(h3) { font-family: var(--serif); font-weight: 900; letter-spacing: -.02em; color: var(--green-deep); }
.content :deep(img) { max-width: 100%; border: 1.5px solid var(--line-strong); border-radius: var(--radius-sm); }
.content :deep(blockquote) {
  margin: 14px 0; padding: 10px 18px; border-left: 3px solid var(--cinnabar);
  background: var(--paper-deep); border-radius: 0; color: var(--muted);
}
.orn { text-align: center; color: var(--gold-ink); margin: 26px 0 18px; font-family: var(--mono); font-size: 12px; letter-spacing: .2em; }

/* ---- AI 划重点：纸底 + 墨线 + 等宽标签 ---- */
.hl-card {
  background: var(--paper); border: 1px solid var(--line); border-radius: var(--radius-md);
  box-shadow: var(--shadow-soft); padding: 16px 20px; margin-bottom: 22px;
}
.hl-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.hl-title { font-family: var(--sans); font-size: 12px; font-weight: 700; color: var(--gold-ink); letter-spacing: .18em; }
.hl-btn {
  border: 1px solid var(--line); background: var(--gold-soft); color: var(--gold-ink);
  border-radius: var(--radius-sm); padding: 6px 14px; font-size: 12.5px; font-weight: 600;
  cursor: pointer; font-family: var(--sans); box-shadow: var(--shadow-soft);
  transition: transform var(--dur-fast), box-shadow var(--dur-fast), background var(--dur-fast), color var(--dur-fast);
}
.hl-btn:hover:not(:disabled) { background: var(--gold); color: var(--ink); transform: translate(-2px, -2px); box-shadow: var(--shadow-ink); }
.hl-btn:active:not(:disabled) { transform: translate(1px, 1px); box-shadow: 2px 2px 0 rgba(35, 40, 31, .9); }
.hl-btn:disabled { opacity: .55; cursor: wait; }
.hl-hint { margin: 10px 0 0; font-size: 12.5px; color: var(--muted); }
.hl-hint.loading { animation: hl-blink 1.2s ease-in-out infinite; }
@keyframes hl-blink { 50% { opacity: .45; } }
.hl-body { animation: hl-bookmark .42s var(--ease-out); }
@keyframes hl-bookmark { from { opacity: 0; transform: translateX(24px); } to { opacity: 1; transform: none; } }
.hl-summary { margin: 12px 0 0; font-size: 13.5px; color: var(--ink); line-height: 1.8; }
.hl-points { margin: 10px 0 0; padding-left: 4px; list-style: none; }
.hl-points li {
  font-size: 13px; color: var(--ink); line-height: 1.7; padding-left: 20px; position: relative; margin-top: 6px;
}
.hl-points li::before { content: ""; position: absolute; left: 2px; top: 7px; width: 6px; height: 6px; background: var(--gold); transform: rotate(-4deg); }
.hl-follow { margin-top: 12px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.hl-f-label { font-family: var(--mono); font-size: 11.5px; letter-spacing: .06em; color: var(--muted); }
.hl-f-chip {
  border: 1px solid var(--line); background: var(--paper); color: var(--green-deep);
  border-radius: var(--radius-sm); padding: 4px 12px; font-size: 12.5px; cursor: pointer; font-family: var(--sans);
  box-shadow: var(--shadow-soft);
  transition: transform var(--dur-fast), box-shadow var(--dur-fast), background var(--dur-fast), color var(--dur-fast);
}
.hl-f-chip:hover { background: var(--green); color: var(--paper); transform: translate(-2px, -2px); box-shadow: var(--shadow-ink); }

.actions { display: flex; gap: 14px; justify-content: center; }
.act-btn {
  display: inline-flex; align-items: center; gap: 7px;
  min-height: 42px; padding: 0 20px; border-radius: var(--radius-sm);
  border: 1px solid var(--line); background: var(--paper); color: var(--ink);
  font-size: 13.5px; cursor: pointer; font-family: var(--sans);
  font-variant-numeric: tabular-nums;
  box-shadow: var(--shadow-soft);
  transition: transform var(--dur-fast), box-shadow var(--dur-fast), background var(--dur-fast), color var(--dur-fast);
}
.act-btn:hover { transform: translateY(-3px); box-shadow: var(--shadow-hover); }
.act-btn:active { transform: translateY(0); box-shadow: 0 1px 0 rgba(43, 41, 36, .2); }
.act-btn.like:hover, .act-btn.like.active { border-color: var(--cinnabar-deep); color: var(--cinnabar-deep); background: var(--cinnabar-soft); }
.act-btn.fav:hover, .act-btn.fav.active { border-color: var(--gold-ink); color: var(--gold-ink); background: var(--gold-soft); }
.act-btn.share { background: var(--green); color: var(--paper); }
.act-btn.share:hover { background: var(--green-deep); }
.act-btn svg { transition: transform .25s var(--ease-out); }
.act-btn:hover svg { transform: scale(1.15); }
.act-btn.like.active svg, .act-btn.fav.active svg { animation: act-pop .42s var(--ease-out); }
@keyframes act-pop { 0% { transform: scale(1); } 45% { transform: scale(1.45); } 100% { transform: scale(1); } }

/* ---- 评论区：同样套用印刷语言 ---- */
.comment-card {
  margin-top: 20px; background: var(--paper);
  border: 1px solid var(--line); border-radius: var(--radius-md);
  box-shadow: var(--shadow-soft); padding: 26px 32px;
}
.c-title {
  font-family: var(--serif); font-weight: 900; letter-spacing: -.02em;
  font-size: 20px; color: var(--ink); margin: 0 0 16px;
  padding-bottom: 10px; border-bottom: 2px solid var(--ink);
}
.c-submit { margin-top: 10px; display: flex; justify-content: flex-end; }
.comment { display: flex; gap: 12px; padding: 14px 0; border-bottom: 1px solid var(--line); }
.comment:last-child { border-bottom: none; }
.c-avatar {
  flex: none; background: var(--green); color: var(--paper);
  border: 1px solid var(--line); border-radius: var(--radius-sm);
}
.c-body { flex: 1; min-width: 0; }
.c-head { font-weight: 600; margin-bottom: 4px; }
.c-time { color: var(--muted); font-weight: 400; font-family: var(--mono); font-size: 11px; letter-spacing: .05em; margin-left: 8px; }
.c-content { color: var(--ink); font-size: 14px; line-height: 1.8; }

/* ---- 相关阅读 ---- */
.related-card {
  margin-top: 20px; background: var(--paper);
  border: 1px solid var(--line); border-radius: var(--radius-md);
  box-shadow: var(--shadow-soft); padding: 22px 28px;
}
.r-title {
  display: flex; align-items: center; gap: 8px;
  font-family: var(--serif); font-weight: 900; letter-spacing: -.02em;
  font-size: 19px; color: var(--ink); margin: 0 0 14px;
}
.r-title svg { color: var(--qing); }
.r-sub { font-family: var(--mono); font-size: 11px; color: var(--muted); font-weight: 400; letter-spacing: .1em; }
.r-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.r-item {
  display: flex; flex-direction: column; text-decoration: none;
  background: var(--paper); border: 1px solid var(--line); border-radius: var(--radius-sm);
  box-shadow: var(--shadow-soft);
}
.r-item:hover { transform: translateY(-3px); box-shadow: var(--shadow-hover); }
.r-cover { height: 84px; overflow: hidden; background: var(--paper-deep); border-bottom: 1.5px solid var(--ink); }
.r-cover img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .4s; }
.r-item:hover .r-cover img { transform: scale(1.06); }
.r-body { padding: 10px 12px 12px; }
.r-body h4 {
  margin: 0; font-size: 13.5px; color: var(--ink); line-height: 1.45; font-weight: 700;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.r-meta { font-family: var(--mono); font-size: 10.5px; letter-spacing: .05em; color: var(--qing); margin-top: 6px; display: block; }
@media (max-width: 860px) { .r-grid { grid-template-columns: repeat(2, 1fr); } }

.c-pop-enter-active { transition: opacity var(--dur-block) var(--ease-out), transform var(--dur-block) var(--ease-out); }
.c-pop-enter-from { opacity: 0; transform: translateY(10px); }

/* ---- 分享卡片（html2canvas 截图对象，保持实色与纸底） ---- */
.share-card {
  border: 1px solid var(--line); border-radius: var(--radius-md);
  padding: 22px; background: var(--paper); box-shadow: var(--shadow-soft);
}
.share-title { font-family: var(--serif); font-weight: 900; letter-spacing: -.02em; font-size: 18px; color: var(--ink); }
.share-summary { color: var(--muted); margin: 10px 0; }
.share-meta { font-family: var(--mono); color: var(--gold-ink); font-size: 12px; letter-spacing: .04em; }
.share-ai {
  display: inline-block; margin: 10px 0; padding: 2px 8px;
  background: var(--gold-soft); color: var(--gold-ink);
  border: 1px solid var(--gold-ink); border-radius: var(--radius-sm);
  font-family: var(--mono); font-size: 11px; letter-spacing: .1em;
}
.share-disclaimer { color: var(--muted); font-size: 12px; }
.share-link { margin-top: 12px; word-break: break-all; font-family: var(--mono); font-size: 12px; color: var(--green-deep); }

@media (max-width: 640px) {
  .main-card { padding: 24px 20px; }
  .actions { flex-wrap: wrap; }
}

/* ===== 重设计：长卷阅读 ===== */
.read-progress{position:fixed;top:0;left:0;right:0;height:3px;z-index:60;background:rgba(33,31,25,.12);pointer-events:none}
.read-progress span{display:block;height:100%;background:linear-gradient(90deg,var(--green-deep),var(--gold),var(--cinnabar));transform-origin:0 50%;transform:scaleX(.04)}
@supports (animation-timeline:scroll()){
  .read-progress span{animation:read-grow linear both;animation-timeline:scroll(root);transform:scaleX(0)}
  @keyframes read-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
}
.main-card{border-radius:3px;background-color:#faf6ea;box-shadow:0 18px 36px -24px rgba(33,31,25,.5),inset 0 0 0 5px #faf6ea,inset 0 0 0 6px var(--line-light);padding:30px 38px}
.cat-chip{background:var(--cinnabar);color:#faf6ea;border-color:var(--cinnabar-deep);border-radius:2px;transform:rotate(-1.5deg);box-shadow:inset 0 0 0 1.5px #faf6ea;letter-spacing:.24em}
.title{font-family:var(--display);letter-spacing:.01em;text-wrap:balance}
.meta{border-bottom:3px double var(--ink);color:var(--muted)}
.cover{border:1px solid var(--line-strong);border-radius:2px;box-shadow:inset 0 0 0 5px #faf6ea}
.content{font-family:var(--serif);font-size:16px;line-height:2.05;letter-spacing:.01em;counter-reset:sechead}
.content :deep(p){margin:0 0 1.15em;text-align:justify}
.content :deep(p:first-of-type)::first-letter{font-family:var(--callig);font-size:3.1em;line-height:1;float:left;padding:6px 10px 0 0;color:var(--cinnabar-deep)}
.content :deep(h2),.content :deep(h3){counter-increment:sechead;margin:1.6em 0 .7em;padding-bottom:.35em;border-bottom:1px solid var(--line);color:var(--green-deep)}
.content :deep(h2)::before,.content :deep(h3)::before{content:counter(sechead,decimal-leading-zero)" · ";font-family:var(--mono);font-size:.62em;color:var(--gold-ink);letter-spacing:.1em;vertical-align:.35em}
.content :deep(a){color:var(--qing-deep);text-decoration-color:var(--gold);text-underline-offset:3px}
.content :deep(blockquote){position:relative;margin:1.4em 0 1.4em 18px;padding:14px 20px 14px 52px;background:linear-gradient(90deg,rgba(241,230,203,.75),rgba(241,230,203,.25));border-left:3px solid var(--gold);color:var(--ink-3);font-size:.95em}
.content :deep(blockquote)::before{content:"批";position:absolute;left:12px;top:12px;width:26px;height:26px;display:grid;place-items:center;background:var(--cinnabar);color:#faf6ea;font-family:var(--callig);font-size:15px;border-radius:3px;transform:rotate(-3deg);box-shadow:inset 0 0 0 1.5px #faf6ea,inset 0 0 0 3px var(--cinnabar)}
.content :deep(ul),.content :deep(ol){padding-left:1.4em}
.content :deep(li){margin:.35em 0}
.content :deep(table){width:100%;border-collapse:collapse;font-size:.92em}
.content :deep(th),.content :deep(td){border:1px solid var(--line-strong);padding:8px 10px}
.content :deep(th){background:var(--green-soft);color:var(--green-ink)}
.hl-card{border-left:4px solid var(--gold);border-radius:2px;background:linear-gradient(90deg,rgba(241,230,203,.65),#faf6ea 55%)}
.hl-btn,.hl-f-chip{min-height:44px}
.act-btn{min-height:46px;border-radius:3px}
.comment-card,.related-card{border-radius:3px;background:#faf6ea;box-shadow:0 14px 28px -22px rgba(33,31,25,.5),inset 0 0 0 5px #faf6ea,inset 0 0 0 6px var(--line-light)}
.c-title,.r-title{border-bottom:3px double var(--ink);padding-bottom:10px}
.c-title::before,.r-title::before{content:"";display:inline-block;width:9px;height:9px;margin-right:10px;background:var(--cinnabar);transform:rotate(45deg);vertical-align:2px}
.comment{position:relative;padding:16px 0 16px 14px;border-left:2px solid var(--gold-soft)}
.c-avatar{background:var(--cinnabar);border-radius:3px;transform:rotate(-2deg);box-shadow:inset 0 0 0 1.5px #faf6ea;font-family:var(--serif)}
.c-content{font-family:var(--serif);font-size:14.5px}
.r-item{border-radius:2px;transition:transform .3s var(--ease-out),opacity .3s var(--ease-out)}
.r-item:hover{transform:translateY(-4px)}
@media(max-width:640px){.main-card{padding:22px 18px}.comment-card,.related-card{padding:20px 16px}.content{font-size:15.5px}.content :deep(blockquote){margin-left:0;padding-left:48px}}
@media(prefers-reduced-motion:reduce){.read-progress span{animation:none;transform:scaleX(.04)}.r-item,.cover :deep(img){transition:none}.r-item:hover{transform:none}}


/* ===== 读卷 3D：封面装裱、进度金线如田埂流溪、印章式点赞收藏 ===== */
/* 阅读进度：稻金水流沿田埂金线流动，带水光 */
.read-progress{height:4px;background:repeating-linear-gradient(90deg,rgba(61,81,56,.22) 0 14px,rgba(61,81,56,.1) 14px 28px)}
.read-progress span{
  background:
    repeating-linear-gradient(90deg,rgba(253,250,241,.55) 0 7px,transparent 7px 18px),
    linear-gradient(90deg,var(--green-deep),#d0a55f 55%,var(--cinnabar));
  background-size:36px 100%,100% 100%;
  animation:river-flow 1.5s linear infinite;
  box-shadow:0 1px 7px rgba(208,165,95,.75)}
@supports (animation-timeline:scroll()){
  .read-progress span{animation:read-grow linear both,river-flow 1.5s linear infinite;animation-timeline:scroll(root),auto}
}
@keyframes river-flow{to{background-position:36px 0,0 0}}
/* 标题入场浮起 + 稻金底线如田埂展开 */
.title{animation:title-rise .8s var(--ease-out) both;
  background-image:linear-gradient(90deg,#d0a55f,var(--cinnabar));background-repeat:no-repeat;
  background-position:0 100%;background-size:0% 3px;padding-bottom:8px;
  animation:title-rise .8s var(--ease-out) both,ridge-line 1s var(--ease-out) .35s both}
@keyframes title-rise{from{opacity:0;transform:translateY(22px)}to{opacity:1;transform:none}}
@keyframes ridge-line{to{background-size:38% 3px}}
.cat-chip{box-shadow:0 8px 16px -9px rgba(166,51,31,.8),inset 0 0 0 1.5px rgba(250,246,234,.7);transition:transform .3s var(--ease-out)}
.cat-chip:hover{transform:rotate(1.5deg) translateY(-2px) scale(1.05)}
/* 封面装裱：绫边双框 + 四角压角，倾斜时如立轴微动 */
.cover{transform-style:preserve-3d;padding:10px;background:
    radial-gradient(rgba(143,106,44,.16) 1px,transparent 1.6px),
    linear-gradient(150deg,#f1e6cb,#e7d9b8);
  background-size:14px 14px,auto;
  border:1px solid rgba(143,106,44,.65);border-radius:3px;
  box-shadow:0 28px 44px -28px rgba(33,31,25,.65),inset 0 0 0 4px #faf6ea,inset 0 0 0 5px rgba(143,106,44,.5)}
.cover::before,.cover::after{content:"";position:absolute;width:20px;height:20px;z-index:3;pointer-events:none;border:0 solid var(--cinnabar)}
.cover::before{top:4px;left:4px;border-top-width:2.5px;border-left-width:2.5px}
.cover::after{bottom:4px;right:4px;border-bottom-width:2.5px;border-right-width:2.5px}
.cover-img{border:1px solid rgba(33,31,25,.35)}
/* AI 划重点：批注签浮起 */
.hl-card{transform-style:preserve-3d;box-shadow:0 20px 32px -24px rgba(33,31,25,.6)}
.hl-points li::before{box-shadow:0 3px 7px -3px rgba(143,106,44,.9)}
/* 点赞/收藏：朱砂印/稻金印，激活弹跳 + 光晕扩散 */
.act-btn{position:relative;overflow:visible}
.act-btn::after{content:"";position:absolute;inset:-2px;border-radius:inherit;pointer-events:none;opacity:0;border:2px solid currentColor}
.act-btn.like.active{animation:seal-stamp .5s var(--ease-out)}
.act-btn.fav.active{animation:seal-stamp .5s var(--ease-out)}
.act-btn.like.active::after{animation:seal-halo .7s var(--ease-out)}
.act-btn.fav.active::after{animation:seal-halo .7s var(--ease-out)}
@keyframes seal-stamp{0%{transform:scale(1)}35%{transform:scale(1.14) rotate(-1.6deg)}65%{transform:scale(.97)}100%{transform:scale(1)}}
@keyframes seal-halo{0%{opacity:.75;transform:scale(1)}100%{opacity:0;transform:scale(1.28)}}
.act-btn.like.active{box-shadow:0 12px 22px -12px rgba(166,51,31,.8),inset 0 0 0 1.5px rgba(250,246,234,.55)}
.act-btn.fav.active{box-shadow:0 12px 22px -12px rgba(143,106,44,.85),inset 0 0 0 1.5px rgba(250,246,234,.55)}
/* 相关阅读：档案小签倾斜浮起，封面绫边 */
.r-item{transform-style:preserve-3d;overflow:visible}
.r-cover{border-bottom:3px double rgba(143,106,44,.7)}
.r-item:hover .r-body h4{color:var(--green-deep)}
.comment{transition:transform .28s var(--ease-out),background .28s}
.comment:hover{transform:translateX(5px);background:linear-gradient(90deg,rgba(208,165,95,.12),transparent 65%)}
@media (prefers-reduced-motion:reduce){
  .read-progress span{animation:none}
  .title{animation:none;background-size:38% 3px}
  .cat-chip,.comment{transition:none}
  .cat-chip:hover,.comment:hover{transform:none}
  .act-btn.like.active,.act-btn.fav.active,.act-btn.like.active::after,.act-btn.fav.active::after{animation:none}
}


/* 封面防斜切：去 3D 上下文，图片平铺满框 */
.cover { transform: none !important; transform-style: flat !important; }
.cover .cover-img { width: 100%; height: 300px; display: block; }
.cover :deep(.el-image__inner) { width: 100%; height: 100%; object-fit: cover; display: block; clip-path: none !important; transform: none !important; }
.cover .tilt-glare { display: none !important; }
@media (max-width: 760px) { .cover .cover-img { height: 200px; } }
</style>
