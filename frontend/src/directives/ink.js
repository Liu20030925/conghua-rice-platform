// 墨迹交互：点击落墨 + 按压微陷 + 输入晕墨
// 由 installInkEffects() 全局挂载，无需逐页改造；
// 另导出 ink 指令，供需要自定义墨晕的元素使用。
const INTERACTIVE = [
  'button',
  'a',
  '[role="button"]',
  '.el-button',
  '.ink-btn',
  '.seal-btn',
  '.el-switch',
  '.el-checkbox',
  '.el-radio',
  'label.chip',
  '.chip',
  '.el-pagination button',
  'input',
  'textarea',
  'select'
].join(', ')

let installed = false

function isDark(el) {
  let node = el
  let depth = 0
  while (node && depth < 6) {
    const bg = getComputedStyle(node).backgroundColor
    const m = bg.match(/rgba?\(([\d.]+),\s*([\d.]+),\s*([\d.]+)(?:,\s*([\d.]+))?\)/)
    if (m) {
      const a = m[4] === undefined ? 1 : +m[4]
      if (a > .4) {
        return ((+m[1]) * .299 + (+m[2]) * .587 + (+m[3]) * .114) < 118
      }
    }
    node = node.parentElement
    depth++
  }
  return false
}

function dropInk(x, y, dark) {
  const ripple = document.createElement('span')
  ripple.className = dark ? 'ink-ripple light' : 'ink-ripple'
  ripple.style.left = `${x}px`
  ripple.style.top = `${y}px`
  document.body.appendChild(ripple)
  setTimeout(() => ripple.remove(), 760)
}

function onPointerDown(event) {
  if (event.pointerType === 'mouse' && event.button !== 0) return
  const target = event.target
  if (!(target instanceof Element)) return
  const action = target.closest(INTERACTIVE)
  if (!action) return
  if (action.disabled || action.getAttribute('aria-disabled') === 'true') return

  dropInk(event.clientX, event.clientY, isDark(action))

  // 纸面微陷：只给按钮，避免影响输入框与链接
  if (action.matches('button, .el-button, .ink-btn, .seal-btn')) {
    action.classList.remove('press-ink')
    // 强制重排，保证连点也能重播
    void action.offsetWidth
    action.classList.add('press-ink')
    setTimeout(() => action.classList.remove('press-ink'), 340)
  }
}

function onFocusIn(event) {
  const el = event.target
  if (!(el instanceof Element)) return
  const wrapper = el.closest('.el-input__wrapper')
  if (wrapper) wrapper.classList.add('is-inking')
}

function onFocusOut(event) {
  const el = event.target
  if (!(el instanceof Element)) return
  const wrapper = el.closest('.el-input__wrapper')
  if (wrapper) wrapper.classList.remove('is-inking')
}

export function installInkEffects() {
  if (installed || typeof window === 'undefined') return
  installed = true
  window.addEventListener('pointerdown', onPointerDown, { passive: true })
  document.addEventListener('focusin', onFocusIn, true)
  document.addEventListener('focusout', onFocusOut, true)
}

