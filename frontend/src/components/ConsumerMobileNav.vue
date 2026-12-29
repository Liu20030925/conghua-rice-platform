<template>
    <transition name="mobile-menu">
      <div v-if="open" id="mobile-navigation" class="mobile-panel">
        <span class="mobile-seal font-callig" aria-hidden="true">米</span>
        <form class="mobile-search" role="search" @submit.prevent="emit('search')">
          <label class="sr-only" for="mobile-search">全站搜索</label>
          <input id="mobile-search" :value="searchKw" @input="emit('update:searchKw', $event.target.value)" type="search" placeholder="检索稻田…" maxlength="60">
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
          <template v-if="isLogin">
            <router-link to="/personal">{{ displayName }}的观测档案</router-link>
            <router-link v-if="isAdmin" to="/admin">控制台</router-link>
            <button type="button" @click="emit('logout')">退出</button>
          </template>
          <template v-else>
            <router-link to="/login">登录</router-link>
            <router-link to="/register">加入稻田</router-link>
          </template>
        </div>
        <span class="mobile-folio mono">23.4°N / 113.6°E · 从化 · 北回归线</span>
      </div>
    </transition>
    <button v-if="open" class="menu-backdrop" type="button" aria-label="关闭导航" @click="emit('close')"></button>
</template>

<script setup>
const props = defineProps({
  open: { type: Boolean, default: false },
  menus: { type: Array, default: () => [] },
  currentPath: { type: String, default: '' },
  searchKw: { type: String, default: '' },
  isLogin: { type: Boolean, default: false },
  isAdmin: { type: Boolean, default: false },
  displayName: { type: String, default: '' }
})
const emit = defineEmits(['update:searchKw', 'search', 'logout', 'close'])

const isActive = (path) => props.currentPath.startsWith(path)
</script>

<style scoped>
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0, 0, 0, 0); white-space: nowrap; border: 0; }

/* 功能小图标：细线、墨色，hover/active 时点亮 */
.menu-ico {
  flex: none; width: 13px; height: 13px;
  fill: none; stroke: currentColor; stroke-width: 1.7;
  stroke-linecap: round; stroke-linejoin: round;
  opacity: .55;
  transition: opacity var(--dur-fast);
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

@media (max-width: 560px) {
  .mobile-panel { top: 66px; width: 100%; border-left: 0; }
  .menu-backdrop { top: 66px; }
}
</style>
