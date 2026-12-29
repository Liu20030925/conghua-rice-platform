<template>
  <!-- 书眉：功能页统一的紧凑页头。
       一行书眉（kicker + 印章）、一行主标题（标题 + 说明 + 工具位），
       需要时再加一行 10.5px 的注脚（管理员巡检 / 题库范围等）。
       合计约 64px，比原来的大标题横幅省下 80–120px，正文因此能进首屏。 -->
  <header class="pb" :class="[`pb-${tone}`, { 'pb-flush': flush }]">
    <div class="pb-head">
      <span class="pb-kicker mono">{{ kicker }}</span>
      <span class="pb-rule" aria-hidden="true"></span>
      <span v-if="mark" class="pb-mark font-display" aria-hidden="true">{{ mark }}</span>
    </div>
    <div class="pb-row">
      <h1 class="pb-title font-display">{{ title }}</h1>
      <p v-if="$slots.desc" class="pb-desc"><slot name="desc" /></p>
      <div v-if="$slots.tools" class="pb-tools"><slot name="tools" /></div>
    </div>
    <p v-if="note || $slots.note" class="pb-note"><i aria-hidden="true"></i><span><slot name="note">{{ note }}</slot></span></p>
  </header>
</template>

<script setup>
defineProps({
  kicker: { type: String, default: '' },
  title: { type: String, required: true },
  /* 页签小印：单字，26px，压在书眉右端 */
  mark: { type: String, default: '' },
  /* paper：纸面（默认）｜ink：深墨底（用于需要压场的一页） */
  tone: { type: String, default: 'paper' },
  /* 与上方元素贴紧时去掉上边距 */
  flush: { type: Boolean, default: false },
  /* 注脚纯文本（题库范围 / 管理员提示）；传空串则不占位 */
  note: { type: String, default: '' }
})
</script>

<style scoped>
.pb {
  position: relative;
  padding: 7px 46px 0 0;
  margin-bottom: 14px;
  border-top: 2px solid var(--ink);
}
.pb-flush { margin-top: 0; }

/* 书眉行：小字 + 虚线 + 页签 */
.pb-head { display: flex; align-items: center; gap: 12px; height: 15px; }
.pb-kicker {
  flex: none;
  color: var(--gold-ink);
  font-size: 9.5px; letter-spacing: .26em; text-transform: uppercase;
  white-space: nowrap;
}
.pb-rule {
  flex: 1; height: 1px; min-width: 18px;
  background: repeating-linear-gradient(90deg, var(--line-strong) 0 3px, transparent 3px 8px);
  opacity: .8;
}
.pb-mark {
  position: absolute; right: 0; top: 9px;
  width: 30px; height: 30px;
  display: grid; place-items: center;
  font-size: 16px; line-height: 1;
  color: var(--cinnabar, #9c2c15);
  border: 1.5px solid currentColor; border-radius: 4px;
  background: rgba(156, 44, 21, .05);
  transform: rotate(3deg);
  letter-spacing: 0;
}

/* 主行：标题 + 说明 + 工具 */
.pb-row { display: flex; align-items: center; gap: 6px 26px; flex-wrap: wrap; margin-top: 4px; }
.pb-title {
  flex: none;
  margin: 0; font-weight: 400;
  font-size: clamp(22px, 2.1vw, 28px); line-height: 1.22;
  letter-spacing: .03em; color: var(--ink-strong, var(--ink));
}
.pb-desc {
  flex: 1 1 220px; min-width: 0;
  margin: 0; padding-top: 3px;
  color: var(--muted);
  font-size: 12.5px; line-height: 1.6;
}
.pb-tools { margin-left: auto; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }

/* 注脚：管理员巡检 / 题库范围 / 图例，不上色块，只有一点朱砂 */
.pb-note {
  display: flex; align-items: flex-start; gap: 8px;
  margin: 7px 0 0;
  color: var(--muted);
  font-size: 10.5px; line-height: 1.65; letter-spacing: .02em;
}
.pb-note i {
  flex: none; width: 5px; height: 5px; margin-top: 6px;
  background: var(--cinnabar, #9c2c15);
  transform: rotate(45deg);
}

/* 深墨底：需要压场的一页（如稻米百科） */
.pb-ink {
  border-top: 0;
  padding: 11px 52px 12px 16px;
  background:
    radial-gradient(34rem 14rem at 88% 130%, rgba(250, 246, 234, .12), transparent 66%),
    linear-gradient(158deg, #24221a, #17160f 76%);
  border-radius: 2px;
  --ink: #f2ecdd;
  --ink-strong: #fffdf7;
  --muted: rgba(250, 246, 234, .72);
  --gold-ink: #e3c894;
  --line-strong: rgba(250, 246, 234, .34);
  box-shadow: 0 18px 40px -30px rgba(23, 22, 16, .9);
}
.pb-ink .pb-mark {
  width: 32px; height: 32px; font-size: 17px;
  color: #f6e9dc;
  border-color: rgba(246, 233, 220, .62);
  border-width: 1.5px;
  background: rgba(250, 246, 234, .07);
  top: 12px;
}
.pb-ink .pb-title { color: #fffdf7; }

@media (max-width: 900px) {
  .pb { padding-right: 0; }
  .pb-mark { position: static; width: 24px; height: 24px; font-size: 13px; margin-left: auto; }
  .pb-head { height: auto; }
  .pb-desc { flex: 1 1 100%; }
  /* 工具位独占一行，页面里的搜索框就能铺满，不再被挤在标题旁边 */
  .pb-tools { margin-left: 0; width: 100%; }
  .pb-ink { padding: 10px 13px; }
  .pb-ink .pb-title { font-size: 24px; }
}
</style>
