import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { ElLoading } from 'element-plus/es/components/loading/index'
import 'element-plus/dist/index.css'
import './style.css'
import './styles/stage.css'
import './styles/longscroll.css'
import App from './App.vue'
import router from './router'
import { vReveal } from './directives/reveal'
import { vGather } from './directives/gather'
import { installInkEffects } from './directives/ink'
import { vFit } from './directives/fit'
import { vTilt } from './directives/tilt'

const app = createApp(App)
app.use(createPinia())
app.use(router)
// 组件按需引入后不再整体 app.use(ElementPlus)，只需补注册模板指令 v-loading
app.directive('loading', ElLoading.directive)
app.directive('reveal', vReveal)
app.directive('gather', vGather)
app.directive('fit', vFit)
app.directive('tilt', vTilt)
app.mount('#app')
installInkEffects()

/* 图片淡入：懒加载图片加载完成后淡入，避免进功能页时元素不完整、突兀跳变 */
const markImgReady = (img) => {
  if (!img || img.dataset.imgIn) return
  img.dataset.imgIn = '1'
  img.classList.add('img-in')
}
document.addEventListener('load', (e) => { if (e.target instanceof HTMLImageElement) markImgReady(e.target) }, true)
document.addEventListener('error', (e) => { if (e.target instanceof HTMLImageElement) markImgReady(e.target) }, true)
/* 兜底：1s 后已加载完成的（缓存命中）也淡入，避免永远空白 */
setTimeout(() => {
  document.querySelectorAll('img').forEach((img) => { if (img.complete) markImgReady(img) })
}, 1000)

// PWA：生产环境注册离线缓存；开发环境主动注销，避免旧缓存干扰热更新
if ('serviceWorker' in navigator) {
  if (import.meta.env.PROD) {
    const register = () => navigator.serviceWorker.register('/sw.js').catch(() => { /* 注册失败不影响主流程 */ })
    if (document.readyState === 'complete') register()
    else window.addEventListener('load', register, { once: true })
  } else {
    navigator.serviceWorker.getRegistrations()
      .then((list) => list.forEach((r) => r.unregister()))
      .catch(() => {})
  }
}
