<template>
  <div class="consumer">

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
              <figure><img :src="item.image" :alt="item.label + '页面预览'" loading="lazy" draggable="false"></figure>
              <div class="hc-body">
                <span class="hc-en mono">{{ item.en }}</span>
                <p>{{ item.desc }}</p>
              </div>
            </div>
          </div>
        </nav>

        <form class="nav-search" role="search" @submit.prevent="goSearch">
          <label class="sr-only" for="desktop-search">全站搜索</label>
          <input id="desktop-search" v-model="searchKw" type="search" placeholder="检索稻田…" maxlength="60">
          <button type="submit" aria-label="提交搜索">⌕</button>
        </form>

        <div class="right">
          <template v-if="store.isLogin">
            <router-link to="/personal" class="user-chip" title="进入个人中心">
              <img v-if="store.user?.avatar" :src="store.user.avatar" alt="" class="user-avatar">
              <span v-else class="user-avatar user-initial">{{ avatarInitial }}</span>
              <span class="nick">{{ displayName }}</span>
              <i class="status-dot" aria-hidden="true"></i>
            </router-link>
            <button v-if="store.isAdmin" class="admin-link" type="button" @click="router.push('/admin')">控制台</button>
            <button class="logout-link" type="button" @click="onLogout">退出</button>
          </template>
          <template v-else>
            <router-link class="login-link" to="/login">登录</router-link>
            <router-link class="register-link" to="/register">加入稻田 <span aria-hidden="true">→</span></router-link>
          </template>
        </div>


        <button class="menu-toggle" type="button" :aria-expanded="mobileOpen" aria-controls="mobile-navigation"
          :aria-label="mobileOpen ? '关闭导航' : '打开导航'" @click="mobileOpen = !mobileOpen">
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
      @click="navCollapsed = !navCollapsed">
      <!-- 两副面孔叠着交叉淡出：切换时没有任何一个字会"跳" -->
      <span class="nt-face" :class="{ show: !navCollapsed }" aria-hidden="true">
        <i class="nt-arrow">▴</i><em>收起</em>
      </span>
      <span class="nt-face" :class="{ show: navCollapsed }" aria-hidden="true">
        <i class="nt-arrow">▾</i><em>展开</em>
      </span>
    </button>

    <transition name="mobile-menu">
      <div v-if="mobileOpen" id="mobile-navigation" class="mobile-panel">
        <span class="mobile-seal font-callig" aria-hidden="true">米</span>
        <form class="mobile-search" role="search" @submit.prevent="goSearch">
          <label class="sr-only" for="mobile-search">全站搜索</label>
          <input id="mobile-search" v-model="searchKw" type="search" placeholder="检索稻田…" maxlength="60">
          <button type="submit" aria-label="提交搜索">⌕</button>
        </form>
        <nav aria-label="移动端主导航">
          <router-link v-for="(item, index) in menus" :key="item.path" :to="item.path"
            :class="{ active: isActive(item.path) }">
            <svg class="menu-ico" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
              <path :d="item.icon" />
            </svg>
            <span>{{ String(index + 1).padStart(2, '0') }}</span>{{ item.label }}<b aria-hidden="true">→</b>
          </router-link>
        </nav>
        <div class="mobile-account">
          <template v-if="store.isLogin">
            <router-link to="/personal">{{ displayName }}的观测档案</router-link>
            <router-link v-if="store.isAdmin" to="/admin">控制台</router-link>
            <button type="button" @click="onLogout">退出</button>
          </template>
          <template v-else>
            <router-link to="/login">登录</router-link>
            <router-link to="/register">加入稻田</router-link>
          </template>
        </div>
        <span class="mobile-folio mono">23.4°N / 113.6°E · 从化 · 北回归线</span>
      </div>
    </transition>
    <button v-if="mobileOpen" class="menu-backdrop" type="button" aria-label="关闭导航" @click="mobileOpen = false"></button>

    <main class="content" :class="{ 'content-home': isHome }">
      <router-view v-slot="{ Component }">
        <transition name="page" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <!-- 页脚：首页是一整卷落款；内页只留一条窄落款，不必重复首页的阵仗 -->
    <footer v-if="isHome" class="footer footer-home">
      <span class="footer-ridge" aria-hidden="true"></span>
      <div class="footer-inner">
        <div class="footer-lead">
          <div class="lead-text">
            <span class="footer-kicker mono">卷 尾 · 落 款</span>
            <h2 class="font-callig">墨落稻田。</h2>
            <p class="footer-lead-note">一纸山水，一碗新米；写到这里，把笔搁下。</p>
          </div>
          <span class="footer-stamp" aria-hidden="true">从化<br>香米</span>
          <button class="back-top" type="button" aria-label="回到页面顶部" @click="backToTop">↑</button>
        </div>

        <div class="footer-grid">
          <div class="foot-brand">
            <router-link to="/" class="foot-title"><span>稻</span>从化香米</router-link>
            <p>一座持续在线的稻田地面站。<br>记录水土、农时，和一碗饭里的认真。</p>
          </div>
          <div class="foot-col">
            <h3>档案</h3>
            <router-link to="/articles">田野档案</router-link>
            <router-link to="/graph">知识星图</router-link>
            <router-link to="/map">产地地图</router-link>
          </div>
          <div class="foot-col">
            <h3>交互</h3>
            <router-link to="/quiz">答题闯关</router-link>
            <router-link to="/adaptive">自适应练习</router-link>
            <router-link to="/mistakes">错题本</router-link>
            <router-link to="/qa">智能问答</router-link>
            <router-link to="/personal">个人中心</router-link>
          </div>
          <div class="foot-col foot-coordinates">
            <h3>找到我们</h3>
            <span class="mono">23.4°N / 113.6°E</span>
            <span>中国 · 广州 · 从化</span>
            <span class="foot-status"><i aria-hidden="true"></i>粒粒皆有来处</span>
          </div>
        </div>

        <div class="foot-bottom mono">
          <span>© 2026 从化香米知识科普平台</span>
          <span>知农事 · 识好米 · 善其烹</span>
          <span>墨田长卷 · 秋收号</span>
        </div>
      </div>
    </footer>

    <!-- 内页页脚：一条窄落款，只留品牌、几处去处和版权 -->
    <footer v-else class="footer footer-mini">
      <span class="footer-ridge" aria-hidden="true"></span>
      <div class="fm-inner">
        <router-link to="/" class="fm-brand">
          <span class="fm-seal font-callig" aria-hidden="true">稻</span>
          <b class="font-callig">从化香米</b>
        </router-link>
        <nav class="fm-links" aria-label="页脚导航">
          <router-link to="/articles">田野档案</router-link>
          <router-link to="/graph">知识星图</router-link>
          <router-link to="/map">产地地图</router-link>
          <router-link to="/qa">智能问答</router-link>
          <router-link to="/quiz">答题闯关</router-link>
        </nav>
        <div class="fm-right">
          <span class="fm-note mono">知农事 · 识好米 · 善其烹</span>
          <button class="back-top fm-top" type="button" aria-label="回到页面顶部" @click="backToTop">↑</button>
        </div>
      </div>
      <p class="fm-copy mono">© 2026 从化香米知识科普平台 · 墨田长卷 · 秋收号</p>
    </footer>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { logout } from '../api'
/* 点击进入某项后，本项的悬停预览卡先收起；鼠标离开导航即恢复 */
const hoverOff = ref('')

const store = useUserStore()
const route = useRoute()
const router = useRouter()
const isHome = computed(() => route.path === '/')

const displayName = computed(() => store.user?.nickname || store.user?.username || '观测员')
const avatarInitial = computed(() => displayName.value.slice(0, 1))
const menus = [
  {
    path: '/articles', label: '田野档案', en: 'FIELD ARCHIVE', image: '/images/rice-jar.jpg',
    icon: 'M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z M14 3v5h5',
    desc: '品种、农艺、储存与米食，一篇讲清一件事。'
  },
  {
    path: '/graph', label: '知识星图', en: 'KNOWLEDGE MAP', image: '/images/variety-simiao.jpg',
    icon: 'M12 3l2.4 6.6L21 12l-6.6 2.4L12 21l-2.4-6.6L3 12l6.6-2.4z',
    desc: '从稻种到一碗饭，看见概念之间怎样互相牵着。'
  },
  {
    path: '/map', label: '产地地图', en: 'ORIGIN ATLAS', image: '/images/aerial-river.jpg',
    icon: 'M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2z M9 4v14 M15 6v14',
    desc: '沿流溪河标注田块与基地，看香米长在哪一段水土。'
  },
  {
    path: '/quiz', label: '答题闯关', en: 'FIELD QUIZ', image: '/images/quiz-basket.jpg',
    icon: 'M21 11.5V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11.5 M9 11l3 3L22 4',
    desc: '十道小题，一题一题把认识补齐。'
  },
  {
    path: '/qa', label: '智能问答', en: 'ASK THE FIELD', image: '/images/qa-book.jpg',
    icon: 'M21 11.5a8.4 8.4 0 0 1-9 8.4 9 9 0 0 1-4-1L3 20l1.2-4.6a8.4 8.4 0 0 1-1-4 8.4 8.4 0 0 1 8.4-8.4h.6A8.4 8.4 0 0 1 21 11.5z',
    desc: '把好奇说出来，答案会附上知识来源。'
  },
  {
    path: '/contribute', label: '稻香投稿', en: 'CONTRIBUTE', image: '/images/claypot-moody.jpg',
    icon: 'M12 20h9 M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z',
    desc: '把你见过的田、吃过的饭，写进这座档案。'
  }
]
const isActive = (path) => route.path.startsWith(path)

const searchKw = ref('')
const mobileOpen = ref(false)
/* 导航可以向上收起，给内容腾地方。不进本地记忆：下次进来总是展开的 */
const navCollapsed = ref(false)
const goSearch = () => {
  const value = searchKw.value.trim()
  if (!value) return
  mobileOpen.value = false
  router.push({ path: '/search', query: { q: value } })
}
const onLogout = async () => {
  try { await logout() } catch { /* 本地登录态始终清理 */ }
  store.logout()
  mobileOpen.value = false
  router.push('/login')
}

const scrolled = ref(false)
const progressEl = ref(null)
const navHidden = ref(false)
let lastY = 0
let accumulated = 0
let ticking = false
let maxScroll = 0
let lastProgress = -1
let maxTimer = 0
let bodyObserver = null

// 页面高度只在挂载/尺寸变化/内容增删后重算，避免每帧读 scrollHeight 触发同步布局
const measureMax = () => {
  maxScroll = Math.max(document.documentElement.scrollHeight - window.innerHeight, 0)
}
const scheduleMeasureMax = () => {
  clearTimeout(maxTimer)
  maxTimer = setTimeout(measureMax, 120)
}

const readScroll = () => {
  ticking = false
  const y = window.scrollY || 0
  const nowScrolled = y > 10
  if (scrolled.value !== nowScrolled) scrolled.value = nowScrolled

  // 页面高度估算：拖动中一律用缓存值，仅在尚未测量时补一次
  if (maxScroll <= 0) measureMax()
  const p = maxScroll > 0 ? Math.min((y / maxScroll) * 100, 100) : 0
  const rounded = Math.round(p * 10) / 10
  if (progressEl.value && rounded !== lastProgress) {
    lastProgress = rounded
    progressEl.value.style.transform = `scaleX(${rounded / 100})`
  }

  const delta = y - lastY
  lastY = y
  accumulated += delta

  // 到顶一律展卷
  if (y <= 32) {
    navHidden.value = false
    accumulated = 0
    return
  }
  // 向下滑超过阈值：收卷；向上滑：展卷
  if (accumulated > 46) {
    navHidden.value = true
    accumulated = 0
  } else if (accumulated < -26) {
    navHidden.value = false
    accumulated = 0
  }
}

const onScroll = () => {
  if (ticking) return
  ticking = true
  requestAnimationFrame(readScroll)
}
const onKeydown = (event) => {
  if (event.key === 'Escape') mobileOpen.value = false
}
const onResize = () => {
  if (window.innerWidth > 1100) mobileOpen.value = false
  scheduleMeasureMax()
}
const backToTop = () => {
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  window.scrollTo({ top: 0, behavior: reduced ? 'auto' : 'smooth' })
  navHidden.value = false
}

/* 导航默认展开且保持展开，是否卷起只由用户点收起键决定 */
watch(() => route.path, () => {
  mobileOpen.value = false
  navHidden.value = false
  window.scrollTo({ top: 0, behavior: 'auto' })
})
watch(mobileOpen, (open) => { document.body.style.overflow = open ? 'hidden' : '' })

onMounted(() => {
  lastY = window.scrollY || 0
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('keydown', onKeydown)
  window.addEventListener('resize', onResize, { passive: true })
  // 内容高度变化（首屏图片加载、路由切换）时重算，一次观察替代每帧读取
  if (typeof ResizeObserver !== 'undefined') {
    bodyObserver = new ResizeObserver(scheduleMeasureMax)
    bodyObserver.observe(document.body)
  }
  readScroll()
})
onUnmounted(() => {
  document.body.style.overflow = ''
  clearTimeout(maxTimer)
  if (bodyObserver) { bodyObserver.disconnect(); bodyObserver = null }
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('keydown', onKeydown)
  window.removeEventListener('resize', onResize)
})
</script>

<style scoped>
.consumer {
  /* 导航改成 fixed 覆盖层：正文固定让出一个导航高度，收起/展开只卷导航本身，正文一像素都不动 */
  --nav-h: 56px;
  min-height: 100vh; display: flex; flex-direction: column; position: relative; z-index: 1;
  padding-top: var(--nav-h);
}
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
.consumer:has(.nav.is-collapsed) .nav-toggle { --ty: 12px; }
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

/* ============ 移动抽屉：一页宣纸 ============ */
.mobile-panel {
  position: fixed; top: 64px; right: 0; bottom: 0; z-index: 91;
  width: min(440px, 92vw);
  padding: 28px;
  background:
    linear-gradient(180deg, rgba(253, 250, 241, .98), rgba(244, 238, 224, .99));
  border-left: 1px solid var(--line-strong);
  border-radius: 2px 0 0 0;
  overflow-y: auto;
  box-shadow: -24px 0 50px -30px rgba(33, 31, 25, .5);
}
.mobile-seal {
  position: absolute; top: 16px; right: 22px;
  color: rgba(166, 51, 31, .35);
  font-size: 40px;
  pointer-events: none;
}
.mobile-search { display: flex; margin-top: 14px; border-bottom: 1px solid var(--line-strong); }
.mobile-search input { width: 100%; height: 48px; padding: 0 4px; border: 0; outline: 0; background: transparent; color: var(--ink); font-family: var(--sans); font-size: 13px; }
.mobile-search input::placeholder { color: var(--paper-muted); }
.mobile-search button { width: 44px; border: 0; background: transparent; color: var(--green-deep); font-size: 20px; cursor: pointer; }
.mobile-panel nav { margin-top: 22px; border-top: 1px solid var(--line); }
.mobile-panel nav a {
  display: grid; grid-template-columns: 18px 40px 1fr 24px; align-items: center;
  min-height: 66px;
  border-bottom: 1px solid var(--line);
  color: var(--ink); font-family: var(--display); font-size: 22px; letter-spacing: .04em;
  transition: color var(--dur-fast), padding-left var(--dur-fast), background var(--dur-fast);
}
.mobile-panel nav a > span { color: var(--green); font-family: var(--mono); font-size: 10px; }
.mobile-panel nav a b { font-family: var(--mono); font-size: 15px; font-weight: 400; }
.mobile-panel nav a.active, .mobile-panel nav a:hover { color: var(--green-deep); padding-left: 8px; background: var(--ink-06); }
.mobile-account { display: flex; gap: 20px; flex-wrap: wrap; margin-top: 30px; }
.mobile-account a, .mobile-account button {
  display: inline-flex; align-items: center; min-height: 44px; padding: 0;
  border: 0; border-bottom: 1.5px solid var(--cinnabar);
  background: transparent; color: var(--ink);
  font-family: var(--sans); font-size: 12.5px; letter-spacing: .06em; cursor: pointer;
}
.mobile-folio { display: block; margin-top: 44px; color: var(--paper-muted); font-size: 10px; letter-spacing: .12em; }
.menu-backdrop { position: fixed; inset: 64px 0 0; z-index: 90; border: 0; background: rgba(19, 18, 16, .48); backdrop-filter: blur(3px); cursor: pointer; }
.mobile-menu-enter-active, .mobile-menu-leave-active { transition: transform 240ms var(--ease-out), opacity 180ms var(--ease-out); }
.mobile-menu-enter-from, .mobile-menu-leave-to { transform: translateX(100%); opacity: 0; }

/* ============ 内容 ============ */
/* z-index 高于 .footer：首页的 fixed 章节轨道在本层叠上下文内，
   若与 footer 同级会被 footer（DOM 靠后）整块盖住，导致“墨落稻田”段轨道消失 */
.content { flex: 1; width: 100%; max-width: 1240px; margin: 0 auto; padding: 14px 28px 0; position: relative; z-index: 2; overflow-x: clip; }
/* 内容区的固定背景层在 content 的层叠上下文里铺满视口，会连页脚一起罩住。
   页脚统一压在它上面，否则浅色功能页的页脚会被洗成灰白，字都看不清 */
.consumer > .footer { z-index: 3; }
/* 一屏承诺：闯关 / 投稿主内容恰好一屏；页脚保留在折叠线之下（不算在一屏内） */
.content-home { max-width: none; padding: 0; }
.content-home + .footer { margin-top: 0; }

/* ============ 页脚：浓墨落款 ============ */
.footer {
  position: relative; z-index: 1;
  margin-top: 20px;
  background:
    linear-gradient(180deg, #201e17, #171610 62%, #12110d);
  color: var(--paper-warm);
  border-top: 4px solid rgba(33, 31, 25, .9);
  overflow: hidden;
}
/* ── 内页窄页脚：一条落款，约 96px 高 ── */
.footer-mini { margin-top: 14px; border-top-width: 3px; }
.footer-mini .footer-ridge { height: 10px; }
.fm-inner {
  position: relative;
  display: flex; align-items: center; gap: 18px clamp(20px, 3vw, 44px); flex-wrap: wrap;
  max-width: 1600px; margin: 0 auto;
  padding: 9px clamp(20px, 4.5vw, 76px) 8px;
}
.fm-brand {
  display: inline-flex; align-items: center; gap: 10px;
  min-height: 36px; text-decoration: none;
  color: var(--paper-warm);
}
.fm-seal {
  width: 26px; height: 26px; display: grid; place-items: center;
  border: 1px solid rgba(250, 246, 234, .42); border-radius: 2px;
  color: var(--paper-warm); font-size: 15px; line-height: 1;
}
.fm-brand b { font-weight: 400; font-size: 18px; letter-spacing: .1em; }
.fm-links { display: flex; align-items: center; gap: 2px 20px; flex-wrap: wrap; }
.fm-links a {
  min-height: 32px; display: inline-flex; align-items: center;
  color: rgba(250, 246, 234, .6); font-size: 12.5px; text-decoration: none;
  border-bottom: 1px solid transparent;
  transition: color var(--dur-fast), border-color var(--dur-fast);
}
.fm-links a:hover { color: var(--paper-warm); border-bottom-color: rgba(244, 201, 182, .55); }
.fm-right { margin-left: auto; display: flex; align-items: center; gap: 16px; }
.fm-note { color: rgba(250, 246, 234, .62); font-size: 10.5px; letter-spacing: .18em; }
.back-top.fm-top { width: 38px; height: 38px; font-size: 15px; border-color: rgba(250, 246, 234, .38); }
.fm-copy {
  position: relative;
  margin: 0; padding: 6px clamp(20px, 4.5vw, 76px) 7px;
  border-top: 1px solid rgba(250, 246, 234, .1);
  color: rgba(250, 246, 234, .55);
  font-size: 10.5px; letter-spacing: .12em;
  text-align: center;
}
/* 窄屏：品牌与回顶一行，去处一行，版权一行 */
@media (max-width: 640px) {
  .fm-inner { padding: 13px 18px 9px; gap: 8px 14px; }
  .fm-brand { order: 0; }
  .fm-right { order: 1; margin-left: auto; }
  .fm-note { display: none; }
  .fm-links { order: 2; width: 100%; gap: 0 18px; }
  .fm-links a { min-height: 30px; font-size: 12px; }
  .back-top.fm-top { width: 34px; height: 34px; font-size: 14px; }
  .fm-copy { padding: 8px 18px 10px; font-size: 9px; }
}

/* 顶部一道山脊 */
.footer-ridge {
  position: absolute; left: 0; right: 0; top: 0; height: 84px;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='900' height='84' viewBox='0 0 900 84' preserveAspectRatio='none'%3E%3Cpath d='M0 84 L0 62 L70 40 L120 56 L180 26 L246 54 L306 20 L372 50 L436 32 L500 58 L556 24 L620 50 L686 18 L748 48 L812 30 L862 52 L900 40 L900 84 Z' fill='rgba(250,246,234,0.07)'/%3E%3C/svg%3E");
  background-size: 100% 100%;
  opacity: .9;
  pointer-events: none;
}
.footer::before {
  content: ""; position: absolute; inset: 0; opacity: .16; pointer-events: none;
  background-image: radial-gradient(rgba(250, 246, 234, .5) 1px, transparent 1.2px);
  background-size: 24px 24px;
  mask-image: linear-gradient(180deg, transparent, #000 70%);
}
.footer-inner { position: relative; max-width: 1600px; margin: 0 auto; padding: 0 clamp(20px, 4.5vw, 76px); }
/* 首页有固定章节轨道占住左列：轨道显示的宽度段里，页脚同样留净空，避免与“从化香米”落款重合 */
@media (min-width: 1241px) {
  .content-home + .footer .footer-inner { padding-left: clamp(92px, 7vw, 116px); }
}
.footer-lead {
  display: flex; align-items: center; justify-content: space-between; gap: 30px;
  min-height: 252px;
  border-bottom: 1px solid rgba(250, 246, 234, .16);
}
.footer-kicker { display: inline-flex; align-items: center; gap: 10px; color: rgba(250, 246, 234, .62); font-size: 10px; letter-spacing: .22em; }
.footer-kicker::before { content: ""; width: 6px; height: 6px; background: var(--cinnabar); flex: none; transform: rotate(-4deg); }
.footer-lead h2 {
  margin: 16px 0 0;
  font-size: clamp(46px, 5.4vw, 92px);
  font-weight: 400;
  line-height: 1.02;
  letter-spacing: .06em;
  color: var(--paper-warm);
}
.footer-lead-note { margin: 16px 0 0; color: rgba(250, 246, 234, .56); font-family: var(--serif); font-size: 12.5px; letter-spacing: .06em; }
/* ── 首页页脚：留书法落款的仪式感，但不再摆满四栏 ── */
.footer-home { margin-top: 56px; }
.footer-home .footer-lead { min-height: 138px; }
.footer-home .footer-lead h2 {
  margin-top: 10px;
  font-size: clamp(30px, 3.2vw, 52px);
  letter-spacing: .07em;
  line-height: 1.06;
}
.footer-home .footer-lead-note { margin-top: 10px; font-size: 12px; }
.footer-home .footer-stamp { width: 62px; height: 62px; font-size: 13px; box-shadow: inset 0 0 0 2px #171610, inset 0 0 0 3px rgba(196, 74, 48, .8); }
.footer-home .back-top { width: 46px; height: 46px; font-size: 17px; }
/* 去处已在顶部导航与章节轨道里，页脚不再重复四栏 */
.footer-home .footer-grid { display: none; }
.footer-home .foot-bottom { padding: 14px 0 18px; }
@media (max-width: 640px) {
  .footer-home { margin-top: 40px; }
  .footer-home .footer-lead { min-height: 0; padding: 22px 0 18px; gap: 16px; }
  .footer-home .footer-lead h2 { font-size: 32px; }
  .footer-home .footer-stamp { width: 52px; height: 52px; font-size: 12px; }
  .footer-home .back-top { width: 40px; height: 40px; }
  .footer-home .foot-bottom { flex-direction: column; gap: 6px; font-size: 9.5px; }
}

/* 朱砂大印 */
.footer-stamp {
  flex: none;
  display: grid; place-items: center;
  width: 92px; height: 92px;
  margin-right: 8px;
  border: 2px solid rgba(196, 74, 48, .9);
  border-radius: 3px;
  color: rgba(224, 120, 96, .95);
  font-family: var(--serif); font-weight: 900; font-size: 18px; line-height: 1.35;
  text-align: center;
  transform: rotate(-5deg);
  box-shadow: inset 0 0 0 2px #171610, inset 0 0 0 4px rgba(196, 74, 48, .8);
  opacity: .9;
}
.back-top {
  width: 60px; height: 60px; flex: none;
  border: 1px solid rgba(250, 246, 234, .55); border-radius: 50%;
  background: transparent; color: rgba(250, 246, 234, .72);
  cursor: pointer; font-size: 22px;
  transition: background-color var(--dur-fast), border-color var(--dur-fast), color var(--dur-fast);
}
.back-top:hover { background: var(--paper-warm); color: var(--ink); transform: translateY(-4px); }
.footer-grid { display: grid; grid-template-columns: 2.2fr 1fr 1.2fr 1.5fr; gap: 40px; padding: 54px 0; }
.foot-title { display: inline-flex; align-items: center; gap: 12px; min-height: 44px; font-family: var(--display); font-size: 19px; letter-spacing: .06em; color: var(--paper-warm); }
.foot-title > span {
  width: 32px; height: 32px; display: grid; place-items: center;
  border: 1px solid rgba(250, 246, 234, .45); border-radius: 2px;
  color: var(--paper-warm); font-size: 16px;
  transform: rotate(-3deg);
}
.foot-brand p { margin: 18px 0 22px; color: rgba(250, 246, 234, .6); font-size: 12px; line-height: 1.95; }
.foot-col { position: relative; }
.foot-col h3 { margin: 0 0 16px; padding-bottom: 10px; color: rgba(250, 246, 234, .72); font-family: var(--sans); font-size: 12px; font-weight: 600; letter-spacing: .18em; }
.foot-col h3::after { content: ""; display: block; width: 32px; height: 2px; margin-top: 6px; background: linear-gradient(90deg, rgba(250, 246, 234, .6) 60%, transparent); }
.foot-col a, .foot-col > span { display: flex; align-items: center; width: fit-content; min-height: 40px; color: var(--paper-warm); font-size: 12.5px; transition: color var(--dur-fast), padding-left var(--dur-fast); }
.foot-col a:hover { color: var(--paper-warm); padding-left: 6px; text-decoration: underline; text-underline-offset: 4px; }
.foot-coordinates > span { font-family: var(--mono); font-size: 10px; letter-spacing: .08em; color: rgba(250, 246, 234, .6); }
.foot-status { display: inline-flex; align-items: center; gap: 8px; }
.foot-status i { width: 7px; height: 7px; border-radius: 50%; background: var(--green-soft); }
.foot-bottom {
  display: flex; justify-content: space-between; gap: 20px;
  padding: 18px 0 24px;
  border-top: 1px solid rgba(250, 246, 234, .16);
  color: rgba(250, 246, 234, .58); font-size: 10px;
}

@media (max-width: 1280px) {
  .nav-search { display: none; }
}
@media (max-width: 1100px) {
  .menu, .right { display: none; }
  .menu-toggle { display: block; }
}
@media (max-width: 800px) {
  .content { padding: 22px 20px 0; }
  .content-home { padding: 0; }
  .footer-grid { grid-template-columns: 1.5fr 1fr 1fr; }
  .foot-coordinates { grid-column: 1 / -1; }
  .footer-lead { min-height: 200px; flex-wrap: wrap; }
  .footer-stamp { width: 74px; height: 74px; font-size: 15px; }
}
@media (max-width: 560px) {
  .consumer { --nav-h: 58px; }
  .nav { width: calc(100% - 16px); }
  .nav-toggle { width: 86px; height: 21px; }
  .nav-inner { padding-inline: 14px; }
  .brand-seal { width: 30px; height: 30px; font-size: 14px; }
  .brand-name { font-size: 16px; }
  .brand-sub { display: none; }
  .mobile-panel { top: 66px; width: 100%; border-left: 0; }
  .menu-backdrop { top: 66px; }
  .footer-inner { padding-inline: 20px; }
  .footer-lead { min-height: 180px; }
  .footer-lead h2 { font-size: 40px; }
  .footer-kicker { font-size: 9px; }
  .footer-stamp { display: none; }
  .back-top { width: 48px; height: 48px; }
  .footer-grid { grid-template-columns: 1fr 1fr; gap: 34px 20px; }
  .foot-brand { grid-column: 1 / -1; }
  .foot-bottom { flex-direction: column; gap: 6px; }
}
/* 内页页脚在所有视口高度下保持同一副样子：矮屏由功能页整体等比缩小（v-fit）腾出位置，
   页脚自己不再被压扁 */
</style>
