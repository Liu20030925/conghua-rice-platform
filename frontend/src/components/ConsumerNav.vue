<template>
    <!-- 横披式导航：下滑收卷，上滑展卷 -->
    <header class="nav" :class="{ scrolled, hidden: navHidden || mobileOpen, 'is-collapsed': navCollapsed }">
      <span class="axis axis-left" aria-hidden="true"></span>
      <span class="axis axis-right" aria-hidden="true"></span>

      <div class="nav-inner">
        <router-link class="brand" to="/" aria-label="从化香米知识科普平台首页">
          <span class="brand-seal" aria-hidden="true">稻</span>
          <span class="brand-text">
            <span class="brand-name font-callig">从化香米</span>
            <span class="brand-sub">INK SCROLL · 稻田长卷</span>
          </span>
          <span class="brand-home-tag" aria-hidden="true">首页</span>
        </router-link>

        <nav class="menu" aria-label="主导航" @mouseleave="hoverOff = ''">
          <div v-for="(item, index) in menus" :key="item.path" class="menu-item"
            :class="{ 'preview-off': hoverOff === item.path || isActive(item.path) }">
            <router-link :to="item.path" class="menu-link" :class="{ active: isActive(item.path) }"
              @click="hoverOff = item.path">
              <svg class="menu-ico" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
                <path :d="item.icon" />
              </svg>
              <span class="menu-no">{{ String(index + 1).padStart(2, '0') }}</span>{{ item.label }}
            </router-link>
            <!-- 悬停预览：纯 CSS 展开，只动 opacity / transform -->
            <div class="hover-card" aria-hidden="true">
              <figure><img :src="item.image" :alt="item.label + '页面预览'" loading="lazy" draggable="false" decoding="async"></figure>
              <div class="hc-body">
                <span class="hc-en mono">{{ item.en }}</span>
                <p>{{ item.desc }}</p>
              </div>
            </div>
          </div>
        </nav>

        <div ref="searchWrap" class="search-wrap">
          <form class="nav-search" role="search" @submit.prevent="submitSearch">
            <label class="sr-only" for="desktop-search">全站搜索</label>
            <input id="desktop-search" :value="searchKw" type="search" placeholder="检索稻田…" maxlength="60"
              autocomplete="off" role="combobox" aria-expanded="panelOpen" aria-controls="search-panel"
              @input="onSearchInput" @focus="openPanel" @keydown="onSearchKey">
            <button type="submit" aria-label="提交搜索">⌕</button>
          </form>

          <!-- 搜索引擎式下拉：历史 / 热门推荐 / 猜你想搜；输入时变联想结果 -->
          <transition name="search-drop">
            <div v-if="panelOpen" id="search-panel" class="search-panel" role="listbox" aria-label="搜索推荐">
              <template v-if="!searchKw.trim()">
                <section v-if="history.length" class="sp-sec">
                  <header><span>历史搜索</span>
                    <button type="button" class="sp-clear" @click="clearHistory">清空</button>
                  </header>
                  <div class="sp-tags">
                    <button v-for="h in history" :key="h" type="button" class="sp-tag"
                      @click="pickKeyword(h)">{{ h }}</button>
                  </div>
                </section>
                <section class="sp-sec">
                  <header><span>热门推荐</span><i class="sp-hot-seal" aria-hidden="true">热</i></header>
                  <ol class="sp-list">
                    <li v-for="(a, i) in hotArticles" :key="a.id">
                      <button type="button" class="sp-row" :class="{ active: activeIdx === i }"
                        @mouseenter="activeIdx = i" @click="pickArticle(a)">
                        <b class="sp-rank" :class="{ top: i < 3 }">{{ i + 1 }}</b>
                        <span class="sp-title">{{ a.title }}</span>
                        <span v-if="a.viewCount" class="sp-views mono">{{ a.viewCount }} 阅</span>
                      </button>
                    </li>
                    <li v-if="!hotArticles.length" class="sp-empty">热门文章加载中…</li>
                  </ol>
                </section>
                <section class="sp-sec">
                  <header><span>猜你想搜</span></header>
                  <div class="sp-tags">
                    <button v-for="q in guesses" :key="q" type="button" class="sp-tag guess"
                      @click="pickKeyword(q)">{{ q }}</button>
                  </div>
                </section>
              </template>
              <template v-else>
                <section class="sp-sec">
                  <header><span>{{ suggesting ? '联想中…' : '联想结果' }}</span></header>
                  <ol class="sp-list">
                    <li>
                      <button type="button" class="sp-row" :class="{ active: activeIdx === -1 }"
                        @mouseenter="activeIdx = -1" @click="pickKeyword(searchKw.trim())">
                        <b class="sp-rank search-ico">⌕</b>
                        <span class="sp-title">搜索「{{ searchKw.trim() }}」</span>
                      </button>
                    </li>
                    <li v-for="(a, i) in suggestions" :key="a.id">
                      <button type="button" class="sp-row" :class="{ active: activeIdx === i }"
                        @mouseenter="activeIdx = i" @click="pickArticle(a)">
                        <b class="sp-rank">文</b>
                        <span class="sp-title">{{ a.title }}</span>
                        <span v-if="a.categoryName" class="sp-views">{{ a.categoryName }}</span>
                      </button>
                    </li>
                    <li v-if="!suggesting && !suggestions.length" class="sp-empty">
                      没有联想到的文章，回车全卷检索
                    </li>
                  </ol>
                </section>
              </template>
            </div>
          </transition>
        </div>

        <div class="right">
          <template v-if="isLogin">
            <router-link to="/personal" class="user-chip" title="进入个人中心">
              <img v-if="avatar" :src="avatar" alt="" class="user-avatar" decoding="async">
              <span v-else class="user-avatar user-initial">{{ avatarInitial }}</span>
              <span class="nick">{{ displayName }}</span>
              <i class="status-dot" aria-hidden="true"></i>
            </router-link>
            <button v-if="isAdmin" class="admin-link" type="button" @click="emit('admin')">控制台</button>
            <button class="logout-link" type="button" @click="emit('logout')">退出</button>
          </template>
          <template v-else>
            <router-link class="login-link" to="/login">登录</router-link>
            <router-link class="register-link" to="/register">加入稻田 <span aria-hidden="true">→</span></router-link>
          </template>
        </div>


        <button class="menu-toggle" type="button" :aria-expanded="mobileOpen" aria-controls="mobile-navigation"
          :aria-label="mobileOpen ? '关闭导航' : '打开导航'" @click="emit('toggle-mobile')">
          <span></span><span></span>
        </button>
      </div>
      <span ref="progressEl" class="scroll-progress" aria-hidden="true"></span>
    </header>

    <!-- 卷轴系带：钉在视口顶端正中，收起/展开都不挪半个像素 -->
    <button class="nav-toggle" type="button"
      :class="{ away: (navHidden && !navCollapsed) || mobileOpen, on: navCollapsed }"
      :aria-label="navCollapsed ? '展开导航' : '收起导航'"
      :title="navCollapsed ? '展开导航' : '收起导航'"
      @click="emit('toggle-collapsed')">
      <!-- 两副面孔叠着交叉淡出：切换时没有任何一个字会"跳" -->
      <span class="nt-face" :class="{ show: !navCollapsed }" aria-hidden="true">
        <i class="nt-arrow">▴</i><em>收起</em>
      </span>
      <span class="nt-face" :class="{ show: navCollapsed }" aria-hidden="true">
        <i class="nt-arrow">▾</i><em>展开</em>
      </span>
    </button>
</template>

<script setup>
import { onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { articlePage, semanticSearch } from '../api'

const props = defineProps({
  menus: { type: Array, default: () => [] },
  currentPath: { type: String, default: '' },
  scrolled: { type: Boolean, default: false },
  navHidden: { type: Boolean, default: false },
  navCollapsed: { type: Boolean, default: false },
  mobileOpen: { type: Boolean, default: false },
  searchKw: { type: String, default: '' },
  isLogin: { type: Boolean, default: false },
  isAdmin: { type: Boolean, default: false },
  avatar: { type: String, default: '' },
  displayName: { type: String, default: '' },
  avatarInitial: { type: String, default: '' }
})
const emit = defineEmits(['update:searchKw', 'search', 'logout', 'admin', 'toggle-mobile', 'toggle-collapsed'])

/* 点击进入某项后，本项的悬停预览卡先收起；鼠标离开导航即恢复 */
const hoverOff = ref('')
const progressEl = ref(null)
defineExpose({ progressEl })

const isActive = (path) => props.currentPath.startsWith(path)

/* ---------- 搜索下拉推荐（搜索引擎式） ---------- */
const router = useRouter()
const searchWrap = ref(null)
const panelOpen = ref(false)
const activeIdx = ref(-2)
const hotArticles = ref([])
const suggestions = ref([])
const suggesting = ref(false)
const guesses = [
  '香米怎么煮更好吃', '丝苗米为什么叫丝苗', '新米怎么存放',
  '垩白是什么', '晚造稻和早造稻', '稻田靠什么水灌溉'
]
const HISTORY_KEY = 'rice-search-history'
const history = ref([])
try { history.value = JSON.parse(localStorage.getItem(HISTORY_KEY) || '[]') } catch { history.value = [] }

let hotLoaded = false
let suggestTimer = null
let suggestSeq = 0

const loadHot = async () => {
  if (hotLoaded) return
  hotLoaded = true
  try {
    const res = await articlePage({ pageNum: 1, pageSize: 30 })
    const records = res?.records || res?.list || []
    hotArticles.value = [...records]
      .sort((a, b) => (b.viewCount || 0) - (a.viewCount || 0))
      .slice(0, 6)
  } catch { hotArticles.value = [] }
}

const pushHistory = (kw) => {
  history.value = [kw, ...history.value.filter(h => h !== kw)].slice(0, 8)
  try { localStorage.setItem(HISTORY_KEY, JSON.stringify(history.value)) } catch { /* 忽略 */ }
}
const clearHistory = () => {
  history.value = []
  try { localStorage.removeItem(HISTORY_KEY) } catch { /* 忽略 */ }
}

const openPanel = () => {
  panelOpen.value = true
  activeIdx.value = -2
  loadHot()
}
const closePanel = () => { panelOpen.value = false }

const onSearchInput = (e) => {
  const value = e.target.value
  emit('update:searchKw', value)
  panelOpen.value = true
  activeIdx.value = -2
  clearTimeout(suggestTimer)
  const kw = value.trim()
  if (!kw) { suggestions.value = []; suggesting.value = false; return }
  suggesting.value = true
  const seq = ++suggestSeq
  suggestTimer = setTimeout(async () => {
    try {
      const res = await semanticSearch(kw)
      if (seq !== suggestSeq) return
      suggestions.value = (res?.articles || []).map(h => h.article || h).slice(0, 6)
    } catch {
      if (seq === suggestSeq) suggestions.value = []
    } finally {
      if (seq === suggestSeq) suggesting.value = false
    }
  }, 280)
}

const pickKeyword = (kw) => {
  if (!kw) return
  emit('update:searchKw', kw)
  pushHistory(kw)
  closePanel()
  router.push({ path: '/search', query: { q: kw } })
}
const pickArticle = (a) => {
  if (props.searchKw.trim()) pushHistory(props.searchKw.trim())
  closePanel()
  router.push(`/article/${a.id}`)
}
const submitSearch = () => {
  const kw = props.searchKw.trim()
  if (kw) pushHistory(kw)
  closePanel()
  emit('search')
}

/* 键盘上下选择、回车确认、Esc 关闭 */
const flatCount = () => (props.searchKw.trim() ? suggestions.value.length : hotArticles.value.length)
const onSearchKey = (e) => {
  if (e.key === 'Escape') { closePanel(); e.target.blur(); return }
  if (!panelOpen.value) return
  const count = flatCount()
  if (e.key === 'ArrowDown') {
    e.preventDefault()
    activeIdx.value = Math.min(activeIdx.value + 1, count - 1)
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    activeIdx.value = Math.max(activeIdx.value - 1, props.searchKw.trim() ? -1 : 0)
  } else if (e.key === 'Enter' && activeIdx.value >= 0) {
    e.preventDefault()
    const list = props.searchKw.trim() ? suggestions.value : hotArticles.value
    const hit = list[activeIdx.value]
    if (hit) pickArticle(hit)
  }
}

/* 点面板外关闭 */
const onDocPointer = (e) => {
  if (panelOpen.value && searchWrap.value && !searchWrap.value.contains(e.target)) closePanel()
}
document.addEventListener('pointerdown', onDocPointer)
onBeforeUnmount(() => {
  document.removeEventListener('pointerdown', onDocPointer)
  clearTimeout(suggestTimer)
})
</script>

<style scoped>
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0, 0, 0, 0); white-space: nowrap; border: 0; }

/* ============ 横披导航：贴视口顶边，不留空；fixed 覆盖在正文之上 ============ */
.nav {
  position: fixed;
  top: 0; left: 0; right: 0;
  z-index: 100;
  height: var(--nav-h);
  margin: 0 auto;
  width: min(1520px, calc(100% - 28px));
  background:
    linear-gradient(180deg, rgba(253, 250, 241, .97), rgba(248, 243, 232, .95));
  border: 1px solid var(--line);
  border-radius: 0 0 2px 2px;
  border-top: 0;
  box-shadow: 0 1px 0 rgba(255, 253, 246, .6) inset, 0 10px 24px -20px rgba(33, 31, 25, .5);
  transition:
    transform 240ms var(--ease-out),
    opacity 180ms var(--ease-out);
}
/* 两侧轴头：卷轴的木轴 */
.axis {
  position: absolute;
  top: -1px; bottom: -1px;
  width: 9px;
  background: linear-gradient(180deg, var(--ink-2), var(--ink) 46%, var(--ink-2));
  border-radius: 2px;
  opacity: .88;
  z-index: 2;
}
.axis-left { left: -5px; }
.axis-right { right: -5px; }
.nav.scrolled { box-shadow: 0 10px 30px -18px rgba(33, 31, 25, .55); }
/* 下滑收卷：整体上移出视口 */
.nav.hidden {
  transform: translateY(calc(-100% - 22px));
  opacity: 0;
  pointer-events: none;
}

.nav-inner {
  position: relative;
  z-index: 3;
  height: 100%;
  display: flex;
  align-items: center;
  gap: clamp(12px, 1.6vw, 26px);
  padding-inline: clamp(16px, 2.4vw, 34px);
}

/* 品牌：朱砂方印 + 书法名 */
.brand { display: flex; align-items: center; gap: 12px; min-height: 44px; flex: none; }
.brand-seal {
  width: 32px; height: 32px;
  display: grid; place-items: center;
  border: 1.5px solid var(--cinnabar);
  border-radius: 2px;
  background:
    linear-gradient(180deg, rgba(166, 51, 31, .1), rgba(166, 51, 31, .03));
  color: var(--cinnabar-deep);
  font-family: var(--serif);
  font-weight: 900;
  font-size: 17px;
  line-height: 1;
  transform: rotate(-3deg);
  box-shadow: inset 0 0 0 1px var(--paper);
  transition: transform .4s var(--ease-brush), background .3s;
}
.brand:hover .brand-seal { transform: rotate(0deg) scale(1.04); }
.brand-text { display: flex; flex-direction: column; line-height: 1.15; }
.brand-name { font-size: 20px; color: var(--ink); letter-spacing: .12em; }
.brand-sub { margin-top: 3px; color: var(--paper-muted); font-family: var(--mono); font-size: 8px; letter-spacing: .18em; }

.menu { display: flex; align-items: center; align-self: center; gap: clamp(2px, .4vw, 6px); margin-left: auto; }
.menu-item { position: relative; display: flex; align-items: center; }
/* 悬停预览卡：小纸片，左侧缩略图 + 两行说明，只做合成层动画 */
.hover-card {
  position: absolute;
  top: calc(100% + 6px);
  left: 50%;
  width: 236px;
  z-index: 6;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px;
  background: var(--paper-warm);
  border: 1px solid var(--line);
  box-shadow: 0 1px 0 rgba(33, 31, 25, .04), 0 10px 20px -18px rgba(33, 31, 25, .8);
  opacity: 0;
  visibility: hidden;
  pointer-events: none;
  transform: translate3d(-50%, -4px, 0);
  transition: opacity .16s ease, transform .26s var(--ease-out), visibility .16s linear;
}
.hover-card figure {
  flex: none; width: 54px; height: 54px;
  margin: 0; overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 1px;
}
.hover-card img { width: 100%; height: 100%; object-fit: cover; display: block; -webkit-user-drag: none; }
.hc-body { display: flex; flex-direction: column; gap: 3px; min-width: 0; }
.hc-en { color: var(--gold-ink); font-size: 8px; letter-spacing: .18em; }
.hc-body p {
  margin: 0; color: var(--ink-3);
  font-family: var(--serif); font-size: 11.5px; line-height: 1.65;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
/* 首项靠左、末两项靠右，避免贴出视口 */
.menu-item:first-child .hover-card { left: 0; transform: translate3d(0, -4px, 0); }
.menu-item:nth-last-child(-n + 2) .hover-card { left: auto; right: 0; transform: translate3d(0, -4px, 0); }
@media (hover: hover) {
  .menu-item:hover .hover-card {
    opacity: 1; visibility: visible;
    transform: translate3d(-50%, 0, 0);
    transition-delay: .1s, .1s, 0s;
  }
  .menu-item:first-child:hover .hover-card,
  .menu-item:nth-last-child(-n + 2):hover .hover-card { transform: translate3d(0, 0, 0); }
}
.menu-item:focus-within .hover-card { opacity: 1; visibility: visible; transform: translate3d(-50%, 0, 0); }
.menu-item:first-child:focus-within .hover-card,
.menu-item:nth-last-child(-n + 2):focus-within .hover-card { transform: translate3d(0, 0, 0); }
/* 点击进入该项后，预览卡直接收起，直到鼠标离开导航再恢复 */
.menu-item.preview-off .hover-card { display: none; }
/* 菜单项：笔锋下划线 + 激活朱砂小印 */
.menu-link {
  position: relative;
  display: inline-flex; align-items: center; gap: 6px;
  padding: 7px 10px;
  border: 1px solid transparent;
  border-radius: 2px;
  color: var(--ink-2);
  font-size: 12.5px;
  white-space: nowrap;
  transition: color var(--dur-fast), background var(--dur-fast);
}
/* 功能小图标：细线、墨色，hover/active 时点亮 */
.menu-ico {
  flex: none; width: 13px; height: 13px;
  fill: none; stroke: currentColor; stroke-width: 1.7;
  stroke-linecap: round; stroke-linejoin: round;
  opacity: .55;
  transition: opacity var(--dur-fast);
}
.menu-no { color: var(--paper-muted); font-family: var(--mono); font-size: 9px; transform: translateY(-4px); transition: color var(--dur-fast); }
.menu-link::after {
  content: "";
  position: absolute;
  left: 12px; right: 12px; bottom: 6px;
  height: 2px;
  background: linear-gradient(90deg, var(--ink) 0%, var(--ink) 55%, transparent 96%);
  transform: scaleX(0);
  transform-origin: left;
  transition: transform .38s var(--ease-brush);
}
.menu-link:hover { color: var(--ink); }
.menu-link:hover .menu-no { color: var(--green); }
.menu-link:hover .menu-ico { opacity: .9; }
.menu-link:hover::after { transform: scaleX(.72); }
.menu-link.active { color: var(--ink); }
.menu-link.active .menu-no { color: var(--cinnabar); }
.menu-link.active .menu-ico { opacity: 1; }
.menu-link.active::after { transform: scaleX(1); }

/* 搜索：细墨线，聚焦墨迹加深 */
.nav-search {
  display: flex; align-items: center;
  width: 166px;
  border: 0;
  border-bottom: 1px solid var(--line-strong);
  background: transparent;
  transition: border-color var(--dur-fast), box-shadow var(--dur-fast);
}
.nav-search input {
  min-width: 0; width: 100%; height: 38px; padding: 0 10px 0 2px;
  border: 0; outline: 0; background: transparent;
  color: var(--ink); font-family: var(--sans); font-size: 12px;
}
.nav-search input::placeholder { color: var(--paper-muted); }
.nav-search:focus-within { border-color: var(--ink); box-shadow: 0 3px 10px -8px var(--ink); }
.nav-search button { width: 34px; height: 38px; flex: none; border: 0; background: transparent; color: var(--green-deep); cursor: pointer; font-size: 16px; }

.right { display: flex; align-items: center; gap: 14px; }
.login-link, .logout-link, .admin-link {
  display: inline-flex; align-items: center;
  min-height: 44px;
  border: 0; background: transparent;
  color: var(--ink-2); font-family: var(--sans); font-size: 12.5px; letter-spacing: .06em;
  cursor: pointer; white-space: nowrap;
  transition: color var(--dur-fast);
}
.login-link:hover, .logout-link:hover { color: var(--ink); }
.admin-link { color: var(--gold-ink); }
.register-link {
  display: inline-flex; align-items: center; justify-content: center; gap: 12px;
  min-height: 34px; padding: 0 15px;
  border: 1px solid var(--ink);
  border-radius: 2px;
  background: var(--ink);
  color: var(--paper-warm);
  font-family: var(--sans); font-size: 12.5px;
  white-space: nowrap;
  box-shadow: 0 1px 0 rgba(33, 31, 25, .2);
  transition: background var(--dur-fast), transform var(--dur-fast), box-shadow var(--dur-fast);
}
.register-link:hover { background: var(--green-deep); border-color: var(--green-ink); transform: translateY(-1px); box-shadow: var(--shadow-hover); }
.user-chip { display: flex; align-items: center; gap: 8px; min-height: 44px; }
.user-avatar { width: 28px; height: 28px; border-radius: 2px; object-fit: cover; border: 1px solid var(--line); }
.user-initial { display: grid; place-items: center; background: var(--green-deep); color: var(--paper-warm); font-size: 12px; }
.nick { max-width: 80px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 12px; color: var(--ink); }
.status-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--green); }

/* 收起导航：卷进顶端，高度归零。正文让出的高度不变，所以正文不会跟着上下跳 */
.nav.is-collapsed,
.nav.is-collapsed.hidden {
  height: 0;
  border-width: 0;
  opacity: 0;
  overflow: hidden;
  transform: none;
  pointer-events: none;
}

/* 卷轴系带：钉在视口顶端正中、导航正下方。导航卷走后顺着同一条竖轴滑到顶端；水平位置不变 */
.nav-toggle {
  position: fixed;
  left: 50%;
  top: 0;
  --ty: var(--nav-h);
  z-index: 130;
  width: 94px; height: 22px;
  display: flex; align-items: center; justify-content: center;
  padding: 0 0 1px;
  border: 1px solid rgba(96, 26, 14, .9);
  border-top: 0;
  border-radius: 0 0 4px 4px;
  background: linear-gradient(180deg, #c04a2d 0%, #9d3520 55%, #7f2917 100%);
  color: #fdf1e0;
  cursor: pointer;
  box-shadow:
    0 8px 18px -10px rgba(120, 34, 18, .8),
    inset 0 1px 0 rgba(255, 228, 200, .3);
  /* 单独提一层合成层：正文重排时别影响它的亚像素定位 */
  transform: translateX(-50%) translateY(var(--ty)) translateZ(0);
  backface-visibility: hidden;
  transition:
    transform .34s var(--ease-out),
    opacity .2s ease,
    background .18s ease,
    box-shadow var(--dur-fast);
}
.nav-toggle.away { opacity: 0; pointer-events: none; }
/* 导航卷走后，系带顺着同一条竖轴滑到页面顶端 */
:global(.consumer:has(.nav.is-collapsed)) .nav-toggle { --ty: 12px; }
/* 两枚扣眼 */
.nav-toggle::before,
.nav-toggle::after {
  content: "";
  position: absolute;
  top: 6px;
  width: 3px; height: 3px;
  border-radius: 50%;
  background: rgba(255, 228, 200, .6);
  box-shadow: 0 0 0 1px rgba(80, 22, 10, .45);
}
.nav-toggle::before { left: 9px; }
.nav-toggle::after { right: 9px; }
/* 两副面孔叠着交叉淡出：切换时没有任何一个字会"跳" */
.nav-toggle .nt-face {
  position: absolute;
  inset: 0;
  display: flex; align-items: center; justify-content: center; gap: 5px;
  opacity: 0;
  transition: opacity .16s ease;
}
.nav-toggle .nt-face.show { opacity: 1; }
.nav-toggle .nt-arrow {
  width: 9px; display: inline-grid; place-items: center;
  font-size: 8px; line-height: 1; font-style: normal;
}
.nav-toggle em {
  font-style: normal;
  font-family: var(--serif); font-size: 9px; letter-spacing: .16em; text-indent: .16em;
  line-height: 1;
  white-space: nowrap;
  text-shadow: 0 1px 0 rgba(80, 22, 10, .45);
}
.nav-toggle:hover {
  color: #fffaf1;
  background: linear-gradient(180deg, #d1573a 0%, #ab3d25 55%, #8a2f1b 100%);
  box-shadow:
    0 12px 22px -10px rgba(150, 44, 22, .9),
    inset 0 1px 0 rgba(255, 240, 220, .45);
}
.menu-toggle {
  display: none; position: relative; z-index: 1;
  width: 46px; height: 46px; margin-left: auto;
  border: 1px solid var(--line-strong); border-radius: 2px;
  background: var(--paper-warm); cursor: pointer;
}
.menu-toggle span { position: absolute; left: 12px; width: 20px; height: 1.5px; background: var(--ink); transition: transform var(--dur-base), top var(--dur-base); }
.menu-toggle span:first-child { top: 18px; }
.menu-toggle span:last-child { top: 26px; }
.menu-toggle[aria-expanded="true"] span:first-child { top: 22px; transform: rotate(45deg); }
.menu-toggle[aria-expanded="true"] span:last-child { top: 22px; transform: rotate(-45deg); }

.scroll-progress {
  position: absolute; bottom: 0; left: 0;
  width: 100%;
  height: 2px;
  background: linear-gradient(90deg, var(--ink), var(--green) 52%, var(--cinnabar));
  transform: scaleX(0);
  transform-origin: 0 50%;
  will-change: transform;
  pointer-events: none; z-index: 4;
}

@media (max-width: 1280px) {
  .nav-search { display: none; }
}
@media (max-width: 1100px) {
  .menu, .right { display: none; }
  .menu-toggle { display: block; }
}
@media (max-width: 560px) {
  .nav { width: calc(100% - 16px); }
  .nav-toggle { width: 86px; height: 21px; }
  .nav-inner { padding-inline: 14px; }
  .brand-seal { width: 30px; height: 30px; font-size: 14px; }
  .brand-name { font-size: 16px; }
  .brand-sub { display: none; }
}

/* v8 导航：当前卷印章点 + 金线生长 + hover 抬字 */
.menu-link { position: relative; min-height: 44px; }
.menu-link::before {
  content: ""; position: absolute; left: 50%; bottom: 3px;
  width: 5px; height: 5px; border-radius: 1px;
  background: var(--cinnabar); opacity: 0;
  transform: translateX(-50%) rotate(45deg) scale(.4);
  transition: opacity .3s var(--ease-page), transform .3s var(--ease-page);
}
.menu-link.active::before { opacity: 1; transform: translateX(-50%) rotate(45deg) scale(1); }
.menu-link .menu-no { transition: color .3s ease, transform .3s var(--ease-page); display: inline-block; }
.menu-link:hover .menu-no { transform: translateY(-2px); color: var(--cinnabar); }
.brand-seal { transition: transform .45s var(--ease-page); }
.brand:hover .brand-seal { transform: rotate(-6deg) scale(1.06); }
.register-link, .login-link, .admin-link, .logout-link { min-height: 44px; display: inline-flex; align-items: center; }
@media (prefers-reduced-motion: reduce) {
  .menu-link::before, .menu-link .menu-no, .brand-seal { transition: none; }
  .brand:hover .brand-seal, .menu-link:hover .menu-no { transform: none; }
}

/* ---------- 搜索下拉推荐面板 ---------- */
.search-wrap { position: relative; }
.search-panel {
  position: absolute;
  top: calc(100% + 14px);
  right: -70px;
  width: 380px;
  max-width: calc(100vw - 40px);
  max-height: min(560px, calc(100vh - 120px));
  overflow-y: auto;
  padding: 14px 14px 10px;
  background:
    radial-gradient(ellipse 120% 60% at 50% -10%, rgba(208, 165, 95, .14), transparent 60%),
    linear-gradient(180deg, #fdfaf1, #f7f1e2);
  border: 1px solid var(--line-strong);
  border-radius: 4px;
  box-shadow:
    0 34px 54px -28px rgba(58, 42, 14, .5),
    0 12px 22px -14px rgba(58, 42, 14, .35),
    inset 0 1px 0 rgba(255, 253, 246, .9);
  z-index: 120;
  transform-origin: 70% 0;
}
.search-drop-enter-active { transition: opacity .22s ease, transform .3s var(--ease-out); }
.search-drop-leave-active { transition: opacity .16s ease, transform .2s ease; }
.search-drop-enter-from, .search-drop-leave-to {
  opacity: 0; transform: perspective(900px) rotateX(-7deg) translateY(-8px);
}
.sp-sec { padding: 4px 2px 10px; }
.sp-sec + .sp-sec { border-top: 1px dashed var(--line); padding-top: 12px; }
.sp-sec header {
  display: flex; align-items: center; gap: 8px;
  margin-bottom: 9px;
  color: var(--gold-ink);
  font-family: var(--mono); font-size: 10px; letter-spacing: .22em;
}
.sp-hot-seal {
  display: grid; place-items: center;
  width: 16px; height: 16px;
  border: 1px solid var(--cinnabar); border-radius: 2px;
  color: var(--cinnabar); font-style: normal;
  font-family: var(--serif); font-size: 10px; font-weight: 900;
  transform: rotate(-4deg);
}
.sp-clear {
  margin-left: auto; border: 0; background: transparent; cursor: pointer;
  color: var(--paper-muted); font-family: var(--sans); font-size: 11px; letter-spacing: 0;
  min-height: 28px; padding: 0 4px;
}
.sp-clear:hover { color: var(--cinnabar); }
.sp-tags { display: flex; flex-wrap: wrap; gap: 7px; }
.sp-tag {
  min-height: 34px; padding: 0 12px;
  border: 1px solid var(--line-strong); border-radius: 999px;
  background: rgba(255, 253, 246, .75); cursor: pointer;
  color: var(--ink-2); font-family: var(--sans); font-size: 12px;
  transition: transform .2s var(--ease-out), border-color .2s, color .2s, box-shadow .2s;
}
.sp-tag:hover {
  transform: translateY(-2px);
  border-color: var(--gold-ink); color: var(--ink);
  box-shadow: 0 8px 14px -10px rgba(140, 100, 30, .55);
}
.sp-tag.guess { border-style: dashed; }
.sp-list { margin: 0; padding: 0; list-style: none; }
.sp-row {
  display: flex; align-items: center; gap: 11px;
  width: 100%; min-height: 42px; padding: 6px 8px;
  border: 0; border-radius: 3px; background: transparent; cursor: pointer;
  text-align: left; font-family: var(--sans);
  transition: background .16s ease, transform .2s var(--ease-out);
}
.sp-row:hover, .sp-row.active {
  background: linear-gradient(90deg, rgba(208, 165, 95, .18), rgba(208, 165, 95, .04));
  transform: translateX(3px);
}
.sp-rank {
  flex: none; width: 20px; height: 20px;
  display: grid; place-items: center;
  border-radius: 2px;
  background: rgba(43, 41, 36, .08);
  color: var(--ink-3);
  font-family: var(--mono); font-size: 11px; font-weight: 700;
}
.sp-rank.top { background: var(--cinnabar); color: #fdf1e0; }
.sp-rank.search-ico { background: var(--green-deep); color: var(--paper-warm); font-size: 13px; }
.sp-title {
  flex: 1; min-width: 0;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
  color: var(--ink); font-size: 13px;
}
.sp-views { flex: none; color: var(--paper-muted); font-size: 10.5px; }
.sp-empty { padding: 8px; color: var(--paper-muted); font-size: 12px; }
@media (prefers-reduced-motion: reduce) {
  .search-drop-enter-active, .search-drop-leave-active,
  .sp-tag, .sp-row { transition: none; }
  .sp-tag:hover, .sp-row:hover, .sp-row.active { transform: none; }
}

/* ---------- 导航点击感加强：像按钮，不像纯文字 ---------- */
.menu-link {
  cursor: pointer;
  border-radius: 3px;
  padding: 9px 12px;
}
.menu-link:hover {
  background: linear-gradient(180deg, rgba(208, 165, 95, .22), rgba(208, 165, 95, .1));
  box-shadow: inset 0 0 0 1px rgba(168, 120, 31, .35), 0 6px 14px -10px rgba(140, 100, 30, .6);
  transform: translateY(-1px);
}
.menu-link:active { transform: translateY(0) scale(.97); }
.menu-link.active {
  background: linear-gradient(180deg, rgba(166, 51, 31, .12), rgba(208, 165, 95, .16));
  box-shadow: inset 0 0 0 1px rgba(166, 51, 31, .4);
  font-weight: 700;
}
.menu-link:focus-visible {
  outline: 2px solid var(--cinnabar);
  outline-offset: 2px;
}
.brand { cursor: pointer; border-radius: 3px; }
.brand:focus-visible { outline: 2px solid var(--cinnabar); outline-offset: 3px; }
@media (prefers-reduced-motion: reduce) {
  .menu-link:hover, .menu-link:active { transform: none; }
}


/* ---------- 品牌首页按钮明显化 ---------- */
.brand {
  padding: 7px 14px 7px 10px;
  border: 1.5px solid rgba(120, 92, 40, .55);
  border-radius: 999px;
  background: linear-gradient(180deg, #fffdf6, #f3ead3);
  box-shadow:
    0 3px 0 rgba(120, 92, 40, .38),
    0 12px 18px -12px rgba(88, 64, 20, .55),
    inset 0 1px 0 #fff;
  transition: transform .22s var(--ease-out), box-shadow .22s, border-color .22s, background .22s;
}
.brand:hover {
  transform: translateY(-2px);
  border-color: var(--gold-ink);
  background: linear-gradient(180deg, #fffef9, #f8efce);
  box-shadow:
    0 6px 0 rgba(120, 92, 40, .42),
    0 18px 24px -14px rgba(88, 64, 20, .6),
    inset 0 1px 0 #fff;
}
.brand:active { transform: translateY(1px); box-shadow: 0 1px 0 rgba(120, 92, 40, .4); }
.brand-seal {
  background: var(--cinnabar);
  color: #fdf1e0;
  border-color: var(--cinnabar-deep, #8c2b18);
  box-shadow: 0 4px 10px -4px rgba(166, 51, 31, .65);
}
.brand-home-tag {
  flex: none;
  padding: 3px 9px;
  border-radius: 999px;
  background: linear-gradient(180deg, #3d5a3a, #2c4529);
  color: #f7efda;
  font-family: var(--sans);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: .18em;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, .25);
}
.brand:focus-visible { outline: 3px solid var(--cinnabar); outline-offset: 3px; }
@media (max-width: 760px) {
  .brand { padding: 6px 11px 6px 8px; }
  .brand-home-tag { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .brand { transition: none; }
  .brand:hover, .brand:active { transform: none; }
}
</style>
