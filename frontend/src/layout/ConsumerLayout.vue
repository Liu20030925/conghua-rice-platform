<template>
  <div class="consumer">
    <ConsumerNav ref="navRef" :menus="menus" :current-path="route.path"
      :scrolled="scrolled" :nav-hidden="navHidden" :nav-collapsed="navCollapsed"
      :mobile-open="mobileOpen" v-model:search-kw="searchKw"
      :is-login="store.isLogin" :is-admin="store.isAdmin" :avatar="store.user?.avatar || ''"
      :display-name="displayName" :avatar-initial="avatarInitial"
      @search="goSearch" @logout="onLogout" @admin="router.push('/admin')"
      @toggle-mobile="mobileOpen = !mobileOpen" @toggle-collapsed="navCollapsed = !navCollapsed" />

    <ConsumerMobileNav :open="mobileOpen" :menus="menus" :current-path="route.path"
      v-model:search-kw="searchKw" :is-login="store.isLogin" :is-admin="store.isAdmin"
      :display-name="displayName"
      @search="goSearch" @logout="onLogout" @close="mobileOpen = false" />
    <main class="content" :class="{ 'content-home': isHome }">
      <router-view v-slot="{ Component }">
        <transition name="page" mode="out-in">
          <component :is="Component" :key="route.path" />
        </transition>
      </router-view>
    </main>
    <AmbientField />
    <ConsumerFooter :is-home="isHome" @back-top="backToTop" />
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { logout } from '../api'
import ConsumerNav from '../components/ConsumerNav.vue'
import ConsumerMobileNav from '../components/ConsumerMobileNav.vue'
import ConsumerFooter from '../components/ConsumerFooter.vue'
import AmbientField from '../components/AmbientField.vue'
const store = useUserStore()
const route = useRoute()
const router = useRouter()
const isHome = computed(() => route.path === '/')

const displayName = computed(() => store.user?.nickname || store.user?.username || '观测员')
const avatarInitial = computed(() => displayName.value.slice(0, 1))
const menus = [
  {
    path: '/articles', label: '田野档案', en: 'FIELD ARCHIVE', image: '/images/rice-jar.webp',
    icon: 'M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z M14 3v5h5',
    desc: '品种、农艺、储存与米食，一篇讲清一件事。'
  },
  {
    path: '/graph', label: '知识星图', en: 'KNOWLEDGE MAP', image: '/images/variety-simiao.webp',
    icon: 'M12 3l2.4 6.6L21 12l-6.6 2.4L12 21l-2.4-6.6L3 12l6.6-2.4z',
    desc: '从稻种到一碗饭，看见概念之间怎样互相牵着。'
  },
  {
    path: '/map', label: '产地地图', en: 'ORIGIN ATLAS', image: '/images/aerial-river.webp',
    icon: 'M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2z M9 4v14 M15 6v14',
    desc: '沿流溪河标注田块与基地，看香米长在哪一段水土。'
  },
  {
    path: '/quiz', label: '答题闯关', en: 'FIELD QUIZ', image: '/images/quiz-basket.webp',
    icon: 'M21 11.5V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11.5 M9 11l3 3L22 4',
    desc: '十道小题，一题一题把认识补齐。'
  },
  {
    path: '/qa', label: '智能问答', en: 'ASK THE FIELD', image: '/images/qa-book.webp',
    icon: 'M21 11.5a8.4 8.4 0 0 1-9 8.4 9 9 0 0 1-4-1L3 20l1.2-4.6a8.4 8.4 0 0 1-1-4 8.4 8.4 0 0 1 8.4-8.4h.6A8.4 8.4 0 0 1 21 11.5z',
    desc: '把好奇说出来，答案会附上知识来源。'
  },
  {
    path: '/contribute', label: '稻香投稿', en: 'CONTRIBUTE', image: '/images/claypot-moody.webp',
    icon: 'M12 20h9 M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z',
    desc: '把你见过的田、吃过的饭，写进这座档案。'
  }
]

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
const navRef = ref(null)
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
  const progressEl = navRef.value?.progressEl?.value ?? navRef.value?.progressEl
  if (progressEl && rounded !== lastProgress) {
    lastProgress = rounded
    progressEl.style.transform = `scaleX(${rounded / 100})`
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

@media (max-width: 800px) {
  .content { padding: 22px 20px 0; }
  .content-home { padding: 0; }
}
@media (max-width: 560px) {
  .consumer { --nav-h: 58px; }
}
</style>
