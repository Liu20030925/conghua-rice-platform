// v-fit：桌面端把功能页控制在视口内；窄屏与触屏恢复自然排版，绝不缩小正文。
// 约束由 .page-container 提供。超出视口高度时页面自然滚动，局部滚动交给 data-fit-cap 区域。
export const vFit = {
  mounted(el) {
    let frame = 0
    let resizeObserver = null
    const narrow = window.matchMedia('(max-width: 900px)')
    const coarse = window.matchMedia('(pointer: coarse)')

    const reset = () => {
      el.style.setProperty('--fit-scale', '1')
      el.style.transform = ''
      el.style.height = ''
      el.style.minHeight = ''
      el.style.overflow = ''
      el.style.paddingBottom = ''
      el.style.marginBottom = ''
    }

    const measure = () => {
      frame = 0
      reset()
      if (narrow.matches || coarse.matches) {
        el.style.minHeight = 'calc(100vh - var(--nav-h, 56px))'
        return
      }

      const natural = el.scrollHeight
      const available = Math.max(window.innerHeight - 56 - 24, 320)
      if (natural <= available) {
        el.style.minHeight = `${available}px`
      } else {
        // 桌面内容略高时最多缩到 94%；再高就保持原字号并滚动。
        const scale = natural < available / 0.94
          ? Math.max(0.94, available / natural)
          : 1
        if (scale < 1) {
          el.style.setProperty('--fit-scale', scale.toFixed(3))
          el.style.transform = `scale(${scale})`
          el.style.transformOrigin = 'top center'
          el.style.marginBottom = `${-Math.round(natural * (1 - scale))}px`
        }
      }

      el.querySelectorAll('[data-fit-cap]').forEach((node) => {
        const cap = Number(node.dataset.fitCap)
        if (cap > 0) node.style.maxHeight = `${cap}px`
      })
    }

    const schedule = () => {
      if (frame) return
      frame = requestAnimationFrame(measure)
    }

    if ('ResizeObserver' in window) {
      resizeObserver = new ResizeObserver(schedule)
      resizeObserver.observe(el)
    }
    window.addEventListener('resize', schedule, { passive: true })
    narrow.addEventListener?.('change', schedule)
    coarse.addEventListener?.('change', schedule)
    schedule()

    el.__fitCleanup = () => {
      cancelAnimationFrame(frame)
      resizeObserver?.disconnect()
      window.removeEventListener('resize', schedule)
      narrow.removeEventListener?.('change', schedule)
      coarse.removeEventListener?.('change', schedule)
      reset()
    }
  },
  unmounted(el) {
    el.__fitCleanup?.()
    delete el.__fitCleanup
  }
}
