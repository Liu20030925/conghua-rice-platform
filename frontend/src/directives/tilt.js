/* 全局 3D 倾斜指令 v-tilt
 * 用法：v-tilt / v-tilt="7"（最大倾斜角）/ v-tilt="{ max: 6, base: -0.9, lift: 6 }"
 *   max  最大倾斜角（deg），默认 6
 *   base 元素原有的静态旋转（deg，如 sh-tilt-a 的 -0.9），倾斜时保留不丢
 *   lift 悬停时上浮距离（px），默认 4
 * 指针位置驱动 rotateX/rotateY + 一层跟随指针的暖光（.tilt-glare），
 * 子元素加 data-depth 并设 --depth（如 style="--depth:28px"）即可浮出纸面一层。
 * 减少动态 / 粗指针（触屏）时完全不挂监听，保持静态终态。
 * 变换写在行内样式上，盖过卡片原有的 hover translateY，避免两套 transform 打架；
 * 指针离开后平滑回正并清掉行内样式，把元素还给 CSS。
 */
const reduced = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches
const finePointer = () => window.matchMedia('(pointer: fine)').matches

export const vTilt = {
  mounted(el, binding) {
    if (reduced() || !finePointer()) return
    const opt = typeof binding.value === 'number' ? { max: binding.value } : (binding.value || {})
    const max = opt.max ?? 6
    const base = opt.base ?? 0
    const lift = opt.lift ?? 4

    el.classList.add('tilt3d')
    const glare = document.createElement('span')
    glare.className = 'tilt-glare'
    glare.setAttribute('aria-hidden', 'true')
    el.appendChild(glare)

    let raf = 0
    let active = false
    let tx = 0, ty = 0, ton = 0 // 目标 rotateX / rotateY / 悬停强度 0..1
    let cx = 0, cy = 0, con = 0 // 当前值，逐帧向目标靠拢（阻尼感）

    const apply = () => {
      el.style.transform =
        `perspective(1150px) rotateX(${cx.toFixed(3)}deg) rotateY(${cy.toFixed(3)}deg)` +
        ` rotate(${base}deg) translateY(${(-lift * con).toFixed(2)}px)`
      el.style.setProperty('--tilt-on', con.toFixed(3))
    }
    const tick = () => {
      raf = 0
      cx += (tx - cx) * 0.14
      cy += (ty - cy) * 0.14
      con += (ton - con) * 0.14
      apply()
      const settled = Math.abs(tx - cx) < 0.01 && Math.abs(ty - cy) < 0.01 && Math.abs(ton - con) < 0.01
      if (!settled) { raf = requestAnimationFrame(tick); return }
      if (!active) {
        // 回正完成：清行内样式，元素回到 CSS 的静态/hover 终态
        el.style.transform = ''
        el.style.removeProperty('--tilt-on')
        el.style.removeProperty('--glare-x')
        el.style.removeProperty('--glare-y')
        el.classList.remove('tilt-active')
      }
    }
    const kick = () => { if (!raf) raf = requestAnimationFrame(tick) }

    const onMove = (e) => {
      const r = el.getBoundingClientRect()
      if (!r.width || !r.height) return
      const px = (e.clientX - r.left) / r.width
      const py = (e.clientY - r.top) / r.height
      tx = (0.5 - py) * 2 * max
      ty = (px - 0.5) * 2 * max
      ton = 1
      active = true
      el.classList.add('tilt-active')
      el.style.setProperty('--glare-x', `${(px * 100).toFixed(1)}%`)
      el.style.setProperty('--glare-y', `${(py * 100).toFixed(1)}%`)
      kick()
    }
    const onLeave = () => {
      tx = 0; ty = 0; ton = 0
      active = false
      kick()
    }

    el.addEventListener('pointermove', onMove, { passive: true })
    el.addEventListener('pointerleave', onLeave, { passive: true })
    el._tiltCleanup = () => {
      cancelAnimationFrame(raf)
      el.removeEventListener('pointermove', onMove)
      el.removeEventListener('pointerleave', onLeave)
      glare.remove()
    }
  },
  unmounted(el) {
    el._tiltCleanup?.()
    delete el._tiltCleanup
  }
}
