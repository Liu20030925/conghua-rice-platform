import { createRouter, createWebHistory } from 'vue-router'
import { begin, settle } from '../utils/pageGate'

/* meta.curtain 是换页幕布上显示的卷次与卷名，跟左侧卷标同一套编号 */
const routes = [
  // 登录与注册是同一本册子的正反两面：同一个组件，翻页切换，背景不重建
  { path: '/login', component: () => import('../views/Auth.vue'), meta: { curtain: { no: '00', label: '入卷 · 登录', seal: '入', motion: 'none' } } },
  { path: '/register', component: () => import('../views/Auth.vue'), meta: { curtain: { no: '00', label: '入卷 · 注册', seal: '入', motion: 'none' } } },
  { path: '/share/:token', component: () => import('../views/ShareCard.vue'), meta: { curtain: { no: '00', label: '分享 · 签牌', seal: '签', motion: 'fade' } } },
  {
    path: '/',
    component: () => import('../layout/ConsumerLayout.vue'),
    children: [
      { path: '', component: () => import('../views/Home.vue'), meta: { curtain: { no: '00', label: '卷首 · 稻光计划', seal: '卷', motion: 'scroll' } } },
      { path: 'articles', component: () => import('../views/Articles.vue'), meta: { curtain: { no: '01', label: '识田 · 田野档案', seal: '识', motion: 'turn' } } },
      { path: 'article/:id', component: () => import('../views/ArticleDetail.vue'), meta: { curtain: { no: '01', label: '识田 · 读档', seal: '识', motion: 'turn' } } },
      { path: 'search', component: () => import('../views/Search.vue'), meta: { curtain: { no: '02', label: '检索 · 全卷', seal: '检', motion: 'scan' } } },
      { path: 'graph', component: () => import('../views/KnowledgeGraph.vue'), meta: { curtain: { no: '02', label: '检索 · 知识星图', seal: '检', motion: 'scan' } } },
      { path: 'map', component: () => import('../views/Map.vue'), meta: { curtain: { no: '02', label: '检索 · 产地地图', seal: '检', motion: 'scan' } } },
      { path: 'quiz', component: () => import('../views/Quiz.vue'), meta: { requiresAuth: true, curtain: { no: '03', label: '试田 · 答题闯关', seal: '试', motion: 'flip' } } },
      { path: 'adaptive', component: () => import('../views/Adaptive.vue'), meta: { requiresAuth: true, curtain: { no: '03', label: '试田 · 智能定档', seal: '试', motion: 'flip' } } },
      { path: 'mistakes', component: () => import('../views/Mistakes.vue'), meta: { requiresAuth: true, curtain: { no: '03', label: '试田 · 错题本', seal: '订', motion: 'flip' } } },
      { path: 'qa', component: () => import('../views/Qa.vue'), meta: { requiresAuth: true, curtain: { no: '04', label: '问田 · 智能问答', seal: '问', motion: 'ripple' } } },
      { path: 'contribute', component: () => import('../views/Contribute.vue'), meta: { requiresAuth: true, curtain: { no: '05', label: '记田 · 稻香投稿', seal: '记', motion: 'wipe' } } },
      { path: 'personal', component: () => import('../views/Personal.vue'), meta: { requiresAuth: true, curtain: { no: '06', label: '归仓 · 个人主页', seal: '归', motion: 'lift' } } }
    ]
  },
  {
    path: '/admin',
    component: () => import('../layout/AdminLayout.vue'),
    meta: { requiresAuth: true, requiresAdmin: true, curtain: { no: '管', label: '后台 · 管理台', seal: '管', motion: 'fade' } },
    children: [
      { path: '', component: () => import('../views/admin/Dashboard.vue') },
      { path: 'screen', component: () => import('../views/admin/Screen.vue') },
      { path: 'qa-gaps', component: () => import('../views/admin/QaGaps.vue') },
      { path: 'article', component: () => import('../views/admin/ArticleManage.vue') },
      { path: 'category', component: () => import('../views/admin/CategoryManage.vue') },
      { path: 'comment', component: () => import('../views/admin/CommentAudit.vue') },
      { path: 'submission', component: () => import('../views/admin/SubmissionReview.vue') },
      { path: 'base', component: () => import('../views/admin/BaseManage.vue') },
      { path: 'question', component: () => import('../views/admin/QuestionManage.vue') },
      { path: 'kb', component: () => import('../views/admin/KbManage.vue') },
      { path: 'ai', component: () => import('../views/admin/AiGenerate.vue') },
      { path: 'safety', component: () => import('../views/admin/SafetyManage.vue') },
      { path: 'user', component: () => import('../views/admin/UserManage.vue') },
      { path: 'share', component: () => import('../views/admin/ShareCardManage.vue') }
    ]
  },
  // 兜底 404：避免访问不存在路径时渲染空白布局
  { path: '/:pathMatch(.*)*', component: () => import('../views/NotFound.vue'), meta: { curtain: { no: '00', label: '未寻得', seal: '空', motion: 'fade' } } }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  // 切换页面时回到顶部；浏览器前进/后退保留原位置
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    return { top: 0, behavior: 'auto' }
  }
})

router.beforeEach((to, from) => {
  const token = localStorage.getItem('token')
  const user = JSON.parse(localStorage.getItem('user') || 'null')
  // 带上回跳地址，登录后能回到被打断的页面
  if (to.meta.requiresAuth && !token) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.meta.requiresAdmin && (!user || user.userType !== 1)) return '/'

  /* 只有真正换页才合幕布：同一路由上的 query/hash 变化（筛选、翻页、锚点）不该闪一下。
     from.matched 为空是首次进入，也要盖住，避免看到首屏半成品。 */
  const curtain = to.meta.curtain
  const skip = curtain && curtain.motion === 'none'
  const first = from.matched.length === 0
  if (!skip && (first || to.path !== from.path)) begin(curtain)
  return true
})

router.afterEach(() => {
  settle()
})

export default router
