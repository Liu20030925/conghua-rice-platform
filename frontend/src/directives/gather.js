// v-gather · 轻量入场
// 保留既有指令名和 dir / fx / delay 参数，但统一收敛为 transform + opacity。
// 不再创建粒子、墨晕或全屏临时层；减少动态效果时直接呈现终态。
const directions = ['up', 'down', 'left', 'right']
const offsets = {
  up: [0, 6],
  down: [0, -6],
  left: [-6, 0],
  right: [6, 0]
}

let observer = null
const motionQuery = window.matchMedia('(prefers-reduced-motion: reduce)')

function getObserver() {
  if (observer) return observer
  observer = new IntersectionObserver((entries) => {
    for (const entry of entries) {
      if (!entry.isIntersecting) continue
      reveal(entry.target)
      observer.unobserve(entry.target)
    }
  }, { threshold: 0.05, rootMargin: '0px 0px -4% 0px' })
  return observer
}

function reveal(el) {
  if (!el?.isConnected || el.classList.contains('gathered')) return
  clearTimeout(el.__gatherTimer)
  clearTimeout(el.__gatherFallback)
  if (motionQuery.matches) {
    el.classList.add('gathered')
    el.style.transition = 'none'
    return
  }

  const delay = Math.min(80, Math.max(0, Number(el.__gatherOpts?.delay) || 0))
  el.__gatherTimer = window.setTimeout(() => {
    if (el.isConnected) el.classList.add('gathered')
  }, delay)
}

export const vGather = {
  mounted(el, binding) {
    const opts = typeof binding.value === 'string'
      ? { dir: binding.value }
      : (binding.value || {})
    const dir = directions.includes(opts.dir) ? opts.dir : 'up'
    const [x, y] = offsets[dir]

    el.__gatherOpts = opts
    el.classList.add('gath')
    el.dataset.dir = dir
    el.style.setProperty('--gather-x', `${x}px`)
    el.style.setProperty('--gather-y', `${y}px`)

    if (motionQuery.matches || !('IntersectionObserver' in window)) {
      el.classList.add('gathered')
      return
    }

    getObserver().observe(el)
    // 数据回填或字体加载造成布局变化时，首屏元素也必须有确定终态。
    el.__gatherFallback = window.setTimeout(() => {
      if (!el.isConnected || el.classList.contains('gathered')) return
      const rect = el.getBoundingClientRect()
      if (rect.top < window.innerHeight && rect.bottom > 0) reveal(el)
    }, 400)
  },
  unmounted(el) {
    observer?.unobserve(el)
    clearTimeout(el.__gatherTimer)
    clearTimeout(el.__gatherFallback)
    el.__gatherOpts = null
  }
}
