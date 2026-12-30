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

        <form class="nav-search" role="search" @submit.prevent="emit('search')">
          <label class="sr-only" for="desktop-search">全站搜索</label>
          <input id="desktop-search" :value="searchKw" @input="emit('update:searchKw', $event.target.value)" type="search" placeholder="检索稻田…" maxlength="60">
          <button type="submit" aria-label="提交搜索">⌕</button>
        </form>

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
import { ref } from 'vue'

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
</style>
