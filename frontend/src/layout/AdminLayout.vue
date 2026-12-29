<template>
  <div class="admin">
    <!-- 顶栏：横跨全宽 -->
    <header class="topbar">
      <div class="tb-brand">
        <svg width="26" height="26" viewBox="0 0 34 34" fill="none" aria-hidden="true">
          <circle cx="17" cy="17" r="16" stroke="#a8781f" stroke-width="1.5" />
          <path d="M17 27V13" stroke="#2a5039" stroke-width="1.8" stroke-linecap="round" />
          <path d="M17 15c-3.2-.4-5-2.4-5.4-5.6 3.2.4 5 2.4 5.4 5.6Z" fill="#2a5039" />
          <path d="M17 15c3.2-.4 5-2.4 5.4-5.6-3.2.4-5 2.4-5.4 5.6Z" fill="#2a5039" />
          <path d="M17 20c-3.2-.4-5-2.4-5.4-5.6 3.2.4 5 2.4 5.4 5.6Z" fill="#a8781f" />
          <path d="M17 20c3.2-.4 5-2.4 5.4-5.6-3.2.4-5 2.4-5.4 5.6Z" fill="#a8781f" />
        </svg>
        <span class="tb-brand-text font-display">从化香米 · 管理控制台</span>
      </div>
      <h1 class="page-title font-display">{{ pageTitle }}</h1>
      <div class="tb-right">
        <button class="tb-btn" @click="$router.push('/')">
          <!-- eslint-disable-next-line vue/no-v-html -- 静态图标常量，无用户输入 -->
          <span class="mi-icon" v-html="icons.home"></span>返回前台
        </button>
        <el-dropdown trigger="click" @command="onCommand">
          <div class="tb-user">
            <el-avatar :size="32" :src="store.user?.avatar || undefined" class="tb-avatar">
              {{ avatarInitial }}
            </el-avatar>
            <span class="tb-nick">{{ displayName }}</span>
            <span class="tb-caret">▾</span>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="personal">个人中心</el-dropdown-item>
              <el-dropdown-item divided command="logout">
                <span style="color:#9c2c15">退出登录</span>
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <!-- 下方：侧栏 + 内容 -->
    <div class="body-row">
      <aside class="aside">
        <div v-for="group in menu" :key="group.label" class="menu-group">
          <div class="group-label">{{ group.label }}</div>
          <router-link v-for="item in group.items" :key="item.path" :to="item.path" class="menu-item"
            :class="{ active: isActive(item.path) }">
            <!-- eslint-disable-next-line vue/no-v-html -- 菜单图标为前端内置常量，非用户输入 -->
            <span class="mi-icon" v-html="item.icon"></span>
            <span>{{ item.label }}</span>
          </router-link>
        </div>
        <div class="aside-foot">知农事 · 识好米 · 善其烹</div>
      </aside>

      <main class="main">
        <!-- 后台主打高效：无路由过渡，页面即时切换 -->
        <router-view v-slot="{ Component }">
          <component :is="Component" :key="$route.path" />
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { logout } from '../api'

const store = useUserStore()
const route = useRoute()
const router = useRouter()

const displayName = computed(() => store.user?.nickname || store.user?.username || '管理员')
const avatarInitial = computed(() => displayName.value.slice(0, 1))

const svg = (d) =>
  `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="${d}"/></svg>`

const icons = {
  home: svg('M3 10.5 12 3l9 7.5M5 9.5V21h14V9.5'),
  dashboard: svg('M4 13h6V4H4v9Zm0 7h6v-4H4v4Zm10 0h6V11h-6v9Zm0-16v4h6V4h-6Z'),
  article: svg('M4 5a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V5Zm4 4h8M8 13h8M8 17h5'),
  category: svg('M4 4h7v7H4V4Zm9 0h7v7h-7V4ZM4 13h7v7H4v-7Zm9 0h7v7h-7v-7Z'),
  comment: svg('M21 12a8 8 0 0 1-8 8H4l2.5-3A8 8 0 1 1 21 12Z'),
  share: svg('M18 8a3 3 0 1 0-2.8-4M18 8a3 3 0 0 1-2.8-4M6 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Zm12 7a3 3 0 1 0 0-6 3 3 0 0 0 0 6ZM8.6 13.5l6.8 4M15.4 6.5l-6.8 4'),
  question: svg('M12 17h.01M9.1 9a3 3 0 0 1 5.8 1c0 2-3 2.4-3 4.5M12 21a9 9 0 1 1 0-18 9 9 0 0 1 0 18Z'),
  base: svg('M12 21s-7-5.5-7-11a7 7 0 0 1 14 0c0 5.5-7 11-7 11Zm0-8.5a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5Z'),
  kb: svg('M4 19.5A2.5 2.5 0 0 1 6.5 17H20V3H6.5A2.5 2.5 0 0 0 4 5.5v14Zm0 0A2.5 2.5 0 0 0 6.5 22H20v-5M9 7h7'),
  ai: svg('M12 3l1.9 4.6L18.5 9l-4.6 1.4L12 15l-1.9-4.6L5.5 9l4.6-1.4L12 3Zm7 10 1 2.4 2.5.8-2.5.7-1 2.3-1-2.3-2.4-.7 2.4-.8 1-2.4Z'),
  safety: svg('M12 3l8 3v6c0 4.5-3.4 7.9-8 9-4.6-1.1-8-4.5-8-9V6l8-3Zm-3 9 2.2 2.2L15.5 10'),
  user: svg('M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm-8 9a8 8 0 0 1 16 0')
}

const menu = [
  {
    label: '总览',
    items: [
      { path: '/admin', label: '数据看板', icon: icons.dashboard },
      { path: '/admin/screen', label: '运营大屏', icon: icons.dashboard }
    ]
  },
  {
    label: '内容管理',
    items: [
      { path: '/admin/article', label: '文章管理', icon: icons.article },
      { path: '/admin/category', label: '分类管理', icon: icons.category },
      { path: '/admin/comment', label: '评论审核', icon: icons.comment },
      { path: '/admin/submission', label: '投稿审核', icon: icons.comment },
      { path: '/admin/share', label: '分享卡片', icon: icons.share }
    ]
  },
  {
    label: '知识运营',
    items: [
      { path: '/admin/question', label: '题库管理', icon: icons.question },
      { path: '/admin/base', label: '基地管理', icon: icons.base },
      { path: '/admin/kb', label: '知识库', icon: icons.kb }
    ]
  },
  {
    label: '智能服务',
    items: [
      { path: '/admin/qa-gaps', label: '知识缺口', icon: icons.ai },
      { path: '/admin/ai', label: 'AI 辅助创作', icon: icons.ai },
      { path: '/admin/safety', label: '内容安全', icon: icons.safety }
    ]
  },
  {
    label: '系统',
    items: [{ path: '/admin/user', label: '用户管理', icon: icons.user }]
  }
]

const isActive = (path) => path === '/admin' ? route.path === '/admin' : route.path.startsWith(path)

const pageTitle = computed(() => {
  for (const g of menu) {
    for (const it of g.items) {
      if (isActive(it.path)) return it.label
    }
  }
  return '管理控制台'
})

const onCommand = async (cmd) => {
  if (cmd === 'personal') {
    router.push('/personal')
  } else if (cmd === 'logout') {
    try { await logout() } catch { /* ignore */ }
    store.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
/* 根节点建立层叠上下文（z-index:1 > 全局水墨背景 z-index:0），
   否则全局 fixed 山水层会画在本布局之上，侧栏出现"穿模" */
.admin { height: 100vh; display: flex; flex-direction: column; overflow: hidden; position: relative; z-index: 1; }

/* ============ 顶栏（横跨全宽，墨色轴头 + 纸面） ============ */
.topbar {
  height: 62px; flex-shrink: 0;
  background: linear-gradient(90deg, #1b1a15 0%, #1b1a15 216px, rgba(250, 246, 234, .97) 216px);
  border-bottom: 1px solid var(--line-strong);
  display: flex; align-items: center;
  padding: 0 24px 0 0; position: relative; z-index: 10;
}
.tb-brand {
  width: 216px; flex-shrink: 0;
  display: flex; align-items: center; gap: 9px; padding-left: 18px;
}
.tb-brand-text { color: #F3EDDD; font-size: 15.5px; letter-spacing: .04em; white-space: nowrap; }
.page-title {
  font-size: 17px; color: var(--ink); margin: 0 0 0 26px;
  padding-left: 26px; border-left: 1px solid var(--line);
  display: inline-flex; align-items: center; gap: 10px;
  flex-shrink: 0; font-weight: 400;
}
/* 页题左侧朱砂方点 */
.page-title::before { content: ""; width: 6px; height: 6px; background: var(--cinnabar); flex: none; }
.tb-right { margin-left: auto; display: flex; align-items: center; gap: 14px; }
.tb-btn {
  display: inline-flex; align-items: center; gap: 6px;
  height: 34px; padding: 0 14px; border-radius: 2px;
  border: 1px solid var(--line-strong); background: none;
  color: var(--ink); font-size: 13px; cursor: pointer;
  font-family: inherit; transition: background .18s, color .18s, border-color .18s;
}
.tb-btn:hover { background: var(--green-deep); border-color: var(--green-deep); color: var(--paper); }
.tb-user {
  display: flex; align-items: center; gap: 8px; cursor: pointer;
  padding: 4px 8px 4px 4px; border-radius: 999px;
  border: 1px solid transparent; transition: border-color .18s, background .18s;
}
.tb-user:hover { border-color: var(--line); background: var(--ink-06); }
.tb-avatar { background: var(--green-deep); color: var(--paper); font-size: 14px; box-shadow: 0 0 0 2px var(--gold) inset; }
.tb-nick { font-size: 13.5px; color: var(--ink); max-width: 10em; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tb-caret { font-size: 11px; color: var(--muted); }
.mi-icon { display: inline-flex; width: 16px; height: 16px; flex-shrink: 0; }

/* ============ 主体行：侧栏 + 内容 ============ */
.body-row { flex: 1; display: flex; overflow: hidden; }

/* ============ 侧栏：浓墨立轴，激活态朱砂条 ============ */
.aside {
  width: 216px; flex-shrink: 0;
  background: linear-gradient(180deg, #23211a, #171610);
  display: flex; flex-direction: column; overflow-y: auto;
  padding-top: 10px;
  border-right: 1px solid rgba(250, 246, 234, .08);
}
.aside::-webkit-scrollbar { width: 0; }

.menu-group { padding: 12px 12px 0; }
.group-label {
  font-size: 11px; letter-spacing: .24em; color: rgba(250, 246, 234, .4);
  padding: 0 10px 6px;
}
.menu-item {
  display: flex; align-items: center; gap: 10px;
  padding: 9px 10px; margin-bottom: 2px; border-radius: 2px;
  color: rgba(250, 246, 234, .74); font-size: 13.5px; text-decoration: none;
  position: relative; transition: background .18s, color .18s, padding-left .24s var(--ease-out);
}
.menu-item:hover { background: rgba(250, 246, 234, .07); color: var(--paper-warm); padding-left: 14px; }
.menu-item.active { background: rgba(250, 246, 234, .1); color: var(--paper-warm); font-weight: 600; }
.menu-item.active::before {
  content: ""; position: absolute; left: 0; top: 8px; bottom: 8px;
  width: 3px; border-radius: 1px; background: var(--cinnabar);
}
.aside-foot {
  margin-top: auto; padding: 16px;
  font-size: 11px; letter-spacing: .2em; color: rgba(250, 246, 234, .32);
  text-align: center;
}

/* ============ 主区 ============ */
.main {
  flex: 1;
  background:
    linear-gradient(180deg, rgba(250, 246, 234, .92), rgba(244, 238, 224, .96));
  padding: 22px 24px;
  overflow-y: auto;
}

/* 后台无换页过渡：不设 enter/leave 动画，内容直接呈现 */

/* 统一卡片观感：宣纸直角 + 淡墨线 + 柔墨影 */
.main :deep(.el-card) {
  border-radius: var(--radius-md); border: 1px solid var(--line);
  box-shadow: var(--shadow-soft); background: var(--paper);
}
.main :deep(.el-card__header) { font-weight: 600; color: var(--ink); font-family: var(--display); letter-spacing: .02em; }

/* ============ 移动端折叠（≤900px：侧栏收为顶部横滚菜单条） ============ */
@media (max-width: 900px) {
  .topbar { background: #1b1a15; }
  .page-title { margin-left: 16px; padding-left: 16px; color: var(--paper-warm); border-left-color: rgba(250, 246, 234, .3); }
  .tb-nick { color: var(--paper-warm); }
  .tb-caret { color: rgba(250, 246, 234, .6); }
  .tb-btn { color: var(--paper-warm); border-color: rgba(250, 246, 234, .35); }
  .body-row { flex-direction: column; }
  .aside {
    width: 100%; flex-direction: row; align-items: center;
    overflow-x: auto; overflow-y: hidden; padding: 0 10px 4px; gap: 4px;
    border-right: 0; border-bottom: 1px solid rgba(250, 246, 234, .1);
  }
  .menu-group { display: contents; }
  .group-label { display: none; }
  .menu-item { flex: none; margin-bottom: 0; white-space: nowrap; }
  .menu-item.active::before { top: auto; left: 8px; right: 8px; bottom: 0; width: auto; height: 3px; }
  .aside-foot { display: none; }
  .main { padding: 16px 14px; }
}
@media (max-width: 640px) {
  .page-title { display: none; }
  .main :deep(.el-dialog) { width: calc(100% - 32px) !important; margin-top: 8vh !important; }
}

/* v8 后台 · 仓房账册：深墨侧栏、金线、账册行 */
.aside { background: linear-gradient(180deg, #1c241e, #141a17 70%); }
.aside .group-label { color: rgba(227,200,148,.72); letter-spacing: .3em; }
.aside .menu-item { color: rgba(250,246,234,.82); min-height: 44px; border-left: 3px solid transparent; transition: background-color .3s ease, color .3s ease, border-color .3s ease, transform .3s var(--ease-page); }
.aside .menu-item:hover { background: rgba(250,246,234,.07); color: #fdfaf1; transform: translateX(3px); }
.aside .menu-item.active { background: linear-gradient(90deg, rgba(166,51,31,.32), rgba(166,51,31,.06)); border-left-color: var(--cinnabar); color: #fff7e8; }
.aside-foot { color: rgba(250,246,234,.55); }
.topbar { border-bottom: 2px solid var(--ink); box-shadow: 0 1px 0 rgba(143,106,44,.5); }
/* 后台无页内级联入场：列表/表格即时呈现 */
.main > * { animation: none; }
@media (prefers-reduced-motion: reduce) { .aside .menu-item { transition: none; } .aside .menu-item:hover { transform: none; } .main > * { animation: none; } }
</style>
