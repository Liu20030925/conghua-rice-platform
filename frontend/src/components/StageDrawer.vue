<template>
  <!-- 功能页的覆盖式侧栏：从右滑入，比详情卡宽，压在页面上而不挤压页面。
       挂到 body 上，不困在 content 的层叠上下文里；主题色靠传入的 st-xxx 类拿到同一套变量 -->
  <Teleport to="body">
    <transition name="sd-mask">
      <div v-if="modelValue" class="sd-mask" @click="close"></div>
    </transition>
    <aside class="sd" :class="[theme, { open: modelValue }]" :style="{ width }"
      role="dialog" aria-modal="true" :aria-label="title" :aria-hidden="!modelValue">
      <header class="sd-head">
        <div class="sd-ht">
          <span class="sd-kicker mono">{{ kicker }}</span>
          <h2 class="font-display">{{ title }}</h2>
        </div>
        <button class="sd-close" type="button" aria-label="关闭侧栏" @click="close">✕</button>
      </header>
      <div class="sd-body">
        <slot />
      </div>
      <p v-if="$slots.foot" class="sd-foot mono"><slot name="foot" /></p>
    </aside>

    <!-- 右沿拉手：侧栏关着时贴在屏幕右沿 -->
    <transition name="sd-handle">
      <button v-if="handle && !modelValue" class="st-open" :class="theme" type="button"
        :aria-label="'打开' + title" @click="open">
        <i aria-hidden="true">‹</i><em>{{ handle }}</em>
      </button>
    </transition>
  </Teleport>
</template>

<script setup>
import { onBeforeUnmount, onMounted, watch } from 'vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, required: true },
  kicker: { type: String, default: 'MORE · 更多' },
  /* 主题类，如 'st-archive'，与页面根节点一致 */
  theme: { type: String, default: '' },
  width: { type: String, default: 'min(580px, 92vw)' },
  /* 右沿拉手文字；空串则不渲染拉手，由页面自己放按钮 */
  handle: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue'])

const open = () => emit('update:modelValue', true)
const close = () => emit('update:modelValue', false)

const onKey = (e) => { if (e.key === 'Escape' && props.modelValue) close() }
/* 开着时锁页面滚动，关掉/卸载时还原 */
let prevOverflow = ''
watch(() => props.modelValue, (v) => {
  if (v) { prevOverflow = document.body.style.overflow; document.body.style.overflow = 'hidden' }
  else document.body.style.overflow = prevOverflow
})
onMounted(() => window.addEventListener('keydown', onKey))
onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKey)
  document.body.style.overflow = prevOverflow
})
</script>

<style scoped>
.sd-mask {
  position: fixed; inset: 0; z-index: 310;
  background: rgba(2, 6, 10, .42);
}
.sd {
  position: fixed; top: 0; right: 0; bottom: 0; z-index: 311;
  display: flex; flex-direction: column;
  padding: 18px 20px 14px;
  background: linear-gradient(180deg, var(--st-card-2, rgba(14, 26, 38, .98)), rgba(4, 9, 14, .99));
  border-left: 1px solid var(--st-line-2, rgba(143, 214, 255, .3));
  box-shadow: -30px 0 60px -30px #000;
  color: var(--st-ink, #eef6fb);
  transform: translateX(104%);
  visibility: hidden;
  transition: transform var(--dur-block, 220ms) var(--ease-out), visibility 0s linear var(--dur-block, 220ms);
}
.sd.open { transform: none; visibility: visible; transition: transform var(--dur-block, 220ms) var(--ease-out); }

.sd-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; padding-bottom: 12px; border-bottom: 1px solid var(--st-line, rgba(143, 214, 255, .16)); }
.sd-kicker { color: var(--st-b, #ffcf8a); font-size: 8.5px; letter-spacing: .22em; }
.sd-ht h2 { margin: 4px 0 0; font-weight: 400; font-size: 20px; letter-spacing: .04em; color: var(--st-ink, #eef6fb); }
.sd-close {
  width: 28px; height: 28px; flex: none;
  border: 1px solid var(--st-line-2, rgba(143, 214, 255, .3)); border-radius: 2px;
  background: transparent; color: var(--st-ink-2, rgba(238, 246, 251, .8));
  font-size: 11px; cursor: pointer;
}
.sd-close:hover { border-color: var(--st-a, #8fd6ff); color: #fff; background: rgba(255, 255, 255, .06); transform: translateY(-1px); }

.sd-body { flex: 1 1 auto; min-height: 0; overflow-y: auto; scrollbar-width: thin; }
/* 开侧栏时最多四段轻量入场，整批在 300ms 内结束。 */
.sd.open .sd-body > * { animation: sd-in var(--dur-block, 220ms) var(--ease-out) both; }
.sd.open .sd-body > *:nth-child(2) { animation-delay: 20ms; }
.sd.open .sd-body > *:nth-child(3) { animation-delay: 40ms; }
.sd.open .sd-body > *:nth-child(4) { animation-delay: 60ms; }
.sd.open .sd-body > *:nth-child(n + 5) { animation-delay: 80ms; }
@keyframes sd-in { from { opacity: 0; transform: translateY(-6px); } to { opacity: 1; transform: none; } }

.sd-foot { margin: 12px 0 0; padding-top: 10px; border-top: 1px dashed var(--st-line, rgba(143, 214, 255, .14)); color: var(--st-mut, rgba(206, 226, 238, .5)); font-size: 8.5px; letter-spacing: .14em; }

.sd-mask-enter-active, .sd-mask-leave-active { transition: opacity .22s ease; }
.sd-mask-enter-from, .sd-mask-leave-to { opacity: 0; }
.sd-handle-enter-active, .sd-handle-leave-active { transition: opacity .22s ease, transform .22s ease; }
.sd-handle-enter-from, .sd-handle-leave-to { opacity: 0; transform: translateY(-50%) translateX(10px); }

/* 宣纸功能页的抽屉沿用首页纸本，而不是另一套深色玻璃。 */
.sd.paper-drawer {
  /* 纸色在这里显式给回一套：侧栏挂在 body 上，若任何祖先带了 stage 主题，
     深色语义变量会漏进来，变成深底配墨字（整块文字看不清） */
  --bg: #f4eee0;
  --paper: #faf6ea;
  --paper-warm: #fdfaf1;
  --paper-deep: #ebe2cd;
  --ink: #211f19;
  --ink-2: #2a261f;
  --ink-3: #3c362a;
  --muted: #443e30;
  --line: rgba(33, 31, 25, .14);
  --line-strong: rgba(33, 31, 25, .42);
  --st-bg: var(--bg);
  --st-a: var(--green-deep);
  --st-b: var(--gold-ink);
  --st-ink: var(--ink);
  --st-ink-2: var(--ink-2);
  --st-mut: var(--muted);
  --st-line: var(--line);
  --st-line-2: var(--line-strong);
  --st-card: var(--paper);
  --st-card-2: var(--paper-warm);
  background: linear-gradient(160deg, var(--paper-warm), var(--bg));
  border-left-color: var(--line-strong);
  box-shadow: -30px 0 60px -36px rgba(33, 31, 25, .55);
  color: var(--ink);
}
.sd.paper-drawer .sd-head { border-bottom-color: var(--line); }
.sd.paper-drawer .sd-kicker { color: var(--gold-ink); }
.sd.paper-drawer .sd-ht h2 { color: var(--ink); font-family: var(--callig); font-size: 28px; }
.sd.paper-drawer .sd-close { border-color: var(--line-strong); color: var(--ink); }
.sd.paper-drawer .sd-close:hover { background: var(--ink); border-color: var(--ink); color: var(--paper-warm); }
.sd.paper-drawer .fx-card,
.sd.paper-drawer .el-card {
  --el-card-bg-color: var(--paper);
  --el-card-border-color: var(--line);
  --el-card-text-color: var(--ink);
  background: var(--paper);
  border-color: var(--line);
  color: var(--ink);
  box-shadow: var(--shadow-soft);
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
.sd.paper-drawer .el-card__header { border-bottom-color: var(--line); color: var(--ink); }
.sd.paper-drawer .el-tag { --el-tag-bg-color: var(--green-soft); --el-tag-border-color: rgba(91, 115, 83, .28); --el-tag-text-color: var(--green-deep); }
.sd.paper-drawer .el-pagination { --el-pagination-text-color: var(--muted); --el-pagination-button-bg-color: var(--paper-warm); }
.sd.paper-drawer .el-pager li { background: var(--paper-warm); color: var(--muted); }
.sd.paper-drawer .el-pager li.is-active { background: var(--green-deep); color: var(--paper-warm); }
.sd.paper-drawer .el-empty__description p { color: var(--muted); }
.sd.paper-drawer .mono { color: var(--muted); }
.st-open.paper-drawer {
  background: var(--paper-warm);
  border-color: var(--line-strong);
  color: var(--cinnabar);
  box-shadow: -10px 10px 30px -20px rgba(33, 31, 25, .4);
}
.st-open.paper-drawer:hover { background: var(--ink); color: var(--paper-warm); }

@media (max-width: 980px) {
  .sd { padding: 14px 14px 12px; }
}
@media (prefers-reduced-motion: reduce) {
  .sd, .sd.open .sd-body > * { transition: none; animation: none; }
}
</style>
