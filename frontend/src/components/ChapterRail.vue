<template>
  <!-- 卷标：贴在左侧页边的一枚竖排签，标明这一页在长卷里的位置。
       固定定位、不占版面，窄屏自动收起，避免和正文抢地方 -->
  <div class="chapter-rail" aria-hidden="true">
    <span class="cr-no mono">{{ no }}</span>
    <span class="cr-title">{{ title }}</span>
    <span class="cr-rule"></span>
  </div>
</template>

<script setup>
defineProps({
  /* 卷次，如 02 */
  no: { type: String, default: '01' },
  /* 卷名，如「识田 · 田野档案」 */
  title: { type: String, default: '' }
})
</script>

<style scoped>
.chapter-rail {
  position: fixed;
  left: clamp(10px, 1.6vw, 22px);
  top: 24vh;
  z-index: 3;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  pointer-events: none;
  color: var(--st-mut, var(--muted));
  mix-blend-mode: normal;
}
.cr-no {
  color: var(--st-b, var(--gold-ink));
  font-size: 10px;
  letter-spacing: .18em;
  opacity: .95;
}
.cr-title {
  writing-mode: vertical-rl;
  text-orientation: upright;
  font-family: var(--serif);
  font-size: 12.5px;
  letter-spacing: .22em;
  text-indent: .22em;
  opacity: .78;
}
.cr-rule {
  width: 1px;
  height: 34px;
  background: currentColor;
  opacity: .28;
}
@media (max-width: 1280px) {
  .chapter-rail { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .chapter-rail { transition: none; }
}
</style>
