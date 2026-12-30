<template>
  <!-- ================= 05 档案（浓墨一段） ================= -->
  <section id="articles" class="stories" aria-labelledby="stories-title">
    <span class="stories-ridge" aria-hidden="true"></span>
    <div class="section-shell">
      <div class="chapter-grid">
        <header class="chapter-head" v-gather="{ dir: 'down', fx: 'fly' }">
          <span class="chapter-index mono">05</span>
          <span class="chapter-label mono">FIELD ARCHIVE / 档案</span>
          <span class="chapter-note">关于米，值得慢慢读完的事。</span>
          <span class="chapter-vert font-callig" aria-hidden="true">粒粒皆辛苦</span>

          <!-- 卷脊：五个常被问到的检索词，直接接到检索页 -->
          <aside class="chapter-spine" aria-label="归档检索入口">
            <p class="spine-kicker mono">常问五则 / FINDINGS</p>
            <ul class="spine-list spine-links">
              <li v-for="(item, index) in archiveHints" :key="item.q">
                <router-link :to="{ path: '/search', query: { q: item.q } }">
                  <b class="mono">{{ String(index + 1).padStart(2, '0') }}</b>
                  <span>{{ item.label }}</span>
                </router-link>
              </li>
            </ul>
            <p class="spine-foot mono">点一条，带着问题进档案库。</p>
            <span class="spine-seal font-callig" aria-hidden="true">入档</span>
          </aside>
        </header>

        <div class="chapter-body">
          <div class="stories-heading" v-gather="{ dir: 'left', fx: 'wipe' }">
            <h2 id="stories-title" class="font-callig">田野档案</h2>
            <p>不追热点，只把一件事讲明白。</p>
          </div>

          <!-- 档案台账条：把抬头到检索框之间的空档做成可点的栏目索引 -->
          <div class="archive-tally">
            <span class="mono"><b>{{ total || list.length }}</b> 篇在册</span>
            <span class="mono"><b>{{ categories.length || 6 }}</b> 个栏目</span>
            <span class="mono">页 {{ String(pageNum).padStart(2, '0') }} / {{ String(Math.max(1, Math.ceil(total / pageSize))).padStart(2, '0') }}</span>
            <ul class="archive-chips" aria-label="按栏目快速筛选">
              <li v-for="category in categories" :key="category.id">
                <button type="button" :class="{ on: String(categoryId) === String(category.id) }"
                  @click="pickCategory(category.id)">{{ category.name }}</button>
              </li>
            </ul>
          </div>

          <form class="archive-filter" @submit.prevent="searchArticles">
            <label>
              <span class="sr-only">按分类筛选文章</span>
              <select v-model="categoryId" @change="searchArticles">
                <option value="">全部栏目</option>
                <option v-for="category in categories" :key="category.id" :value="category.id">{{ category.name }}</option>
              </select>
            </label>
            <label class="archive-search">
              <span class="sr-only">搜索田野档案</span>
              <input v-model="keyword" type="search" maxlength="40" placeholder="搜一个你好奇的问题，例如：香米为什么香">
            </label>
            <button type="submit" class="mono">检索档案 →</button>
          </form>

          <p v-if="loadError" class="archive-notice mono" role="status">// 知识库暂时未能连接，以下为编辑精选内容。</p>

          <div v-if="loading" class="archive-loading" role="status">
            <span class="loading-line"></span><span class="loading-line"></span><span class="loading-line"></span>
            <p class="mono">// 正在检索田野档案…</p>
          </div>

          <template v-else-if="list.length">
            <router-link :to="articleLink(leadArticle)" class="lead-story ink-card" v-tilt="{ max: 4, lift: 5 }" v-gather="{ dir: 'up', fx: 'zoom' }">
              <figure class="shape-fan">
                <img :src="resolveCover(leadArticle)" :alt="leadArticle.title" loading="lazy" decoding="async">
                <figcaption class="mono">本期首篇 / EDITORS' PICK</figcaption>
              </figure>
              <div class="lead-story-copy" data-depth style="--depth:26px">
                <span class="story-category mono">{{ leadArticle.categoryName || '风土档案' }}</span>
                <h3 class="font-callig">{{ leadArticle.title }}</h3>
                <p>{{ leadArticle.summary }}</p>
                <div class="story-meta mono">
                  <span>阅读 {{ leadArticle.viewCount || 0 }}</span>
                  <span>全文约 6 分钟</span>
                  <span v-if="leadArticle.aiLabel === 1">AI 辅助整理</span>
                </div>
                <span class="read-story">读这篇 <b aria-hidden="true">↗</b></span>
              </div>
            </router-link>

            <div class="story-list">
              <router-link v-for="(article, index) in restArticles" :key="article.id || article.title"
                :to="articleLink(article)" class="story-row" v-gather="{ dir: index % 2 ? 'right' : 'left', fx: 'fly', delay: index * 60 }">
                <span class="story-index mono">{{ String(index + 2).padStart(2, '0') }}</span>
                <span class="story-category mono">{{ article.categoryName || '稻米百科' }}</span>
                <div class="story-row-main">
                  <h3>{{ article.title }}</h3>
                  <p>{{ article.summary }}</p>
                </div>
                <span class="story-views mono">阅读 {{ article.viewCount || 0 }}</span>
                <span class="story-arrow" aria-hidden="true">↗</span>
              </router-link>
            </div>
          </template>

          <div v-else class="archive-empty">
            <span class="mono">// 未找到这一页</span>
            <h3 class="font-callig">田野很大，换个关键词试试。</h3>
            <button type="button" class="mono" @click="resetFilters">查看全部档案</button>
          </div>

          <nav v-if="total > pageSize" class="archive-pagination mono" aria-label="文章分页">
            <button type="button" :disabled="pageNum === 1" @click="changePage(pageNum - 1)">← 上一页</button>
            <span>{{ String(pageNum).padStart(2, '0') }} / {{ String(Math.ceil(total / pageSize)).padStart(2, '0') }}</span>
            <button type="button" :disabled="pageNum >= Math.ceil(total / pageSize)" @click="changePage(pageNum + 1)">下一页 →</button>
          </nav>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { articlePage, categoryList } from '../../api'

/* 05 卷卷脊：五个常被问到的检索词 */
const archiveHints = [
  { q: '香米为什么香', label: '香米为什么香' },
  { q: '稻鸭共作', label: '稻鸭共作怎么种' },
  { q: '丝苗米', label: '丝苗米是什么米' },
  { q: '新米储存', label: '新米怎么存' },
  { q: '煲仔饭', label: '煲仔饭的火候' }
]

const editorPicks = [
  {
    title: '香米为什么香？从一粒稻谷里的香气说起',
    summary: '香气不是添加出来的。品种、土壤、成熟度与储存方式，共同决定了一锅饭揭开锅盖时的第一缕香。',
    categoryName: '品种图鉴', coverImage: '/images/variety-xiangzhan.webp', viewCount: 1286
  },
  {
    title: '流溪河的水，怎样走进一块稻田？',
    summary: '顺着水系与地势，看懂从化稻作区的灌溉智慧。',
    categoryName: '产地风土', coverImage: '/images/banner-terrace.jpg', viewCount: 936
  },
  {
    title: '稻花并不香，为什么依然值得等待？',
    summary: '短暂的扬花期，决定了稻谷能否顺利灌浆成熟。',
    categoryName: '农事四季', coverImage: '/images/late-season-ears.jpg', viewCount: 754
  },
  {
    title: '新米到家，怎样存住这一季的风味？',
    summary: '温度、湿度与密封方式，都是饭香能否留住的细节。',
    categoryName: '储存选购', coverImage: '/images/rice-jar.webp', viewCount: 681
  },
  {
    title: '一锅煲仔饭，火候到底改变了什么？',
    summary: '从淀粉糊化到锅底饭焦，讲清一锅饭里的物理与化学。',
    categoryName: '米食厨房', coverImage: '/images/claypot-moody.webp', viewCount: 1102
  }
]

const list = ref(editorPicks)
const categories = ref([])
const categoryId = ref('')
const keyword = ref('')
const pageNum = ref(1)
const pageSize = 5
const total = ref(0)
const loading = ref(false)
const loadError = ref(false)
const leadArticle = computed(() => list.value[0])
const restArticles = computed(() => list.value.slice(1))

const resolveCover = (article) => {
  const cover = article.coverImage
  if (!cover) return '/images/rice-package-label.webp'
  if (cover.startsWith('/') || cover.startsWith('http')) return cover
  return `/images/${cover.replace(/\.jpg$/, '')}.jpg`
}
const articleLink = (article) => article.id ? `/article/${article.id}` : '/articles'

const load = async () => {
  loading.value = true
  loadError.value = false
  try {
    const res = await articlePage({
      pageNum: pageNum.value,
      pageSize,
      categoryId: categoryId.value || undefined,
      keyword: keyword.value.trim() || undefined
    })
    list.value = res.records || []
    total.value = res.total || 0
  } catch {
    loadError.value = true
    total.value = 0
    const term = keyword.value.trim().toLowerCase()
    list.value = pageNum.value === 1
      ? editorPicks.filter(article => !term || `${article.title}${article.summary}`.toLowerCase().includes(term))
      : []
  } finally {
    loading.value = false
  }
}

const searchArticles = () => {
  pageNum.value = 1
  load()
}
const pickCategory = (id) => {
  categoryId.value = String(categoryId.value) === String(id) ? '' : id
  searchArticles()
}
const resetFilters = () => {
  categoryId.value = ''
  keyword.value = ''
  pageNum.value = 1
  load()
}
const changePage = (page) => {
  pageNum.value = page
  load()
  scrollToArticles()
}
const scrollToArticles = () => {
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  document.getElementById('articles')?.scrollIntoView({ behavior: reduced ? 'auto' : 'smooth' })
}

onMounted(async () => {
  try {
    categories.value = await categoryList()
  } catch {
    categories.value = []
  }
  await load()
})
</script>

<style scoped>
/* 章节骨架/卷脊共享样式在 Home.vue 以 :deep 提供（五卷共用一份）；本文件只放 05 卷自有样式。 */
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0, 0, 0, 0); white-space: nowrap; border: 0; }
#articles .chapter-index { color: rgba(250, 246, 234, .28); }

/* ---------- 05 档案：浓墨一段 ---------- */
/* 整卷间错：卷首纸 → 01 墨 → 02 纸 → 03 墨 → 04 纸 → 05 墨 → 落款纸 */
.stories {
  position: relative; padding-block: var(--section-space);
  color: var(--ink);
  /* 墨段：纸底文字变量整体反相 */
  --ink: #f2ecdd;
  --ink-strong: #fffdf7;
  --ink-2: #ded4bd;
  --ink-3: rgba(250, 246, 234, .84);
  --muted: rgba(250, 246, 234, .76);
  --gold: #d9bb7f;
  --gold-ink: #ecd8a6;
  --gold-soft: #f4e6c2;
  --paper-muted: rgba(250, 246, 234, .58);
  --line: rgba(250, 246, 234, .18);
  --line-strong: rgba(250, 246, 234, .42);
  --green: #93ae84;
  --green-deep: #a9c39b;
  --ink-15: rgba(250, 246, 234, .16);
  --ink-40: rgba(250, 246, 234, .40);
  --vert-ink: rgba(250, 246, 234, .38);
  background:
    linear-gradient(112deg, rgba(250, 246, 234, .045) 0%, transparent 36%, transparent 64%, rgba(217, 187, 127, .045) 100%),
    linear-gradient(180deg, #1b1912, #17160f 50%, #1d1b14);
  border-block: 1px solid rgba(250, 246, 234, .14);
  overflow: hidden;
}
/* 卷内气韵：与 01 卷同源，节奏与方向错开，让两段墨卷不同步呼吸 */
.stories::before {
  content: "";
  position: absolute; inset: -1%;
  z-index: 0;
  pointer-events: none;
  background:
    linear-gradient(248deg,
      rgba(250, 246, 234, .09) 0%,
      rgba(250, 246, 234, .028) 24%,
      transparent 44%,
      transparent 58%,
      rgba(147, 174, 132, .035) 78%,
      rgba(147, 174, 132, .072) 100%);
  animation: aura-drift 21s ease-in-out infinite alternate-reverse;
}
/* 顶部山脊与「档」水印：与 02 那次镜像成对，两段纸章各有一道过渡 */
.stories-ridge {
  position: absolute; left: 0; right: 0; top: 0; height: 96px;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='900' height='96' viewBox='0 0 900 96' preserveAspectRatio='none'%3E%3Cpath d='M0 96 L0 70 L64 44 L120 64 L182 30 L248 62 L312 24 L378 56 L442 36 L508 66 L566 28 L630 56 L696 22 L760 54 L824 34 L874 58 L900 44 L900 96 Z' fill='rgba(250,246,234,0.05)'/%3E%3C/svg%3E");
  background-size: 100% 100%;
  transform: scaleX(-1);
  pointer-events: none;
}
.stories::after {
  content: "档"; position: absolute; right: -20px; bottom: -60px;
  font-family: var(--callig); font-size: 240px; line-height: 1;
  color: rgba(250, 246, 234, .04);
  pointer-events: none;
}
/* 头条那张大卡是一张白纸压在墨章上：卡内文字变量还原成墨色 */
.stories .lead-story {
  --ink: #211f19;
  --ink-strong: #0d0c0a;
  --ink-2: #2a261f;
  --ink-3: #3c362a;
  --muted: #443e30;
  --gold-ink: #55401a;
  --paper-muted: #4c4638;
  --line: rgba(33, 31, 25, .14);
  --line-strong: rgba(33, 31, 25, .32);
  background: linear-gradient(180deg, var(--paper-warm), var(--paper));
  color: var(--ink);
  box-shadow: 0 24px 50px -34px rgba(0, 0, 0, .9);
}
/* 筛选条、列表在浓墨底上：给一层极淡的纸色底，避免控件看不见 */
.stories .archive-filter { background: rgba(250, 246, 234, .05); }
.stories .archive-filter select option { background: #1b1912; color: #f2ecdd; }
.stories .archive-filter button { background: var(--ink-strong); color: #17160f; }
.stories .archive-filter button:hover { background: var(--green-deep); color: #14130d; }
.stories .story-row:hover { background: rgba(250, 246, 234, .055); }
.stories .archive-empty button:hover { color: #17160f; }
.stories .archive-pagination button:hover:not(:disabled) { color: #17160f; }

.stories-heading { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; flex-wrap: wrap; margin-bottom: clamp(12px, 1.4vw, 18px); }
.stories-heading h2 { margin: 0; font-weight: 400; font-size: clamp(42px, 5vw, 80px); line-height: 1; letter-spacing: .03em; color: var(--ink-strong); }
.stories-heading p { margin: 0 0 8px; color: var(--ink-3); font-size: 13px; }

/* 台账条：三枚计数 + 可点栏目索引，填住抬头与检索框之间的空档 */
.archive-tally {
  display: flex; align-items: center; flex-wrap: wrap;
  gap: 8px 22px;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(250, 246, 234, .16);
}
.archive-tally > span { color: rgba(250, 246, 234, .56); font-size: 10px; letter-spacing: .14em; }
.archive-tally > span b { color: var(--ink-strong); font-family: var(--callig); font-size: 17px; font-weight: 400; letter-spacing: 0; margin-right: 3px; }
.archive-chips { display: flex; flex-wrap: wrap; gap: 6px; margin: 0 0 0 auto; padding: 0; list-style: none; }
.archive-chips button {
  padding: 4px 10px;
  border: 1px solid rgba(250, 246, 234, .2);
  background: rgba(250, 246, 234, .05);
  color: rgba(250, 246, 234, .72);
  font-family: var(--serif); font-size: 12px;
  cursor: pointer;
  transition: background var(--dur-base), color var(--dur-base), border-color var(--dur-base);
}
.archive-chips button:hover { background: rgba(250, 246, 234, .12); color: var(--ink-strong); }
.archive-chips button.on { background: var(--ink-strong); border-color: var(--ink-strong); color: #17160f; }

.archive-filter {
  display: grid; grid-template-columns: 190px 1fr auto;
  margin-bottom: 16px;
  border: 1px solid var(--line-strong);
  background: var(--paper-warm);
  overflow: hidden;
}
.archive-filter label { border-right: 1px solid var(--line); }
.archive-filter select, .archive-filter input {
  width: 100%; min-height: 48px; padding: 0 16px;
  border: 0; outline: 0; background: transparent;
  color: var(--ink); font-family: var(--sans); font-size: 13px;
}
.archive-filter select {
  appearance: none;
  background-image: linear-gradient(45deg, transparent 50%, var(--ink-3) 50%), linear-gradient(135deg, var(--ink-3) 50%, transparent 50%);
  background-position: calc(100% - 22px) 21px, calc(100% - 16px) 21px;
  background-size: 6px 6px; background-repeat: no-repeat;
}
.archive-filter select option { background: var(--paper); color: var(--ink); }
.archive-filter input::placeholder { color: var(--paper-muted); }
.archive-filter select:focus-visible, .archive-filter input:focus-visible { box-shadow: inset 0 -2px 0 var(--ink); }
.archive-filter button {
  min-width: 170px; border: 0;
  background: var(--ink); color: var(--paper-warm);
  font-size: 12px; letter-spacing: .1em; cursor: pointer;
  transition: background var(--dur-fast);
}
.archive-filter button:hover { background: var(--green-deep); }
.archive-notice { margin: 0 0 18px; padding: 10px 14px; border-left: 3px solid var(--gold); color: var(--gold-ink); font-size: 11px; letter-spacing: .06em; }
.archive-loading { padding: 70px 0; text-align: center; }
.loading-line { display: block; width: min(420px, 70%); height: 1.5px; margin: 14px auto; background: linear-gradient(90deg, transparent, var(--ink-40), transparent); animation: loading-sweep 1.5s ease-in-out infinite; }
.loading-line:nth-child(2) { animation-delay: .18s; width: min(320px, 58%); }
.loading-line:nth-child(3) { animation-delay: .36s; width: min(240px, 46%); }
@keyframes loading-sweep { 0% { opacity: .15; transform: scaleX(.4); } 50% { opacity: 1; transform: scaleX(1); } 100% { opacity: .15; transform: scaleX(.4); } }
.archive-loading p { color: var(--muted); font-size: 11px; letter-spacing: .14em; }

.lead-story {
  display: grid; grid-template-columns: 1.05fr 1fr;
  height: clamp(226px, 26vh, 286px);
  overflow: hidden;
}
.lead-story figure { position: relative; margin: 0; overflow: hidden; }
.lead-story img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; filter: grayscale(.05) sepia(.04) saturate(1.04) brightness(1.01); background: linear-gradient(135deg, #efe3c2, #e2d3ac); transition: transform 6s var(--ease-out), filter .8s; }
.lead-story:hover img { transform: scale(1.04); filter: grayscale(0) saturate(1.1) brightness(1.02); }
.lead-story figcaption {
  position: absolute; left: 16px; top: 16px; z-index: 2;
  padding: 5px 10px;
  border: 1px solid rgba(166, 51, 31, .6);
  background: rgba(23, 22, 16, .82);
  color: var(--cinnabar-soft);
  font-size: 9px; letter-spacing: .14em;
}
.lead-story-copy { display: flex; flex-direction: column; padding: clamp(16px, 2vw, 28px); }
.story-category { color: var(--gold-ink); font-size: 10px; letter-spacing: .18em; }
.lead-story h3 { margin: 12px 0 8px; font-weight: 400; font-size: clamp(22px, 2.2vw, 34px); line-height: 1.3; letter-spacing: .03em; color: var(--ink); }
.lead-story-copy p { margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 13px; line-height: 1.85; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.story-meta { display: flex; gap: 18px; flex-wrap: wrap; margin-top: 12px; color: var(--muted); font-size: 10px; letter-spacing: .08em; }
.read-story {
  display: flex; justify-content: space-between; align-items: center;
  min-height: 44px; margin-top: auto; padding-top: 12px;
  border-top: 1px solid var(--line);
  color: var(--ink); font-size: 13px; letter-spacing: .1em;
}
.read-story b { font-size: 22px; font-weight: 400; color: var(--cinnabar); transition: transform var(--dur-base) var(--ease-out); }
.lead-story:hover .read-story b { transform: translate(5px, -5px); }

.story-list { display: flex; flex-direction: column; margin-top: 8px; }
.story-row {
  position: relative;
  display: grid; grid-template-columns: 46px 124px 1fr auto auto;
  gap: clamp(14px, 1.8vw, 28px);
  align-items: center;
  min-height: 64px; padding: 9px 10px;
  border-bottom: 1px solid var(--line);
  color: var(--ink);
  transform-origin: left center;
  transition: padding-left var(--dur-base) var(--ease-out), background var(--dur-base), transform .45s var(--ease-out), box-shadow .45s var(--ease-out);
}
.story-row::before {
  content: ""; position: absolute; left: 0; top: 0; bottom: 0;
  width: 2px; background: var(--cinnabar);
  transform: scaleY(0); transform-origin: top;
  transition: transform var(--dur-base) var(--ease-out);
}
.story-row:hover {
  padding-left: 22px; background: rgba(33, 31, 25, .03);
  transform: perspective(900px) rotateY(-2deg) translateZ(8px);
  box-shadow: -12px 16px 28px -22px rgba(0, 0, 0, .65);
}
.story-row:hover::before { transform: scaleY(1); }
.story-index { color: var(--paper-muted); font-size: 12px; }
.story-row .story-category { color: var(--gold-ink); }
.story-row h3 { margin: 0 0 4px; font-family: var(--display); font-weight: 400; font-size: 18px; line-height: 1.4; letter-spacing: .02em; transition: color var(--dur-fast); }
.story-row:hover h3 { color: var(--green-deep); }
.story-row p { margin: 0; max-width: 560px; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 1; -webkit-box-orient: vertical; color: var(--ink-3); font-size: 12px; }
.story-views { color: var(--paper-muted); font-size: 10px; letter-spacing: .06em; }
.story-arrow { color: var(--paper-muted); font-size: 19px; transition: transform var(--dur-base) var(--ease-out), color var(--dur-fast); }
.story-row:hover .story-arrow { transform: translate(4px, -4px); color: var(--cinnabar); }

.archive-empty { padding: 74px 0; text-align: center; border: 1px dashed var(--line-strong); }
.archive-empty > span { color: var(--gold-ink); font-size: 11px; letter-spacing: .14em; }
.archive-empty h3 { margin: 12px 0 22px; font-weight: 400; font-size: 28px; color: var(--ink); }
.archive-empty button { min-height: 48px; padding: 0 22px; border: 1px solid var(--ink); background: transparent; color: var(--ink); font-size: 12px; letter-spacing: .08em; cursor: pointer; transition: background-color var(--dur-fast), border-color var(--dur-fast), color var(--dur-fast); }
.archive-empty button:hover { background: var(--ink); color: var(--paper-warm); }

.archive-pagination { display: flex; align-items: center; justify-content: center; gap: 22px; margin-top: 18px; }
.archive-pagination button { min-height: 40px; padding: 0 16px; border: 1px solid var(--line-strong); background: transparent; color: var(--ink); font-size: 12px; cursor: pointer; transition: background-color var(--dur-fast), border-color var(--dur-fast), color var(--dur-fast); }
.archive-pagination button:hover:not(:disabled) { border-color: var(--ink); background: var(--ink); color: var(--paper-warm); }
.archive-pagination button:disabled { opacity: .3; cursor: not-allowed; }
.archive-pagination span { color: var(--muted); font-size: 11px; }

/* 一卷一屏（原 Home.vue 同名段，本卷一份）：段内 flex 居中，窄屏/超长时允许变高 */
.stories {
  --screen-pad: clamp(32px, 4.4vh, 52px);
  display: flex;
  align-items: center;
  min-height: 100vh;
  min-height: 100svh;
  padding-block: var(--screen-pad);
}
.stories > .section-shell { width: 100%; }

@keyframes aura-drift {
  0% { transform: translate3d(-1.8%, 1.2%, 0) scale(1); opacity: .78; }
  50% { opacity: 1; }
  100% { transform: translate3d(1.8%, -1.4%, 0) scale(1.07); opacity: .88; }
}

/* 气韵伪元素在正文之上；把卷内两块正文提到 1 层（原 Home.vue 卷内气韵段） */
.stories .chapter-head, .stories .chapter-body { position: relative; z-index: 1; }

@media (prefers-reduced-motion: reduce) {
  .stories::before { animation: none; }
}

/* 响应式（原 Home.vue 响应式段中 05 卷部分） */
@media (max-width: 1100px) {
  .lead-story { grid-template-columns: 1fr 1fr; }
}
@media (max-width: 760px) {
  .archive-filter { grid-template-columns: 1fr; }
  .archive-filter label { border-right: 0; border-bottom: 1px solid var(--line); }
  .archive-filter button { min-height: 54px; }
  .story-row { grid-template-columns: 40px 1fr auto; }
  .story-row .story-category { display: none; }
  .story-row p { display: none; }
  .lead-story { grid-template-columns: 1fr; height: auto; }
  .lead-story figure { aspect-ratio: 16 / 9; }
}

/* ===== 3D 增强：档案行侧翻加深 / 首篇金泽 / 栏目签浮起 ===== */
.story-row:hover {
  transform: perspective(900px) rotateY(-3.2deg) translateZ(14px) translateY(-2px);
  box-shadow: -16px 22px 34px -22px rgba(0,0,0,.75), inset 0 1px 0 rgba(250,246,234,.14);
  background: linear-gradient(90deg, rgba(208,165,95,.14), rgba(250,246,234,.03) 55%);
}
.story-row::before { background: linear-gradient(180deg, var(--cinnabar), #d0a55f); width: 3px; }
.story-row:hover .story-index { color: #e8c476; text-shadow: 0 0 12px rgba(208,165,95,.6); }
.lead-story { position: relative; overflow: hidden; }
.lead-story::after {
  content: ""; position: absolute; top: -20%; bottom: -20%; left: -45%; width: 30%;
  background: linear-gradient(100deg, transparent, rgba(255,236,190,.3), transparent);
  transform: skewX(-16deg); pointer-events: none; z-index: 3;
  transition: left 1.1s var(--ease-out);
}
.lead-story:hover::after { left: 118%; }
.archive-chips button { transition: transform .3s var(--ease-out), background .25s, color .25s, box-shadow .3s; }
.archive-chips button:hover { transform: translateY(-3px); box-shadow: 0 10px 18px -10px rgba(0,0,0,.6); }
.archive-chips button.on { box-shadow: 0 8px 20px -8px rgba(208,165,95,.65); }
.archive-tally > span b { text-shadow: 0 0 16px rgba(208,165,95,.45); }
.stories-heading h2 { text-shadow: 0 18px 36px rgba(0,0,0,.5); }
@media (prefers-reduced-motion: reduce) {
  .story-row:hover, .archive-chips button:hover { transform: none; }
  .lead-story::after { display: none; }
}

</style>
