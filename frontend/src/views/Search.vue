<template>
  <div class="page-container search-page paper-page">
    <ChapterRail no="02" title="检索" />

    <!-- 书眉：一行说完“这是什么”，搜索框紧接其后，第一屏就能直接搜 -->
    <PageBar kicker="SEMANTIC SEARCH · 语义检索" title="全站搜索" mark="索" v-reveal>
      <template #desc>基于向量的语义检索——不用猜关键词，用自然语言描述你想知道的</template>
      <template #tools>
        <button type="button" class="st-btn" @click="moreOpen = true">检索历史 ▸</button>
      </template>
    </PageBar>

    <!-- 大搜索框 -->
    <form class="big-search fx-card" v-tilt="{ max: 2, lift: 5 }" v-reveal="1" @submit.prevent="doSearch">
      <svg width="20" height="20" viewBox="0 0 24 24" fill="none" aria-hidden="true">
        <circle cx="10.5" cy="10.5" r="6.5" stroke="currentColor" stroke-width="2" />
        <path d="m15.5 15.5 4.5 4.5" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
      </svg>
      <span class="index-seal" aria-hidden="true">检</span>
      <input v-model="kw" type="search" placeholder="例如：香米怎么煮更好吃 / 储存方法 / 晚造稻…" maxlength="60" />
      <button type="submit" class="search-btn">搜 索</button>
    </form>

    <!-- 未搜索时的引导：把原来这片 400px 空白换成可直接点的示例检索 -->
    <div v-if="!searched" class="search-hints" v-reveal="2">
      <p class="sh-label mono">不知道从哪问起？试试这些</p>
      <div class="sh-grid">
        <button v-for="q in samples" :key="q" type="button" class="sh-item" v-tilt="{ max: 5, lift: 6 }" @click="doSearch(q)">
          <span class="sh-q">{{ q }}</span>
          <span class="sh-go mono">检索 →</span>
        </button>
      </div>
      <p class="sh-note">按语义匹配，描述越具体越好；也可以直接写一句你日常的疑问。</p>
    </div>

    <div v-if="searched" class="mode-line" v-reveal="2">
      <el-tag :type="semantic ? 'success' : 'warning'" effect="plain" size="small" round>
        {{ semantic ? '语义检索' : '关键词检索' }}
      </el-tag>
      共找到 <b>{{ results.articles.length }}</b> 篇文章 · <b>{{ results.knowledge.length }}</b> 条知识库资料
    </div>

    <!-- 文章结果 -->
    <section v-if="searched && results.articles.length" class="sec" v-reveal="2">
      <h2 class="sec-title font-display"><i class="dot dot-green"></i>相关文章</h2>
      <div class="a-grid">
        <router-link v-for="(h, i) in results.articles" :key="h.article.id" :to="`/article/${h.article.id}`"
          class="a-card fx-card" v-tilt="{ max: 6, lift: 7 }"
          v-gather="{ dir: i % 2 ? 'right' : 'left', fx: 'fly', delay: 60 + i * 60 }">
          <div class="a-cover">
            <img v-if="h.article.coverImage" :src="h.article.coverImage" :alt="h.article.title" loading="lazy" decoding="async" />
            <span class="score-chip" data-depth style="--depth:30px">相关度 {{ Math.round(h.score * 100) }}%</span>
          </div>
          <div class="a-body" data-depth style="--depth:16px">
            <h3>{{ h.article.title }}</h3>
            <p>{{ h.article.summary }}</p>
            <span class="a-meta">{{ h.article.categoryName }} · {{ h.article.viewCount || 0 }} 次浏览</span>
          </div>
        </router-link>
      </div>
    </section>
    <el-empty v-else-if="searched" description="没有找到相关文章，换个说法试试" :image-size="90" />

    <!-- 知识库资料 -->
    <section v-if="searched && results.knowledge.length" class="sec" v-reveal="3">
      <h2 class="sec-title font-display"><i class="dot dot-gold"></i>知识库资料</h2>
      <div class="k-list">
        <div v-for="(k, i) in results.knowledge" :key="i" class="k-card" v-tilt="{ max: 3.5, lift: 5 }"
          v-gather="{ dir: i % 2 ? 'down' : 'up', fx: 'fly', delay: 80 + i * 60 }">
          <div class="k-head">
            <span class="k-title font-display">{{ k.title }}</span>
            <span class="k-score" data-depth style="--depth:24px">{{ Math.round(k.score * 100) }}%</span>
          </div>
          <p class="k-snippet">{{ k.snippet }}</p>
          <span v-if="k.sourceUnit" class="k-src">来源：{{ k.sourceUnit }}</span>
        </div>
      </div>
    </section>

    <!-- 覆盖式侧栏：相关度分布（ECharts）+ 本机检索历史 + 检索提示 -->
    <StageDrawer v-model="moreOpen" title="检索台" kicker="SEARCH DESK · 检索台" theme="paper-drawer" handle="检索历史">
      <section v-if="searched && scoreRows.length" class="sd-sec">
        <p class="sd-sec-t">本次相关度 <b>文章命中前 {{ scoreRows.length }} 条</b></p>
        <EChart v-if="moreOpen" :option="scoreOption" :height="scoreRows.length * 34 + 20 + 'px'" />
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">检索历史 <b>只保存在本机浏览器</b></p>
        <button v-for="(h, i) in history" :key="h + i" type="button" class="sd-row" @click="doSearch(h); moreOpen = false">
          <b>{{ String(i + 1).padStart(2, '0') }}</b><span>{{ h }}</span><em>再查 →</em>
        </button>
        <p v-if="!history.length" class="sd-note">还没有记录。搜过一次之后，最近 12 条会留在这里。</p>
        <button v-else type="button" class="st-btn ghost" @click="clearHistory">清空历史</button>
      </section>
      <section class="sd-sec">
        <p class="sd-sec-t">怎么问更准</p>
        <p class="sd-note">语义检索按“意思”找，不按字面：写一句完整的话比堆关键词更有效；结果里的相关度是模型给出的匹配程度，只用于排序参考，不是事实判定。</p>
      </section>
    </StageDrawer>
  </div>
</template>

<script setup>
import { computed, defineAsyncComponent, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { semanticSearch } from '../api'
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'
import StageDrawer from '../components/StageDrawer.vue'
/* ECharts 只在侧栏打开时才需要：异步组件 + v-if=moreOpen 门控 */
const EChart = defineAsyncComponent(() => import('../components/EChart.vue'))

const route = useRoute()
const router = useRouter()

const kw = ref('')
const searched = ref(false)
const semantic = ref(false)
const results = ref({ articles: [], knowledge: [] })
const loading = ref(false)

/* 侧栏：检索历史只存本机，不上传 */
const moreOpen = ref(false)
const HISTORY_KEY = 'chrm.search.history'
const history = ref(readHistory())
function readHistory() {
  try { const v = JSON.parse(localStorage.getItem(HISTORY_KEY) || '[]'); return Array.isArray(v) ? v.filter((x) => typeof x === 'string').slice(0, 12) : [] } catch { return [] }
}
const pushHistory = (q) => {
  history.value = [q, ...history.value.filter((x) => x !== q)].slice(0, 12)
  try { localStorage.setItem(HISTORY_KEY, JSON.stringify(history.value)) } catch { /* 隐私模式等存不了就算了 */ }
}
const clearHistory = () => {
  history.value = []
  try { localStorage.removeItem(HISTORY_KEY) } catch { /* ignore */ }
}

/* 侧栏：本次文章命中的相关度横向条图（数据就是接口返回的 score） */
const scoreRows = computed(() => results.value.articles.slice(0, 8).map((h) => ({
  title: h.article.title, value: Math.round(h.score * 100)
})))
const scoreOption = computed(() => ({
  backgroundColor: 'transparent',
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, backgroundColor: '#fdfaf1', borderColor: '#4a626b', textStyle: { color: '#211f19', fontSize: 12 }, formatter: (p) => `${p[0].name}<br/>相关度 ${p[0].value}%` },
  grid: { left: 8, right: 40, top: 4, bottom: 4, containLabel: true },
  xAxis: { type: 'value', max: 100, show: false },
  yAxis: {
    type: 'category', inverse: true,
    data: scoreRows.value.map((r) => r.title),
    axisLine: { show: false }, axisTick: { show: false },
    axisLabel: { color: '#443e30', fontSize: 11, width: 120, overflow: 'truncate', formatter: (v) => v.length > 9 ? v.slice(0, 9) + '…' : v }
  },
  series: [{
    type: 'bar', barWidth: 10, data: scoreRows.value.map((r) => r.value),
    label: { show: true, position: 'right', color: '#8f6a2c', fontSize: 11, formatter: '{c}%' },
    itemStyle: { borderRadius: 2, color: { type: 'linear', x: 0, y: 0, x2: 1, y2: 0, colorStops: [{ offset: 0, color: '#34474f' }, { offset: 1, color: '#4a626b' }] } },
    emphasis: { itemStyle: { color: '#8f6a2c' } }
  }],
  animationDurationUpdate: 200,
  animationEasingUpdate: 'cubicOut'
}))

// 未搜索时的示例问句：只作入口提示，不是结论，点一下就直接发起检索
const samples = [
  '香米怎么煮更好吃',
  '晚造稻和早造稻有什么不一样',
  '新米怎么存放不容易返潮',
  '从化丝苗米为什么叫丝苗',
  '米粒上的白点是什么（垩白）',
  '从化的稻田靠什么水灌溉'
]

const doSearch = async (q) => {
  const keyword = (typeof q === 'string' ? q : kw.value).trim()
  if (!keyword) return
  kw.value = keyword
  pushHistory(keyword)
  loading.value = true
  try {
    const res = await semanticSearch(keyword)
    results.value = res || { articles: [], knowledge: [] }
    semantic.value = !!results.value.semantic
    searched.value = true
    if (route.query.q !== keyword) router.replace({ query: { q: keyword } })
  } catch {
    results.value = { articles: [], knowledge: [] }
    searched.value = true
  } finally {
    loading.value = false
  }
}

// 支持导航栏搜索框带 q 参数进入
watch(() => route.query.q, (q) => { if (q && q !== kw.value) doSearch(q) }, { immediate: true })
</script>

<style scoped>
.search-page { padding: 8px 0 30px; }

/* 大搜索框：宣纸纸卡 + 淡墨线，focus 转稻绿。贴左排布，与刊头同一条内容带 */
.big-search {
  display: flex; align-items: center; gap: 12px;
  background: var(--paper); border: 1px solid var(--line-strong);
  border-radius: var(--radius-md); padding: 8px 10px 8px 18px; margin: 0 0 18px;
  max-width: 860px; color: var(--muted);
  box-shadow: var(--shadow-soft);
  transition: box-shadow var(--dur-fast);
}
.big-search:focus-within { box-shadow: 0 0 0 1.5px var(--green) inset, var(--shadow-soft); }
.big-search input {
  flex: 1; border: none; outline: none; background: transparent;
  font-size: 15px; color: var(--ink); font-family: var(--sans);
}
.big-search input::placeholder { color: var(--paper-muted); }
.big-search input::-webkit-search-cancel-button { -webkit-appearance: none; appearance: none; }
.search-btn {
  flex: none; cursor: pointer; font-family: var(--sans);
  background: var(--green); color: var(--paper);
  border: 1px solid var(--green-deep); border-radius: var(--radius-sm);
  padding: 9px 24px; font-size: 14px; font-weight: 600; letter-spacing: .2em;
  box-shadow: 0 1px 0 rgba(43, 41, 36, .15);
  transition: transform var(--dur-fast), box-shadow var(--dur-fast), background var(--dur-fast);
}
.search-btn:hover { transform: translateY(-1px); background: var(--green-deep); box-shadow: var(--shadow-hover); }
.search-btn:active { transform: translateY(0); box-shadow: 0 1px 0 rgba(43, 41, 36, .2); }
.search-btn { position: relative; }
.search-btn::after {
  content: ""; position: absolute; inset: 0; border-radius: inherit;
  border: 1px solid var(--green); pointer-events: none; opacity: 0;
}
.search-btn:active::after { animation: sonar .6s var(--ease-out); }
@keyframes sonar { 0% { opacity: .7; transform: scale(1); } 100% { opacity: 0; transform: scale(1.6); } }

.mode-line { text-align: left; font-size: 13px; color: var(--muted); margin-bottom: 18px; }
.mode-line b { color: var(--green-deep); font-family: var(--mono); letter-spacing: .06em; }

/* 未搜索引导：两列示例问句，直接把下面那片空白变成可点的入口 */
.search-hints { margin: 0 0 22px; max-width: 860px; }
.sh-label {
  margin: 0 0 10px; padding-top: 12px;
  border-top: 1px solid var(--line);
  color: var(--green-deep); font-size: 10.5px; letter-spacing: .16em;
}
.sh-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; }
@media (max-width: 1100px) { .sh-grid { grid-template-columns: 1fr 1fr; } }
@media (max-width: 640px) { .sh-grid { grid-template-columns: 1fr; } }
.sh-item {
  display: flex; align-items: center; justify-content: space-between; gap: 14px;
  padding: 13px 16px; text-align: left; cursor: pointer;
  background: var(--paper); border: 1px solid var(--line);
  border-radius: var(--radius-sm); color: var(--ink);
  font-family: var(--sans); font-size: 13.5px;
  transition: border-color var(--dur-fast), background var(--dur-fast), transform var(--dur-fast);
}
.sh-item:hover { border-color: var(--green); background: var(--green-soft); transform: translateY(-2px); }
.sh-q { flex: 1; line-height: 1.5; }
.sh-go { flex: none; color: var(--muted); font-size: 10px; letter-spacing: .12em; }
.sh-item:hover .sh-go { color: var(--green-deep); }
.sh-note { margin: 12px 0 0; color: var(--muted); font-size: 11.5px; line-height: 1.8; }
@media (max-width: 640px) {
  .sh-grid { grid-template-columns: 1fr; }
  .sh-item { padding: 11px 14px; }
}

.sec { margin-bottom: 30px; }
.sec-title {
  font-size: 19px; color: var(--ink); letter-spacing: -.02em;
  display: flex; align-items: center; gap: 9px; margin: 0 0 14px;
}
.dot { width: 10px; height: 10px; border-radius: 50%; display: inline-block; border: 1px solid var(--line-strong); }
.dot-green { background: var(--green); }
.dot-gold { background: var(--gold); }

/* 文章结果卡：纸底 + 淡墨线 + 柔墨影 */
.a-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.a-card {
  display: flex; flex-direction: column; text-decoration: none;
  background: var(--paper); border: 1px solid var(--line);
  border-radius: var(--radius-md); box-shadow: var(--shadow-soft);
  transition: transform .18s var(--ease-out), box-shadow .18s var(--ease-out), border-color .18s;
}
.a-card:hover { transform: translateY(-3px); box-shadow: var(--shadow-hover); border-color: rgba(43, 41, 36, .3); }
.a-cover { position: relative; height: 130px; overflow: hidden; background: var(--paper-deep); border-bottom: 1px solid var(--line); }
.a-cover img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .18s var(--ease-out); }
.a-card:hover .a-cover img { transform: scale(1.05); }
.score-chip {
  position: absolute; right: 8px; top: 8px;
  background: var(--gold-soft); color: var(--gold-ink);
  border: 1px solid var(--gold-ink); border-radius: var(--radius-sm);
  font-family: var(--mono); font-size: 11px; font-weight: 600; letter-spacing: .06em;
  padding: 2px 9px;
}
.a-body { flex: 1; padding: 12px 16px 14px; display: flex; flex-direction: column; }
.a-body h3 { margin: 0 0 6px; font-size: 15.5px; color: var(--ink); line-height: 1.4; }
.a-body p {
  margin: 0; font-size: 12.5px; color: var(--muted); line-height: 1.7; flex: 1;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.a-meta { font-size: 11px; color: var(--gold-ink); margin-top: 8px; font-family: var(--mono); letter-spacing: .06em; }

/* 知识库资料卡：纸底 + 金墨标签，条目编号走 CSS 计数器等宽字 */
.k-list { display: grid; grid-template-columns: 1fr; gap: 12px; counter-reset: kcard; }
.k-card {
  position: relative;
  background: var(--paper); border: 1px solid var(--line);
  border-left: 4px solid var(--gold);
  border-radius: var(--radius-sm); padding: 14px 68px 14px 18px;
  box-shadow: var(--shadow-soft);
  counter-increment: kcard;
  transition: transform .2s var(--ease-out), border-color .2s, box-shadow .2s;
}
/* 相邻条目边条交替：赭金 / 黛青 */
.k-card:nth-child(2n) { border-left-color: var(--qing); }
.k-card::before {
  content: counter(kcard, decimal-leading-zero);
  position: absolute; right: 16px; top: 50%; transform: translateY(-50%);
  font-family: var(--mono); font-size: 24px; font-weight: 600;
  color: var(--ink-15); letter-spacing: .08em; line-height: 1;
  pointer-events: none;
}
.k-card:hover { transform: translateY(-2px); border-color: rgba(43, 41, 36, .3); box-shadow: var(--shadow-hover); }
.k-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.k-title { font-size: 15px; color: var(--ink); }
.k-score {
  flex: none; font-family: var(--mono); font-size: 11px; font-weight: 600; letter-spacing: .06em;
  color: var(--gold-ink); background: var(--gold-soft);
  border: 1.5px solid var(--gold-ink); border-radius: var(--radius-sm); padding: 2px 9px;
}
.k-snippet { margin: 7px 0 6px; font-size: 13px; color: var(--muted); line-height: 1.75; }
.k-src { font-size: 12px; color: var(--muted); }

@media (max-width: 768px) {
  .a-grid { grid-template-columns: 1fr; }
  .big-search { flex-wrap: wrap; }
}

/* ===== 重设计：检索全卷 · 索引卡/检字格 ===== */
.big-search{position:relative;border:1.5px solid var(--ink);border-radius:3px;background-color:#faf6ea;background-image:linear-gradient(rgba(52,71,79,.07) 1px,transparent 1px),linear-gradient(90deg,rgba(52,71,79,.07) 1px,transparent 1px);background-size:26px 26px;box-shadow:0 16px 30px -22px rgba(33,31,25,.55),inset 0 0 0 4px #faf6ea,inset 0 0 0 5px var(--line);padding:12px 12px 12px 16px}
.big-search:focus-within{box-shadow:0 16px 30px -22px rgba(33,31,25,.55),inset 0 0 0 4px #faf6ea,inset 0 0 0 5px var(--green-deep)}
.index-seal{flex:none;width:34px;height:34px;display:grid;place-items:center;background:var(--cinnabar);color:#faf6ea;font-family:var(--callig);font-size:19px;border-radius:3px;transform:rotate(-3deg);box-shadow:inset 0 0 0 1.5px #faf6ea,inset 0 0 0 3px var(--cinnabar)}
.big-search input{min-height:44px;font-family:var(--serif);font-size:16px}
.big-search input::placeholder{color:var(--muted)}
.search-btn{min-height:48px;border-radius:3px;background:var(--green-deep);letter-spacing:.34em;padding:0 30px}
.mode-line{display:flex;align-items:center;gap:10px;flex-wrap:wrap;padding:10px 14px;border:1px solid var(--line-strong);border-left:4px solid var(--gold);background:#faf6ea;color:var(--muted)}
.sh-label{border-top:3px double var(--ink);padding-top:14px;color:var(--ink)}
.sh-grid{counter-reset:idxcard}
.sh-item{position:relative;min-height:56px;border-radius:2px;background:#faf6ea;box-shadow:inset 0 0 0 4px #faf6ea,inset 0 0 0 5px var(--line-light);padding:14px 16px 14px 48px;counter-increment:idxcard;transition:transform .28s var(--ease-out),opacity .28s var(--ease-out)}
.sh-item::before{content:counter(idxcard,decimal-leading-zero);position:absolute;left:14px;top:50%;transform:translateY(-50%);font-family:var(--mono);font-size:11px;letter-spacing:.1em;color:var(--gold-ink);border:1px solid var(--line-strong);padding:3px 5px;background:var(--gold-soft)}
.sh-item::after{content:"";position:absolute;left:0;right:0;top:5px;height:1px;background-image:linear-gradient(90deg,var(--line-strong) 3px,transparent 3px);background-size:9px 1px;opacity:.55}
.sh-item:hover{transform:translateY(-3px)}
.sec-title{gap:12px}
.sec-title::after{content:"";flex:1;height:5px;border-top:2px solid var(--ink);border-bottom:1px solid var(--ink)}
.dot{border-radius:2px;transform:rotate(45deg)}
.a-grid{counter-reset:hitcard}
.a-card{position:relative;border-radius:3px;background:#faf6ea;box-shadow:0 14px 26px -20px rgba(33,31,25,.5),inset 0 0 0 4px #faf6ea,inset 0 0 0 5px var(--line-light);counter-increment:hitcard;transition:transform .3s var(--ease-out),opacity .3s var(--ease-out)}
.a-card::before{content:"No." counter(hitcard,decimal-leading-zero);position:absolute;left:10px;top:8px;z-index:2;font-family:var(--mono);font-size:10px;letter-spacing:.12em;color:#faf6ea;background:rgba(33,31,25,.78);padding:3px 7px;border-radius:2px}
.a-card:hover{transform:translateY(-4px)}
.a-cover{border-bottom:3px double var(--line-strong)}
.score-chip{background:var(--cinnabar);color:#faf6ea;border-color:var(--cinnabar-deep);border-radius:2px;transform:rotate(2deg)}
.a-body h3{font-family:var(--display);font-size:16.5px}
.k-card{border-radius:2px;background-color:#faf6ea;background-image:linear-gradient(rgba(52,71,79,.06) 1px,transparent 1px);background-size:100% 26px;border-left-width:5px}
.k-card::before{color:rgba(85,64,26,.5)}
.search-page :deep(.el-empty){border:1.5px dashed var(--line-strong);border-radius:3px;background-color:#faf6ea;background-image:radial-gradient(circle at 50% 42%,transparent 58px,rgba(61,81,56,.14) 59px,transparent 60px),radial-gradient(circle at 50% 42%,transparent 92px,rgba(143,106,44,.16) 93px,transparent 94px),radial-gradient(circle at 50% 42%,transparent 128px,rgba(52,71,79,.13) 129px,transparent 130px);padding:34px 16px}
.search-page :deep(.el-empty__description p){font-family:var(--serif);color:var(--muted);letter-spacing:.06em}
@media(max-width:640px){.big-search{padding:10px}.search-btn{flex:1}.sh-item{min-height:52px}}
@media(prefers-reduced-motion:reduce){.sh-item,.a-card,.a-cover img,.search-btn{transition:none}.sh-item:hover,.a-card:hover,.search-btn:hover{transform:none}.search-btn:active::after{animation:none}}


/* ===== 检索 3D：长卷索引——铜镜日光搜索台、档案签结果卡 ===== */
.big-search{transform-style:preserve-3d;
  box-shadow:0 26px 40px -26px rgba(33,31,25,.65),inset 0 0 0 4px #faf6ea,inset 0 0 0 5px var(--line)}
/* 聚焦：铜镜聚日，金色光圈一圈圈扩散 */
.big-search:focus-within{
  box-shadow:0 26px 40px -24px rgba(143,106,44,.7),
    0 0 0 2px rgba(208,165,95,.85),0 0 0 7px rgba(208,165,95,.28),0 0 34px rgba(208,165,95,.5),
    inset 0 0 0 4px #faf6ea,inset 0 0 0 5px var(--gold-ink);
  animation:mirror-sun 2.4s ease-in-out infinite}
@keyframes mirror-sun{
  0%,100%{box-shadow:0 26px 40px -24px rgba(143,106,44,.7),0 0 0 2px rgba(208,165,95,.85),0 0 0 7px rgba(208,165,95,.28),0 0 30px rgba(208,165,95,.42),inset 0 0 0 4px #faf6ea,inset 0 0 0 5px var(--gold-ink)}
  50%{box-shadow:0 26px 40px -24px rgba(143,106,44,.7),0 0 0 2px rgba(208,165,95,.95),0 0 0 11px rgba(208,165,95,.16),0 0 46px rgba(208,165,95,.62),inset 0 0 0 4px #faf6ea,inset 0 0 0 5px var(--gold-ink)}}
.index-seal{transition:transform .45s var(--ease-out),box-shadow .45s}
.big-search:hover .index-seal{transform:rotate(6deg) translateY(-3px) scale(1.06)}
.big-search:focus-within .index-seal{transform:rotate(0deg) translateY(-4px) scale(1.1);
  box-shadow:inset 0 0 0 1.5px #faf6ea,inset 0 0 0 3px var(--cinnabar),0 12px 20px -10px rgba(166,51,31,.75)}
.search-btn{box-shadow:0 10px 18px -10px rgba(38,56,42,.8),inset 0 1px 0 rgba(253,250,241,.35)}
/* 示例问句：索引签依次浮起 */
.sh-item{transform-style:preserve-3d}
.sh-grid .sh-item{animation:tag-in .55s var(--ease-out) both}
.sh-grid .sh-item:nth-child(2){animation-delay:.06s}.sh-grid .sh-item:nth-child(3){animation-delay:.12s}
.sh-grid .sh-item:nth-child(4){animation-delay:.18s}.sh-grid .sh-item:nth-child(5){animation-delay:.24s}
.sh-grid .sh-item:nth-child(6){animation-delay:.3s}
@keyframes tag-in{from{opacity:0;translate:0 16px}to{opacity:1;translate:0 0}}
.sh-item::before{box-shadow:0 5px 10px -6px rgba(143,106,44,.8)}
/* 文章结果：档案签——左侧装订孔、封面装裱、相关度朱砂签浮起 */
.a-card{transform-style:preserve-3d;overflow:visible}
.a-card .a-cover{border-radius:3px 3px 0 0}
.a-body{background-image:radial-gradient(circle at 9px 50%,rgba(143,106,44,.35) 2.4px,transparent 3px);background-size:18px 34px;background-repeat:repeat-y;background-position:left top}
.a-grid .a-card .a-cover,.a-grid .a-card .a-body{animation:tag-in .6s var(--ease-out) both}
.a-grid .a-card:nth-child(2) .a-cover,.a-grid .a-card:nth-child(2) .a-body{animation-delay:.07s}
.a-grid .a-card:nth-child(3) .a-cover,.a-grid .a-card:nth-child(3) .a-body{animation-delay:.14s}
.a-grid .a-card:nth-child(4) .a-cover,.a-grid .a-card:nth-child(4) .a-body{animation-delay:.21s}
.a-grid .a-card:nth-child(5) .a-cover,.a-grid .a-card:nth-child(5) .a-body{animation-delay:.28s}
.a-grid .a-card:nth-child(6) .a-cover,.a-grid .a-card:nth-child(6) .a-body{animation-delay:.35s}
.score-chip{box-shadow:0 10px 18px -8px rgba(166,51,31,.75),inset 0 0 0 1.5px rgba(250,246,234,.65)}
.a-card:hover .score-chip{transform:rotate(-2deg) scale(1.07)}
.score-chip{transition:transform .3s var(--ease-out)}
/* 知识库条目：长卷横格纸，编号水印、相关度金签浮起 */
.k-card{transform-style:preserve-3d}
.k-list .k-card{animation:tag-in .55s var(--ease-out) both}
.k-list .k-card:nth-child(2){animation-delay:.06s}.k-list .k-card:nth-child(3){animation-delay:.12s}
.k-list .k-card:nth-child(4){animation-delay:.18s}.k-list .k-card:nth-child(5){animation-delay:.24s}
.k-list .k-card:nth-child(6){animation-delay:.3s}
.k-score{box-shadow:0 8px 16px -8px rgba(143,106,44,.85)}
.sec-title .dot{box-shadow:0 4px 9px -4px rgba(33,31,25,.7)}
@media (prefers-reduced-motion:reduce){
  .big-search:focus-within{animation:none}
  .index-seal,.score-chip{transition:none}
  .big-search:hover .index-seal,.big-search:focus-within .index-seal{transform:rotate(-3deg)}
  .sh-grid .sh-item,.a-grid .a-card .a-cover,.a-grid .a-card .a-body,.k-list .k-card{animation:none}
  .a-card:hover .score-chip{transform:rotate(2deg)}
}

</style>
