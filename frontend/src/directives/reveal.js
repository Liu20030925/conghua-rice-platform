/* 全局滚动入场指令 v-reveal
 * 用法：v-reveal 或 v-reveal="延迟档位(0,1,2...)"，每档 90ms
 * 依赖全局 style.css 中的 .rv / .rv-in 类
 */
let io = null

function getObserver() {
  if (!io) {
    io = new IntersectionObserver((entries) => {
      for (const e of entries) {
        if (e.isIntersecting) {
          e.target.classList.add('rv-in')
          io.unobserve(e.target)
        }
      }
    }, { threshold: 0.12 })
  }
  return io
}

export const vReveal = {
  mounted(el, binding) {
    el.classList.add('rv')
    el.style.transitionDelay = `${Math.min((binding.value || 0) * 20, 60)}ms`
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches || !('IntersectionObserver' in window)) {
      el.classList.add('rv-in')
      return
    }
    getObserver().observe(el)
    // 首屏布局未稳时也必须在短时间内进入可见终态。
    setTimeout(() => {
      if (!el.classList.contains('rv-in') && el.isConnected) {
        const r = el.getBoundingClientRect()
        if (r.top < window.innerHeight && r.bottom > 0) el.classList.add('rv-in')
      }
    }, 400)
  },
  unmounted(el) {
    io?.unobserve(el)
  }
}
