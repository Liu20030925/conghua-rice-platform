<template>
  <div class="notfound">
    <div class="ink-mark" aria-hidden="true">404</div>
    <h1 class="font-display">这一页还没有长出稻子</h1>
    <p>链接可能已失效，或地址输入有误。</p>
    <div class="actions">
      <router-link to="/" class="ink-btn">回到首页</router-link>
      <router-link to="/articles" class="ghost-btn">浏览科普文章</router-link>
    </div>
  </div>
</template>

<script setup>
</script>

<style scoped>
.notfound {
  min-height: 70vh; display: flex; flex-direction: column;
  align-items: center; justify-content: center; gap: 12px;
  padding: 48px 20px; text-align: center;
}
.ink-mark {
  font-family: var(--mono); font-size: 92px; line-height: 1;
  color: transparent; -webkit-text-stroke: 1px var(--gold-ink);
  opacity: .55; letter-spacing: .08em;
  /* 本页签名动效：240ms 轻落印，结束后保持静止。 */
  animation: nf-ink 240ms var(--ease-out) both;
}
@keyframes nf-ink {
  0% { opacity: 0; transform: translateY(4px) scale(.98); }
  100% { opacity: .55; transform: none; }
}
h1 { font-size: 24px; color: var(--ink-strong); font-weight: 400; }
p { color: var(--muted); font-family: var(--serif); }
.actions { display: flex; gap: 14px; margin-top: 12px; flex-wrap: wrap; justify-content: center; }
.ink-btn {
  padding: 10px 22px; border: 1px solid var(--ink); color: var(--ink);
  border-radius: 2px; font-size: 14px; transition: background-color var(--dur-hover), border-color var(--dur-hover), color var(--dur-hover);
}
.ink-btn:hover { background: var(--ink); color: var(--paper); }
.ghost-btn {
  padding: 10px 22px; border: 1px solid var(--line-strong); color: var(--muted);
  border-radius: 2px; font-size: 14px; transition: background-color var(--dur-hover), border-color var(--dur-hover), color var(--dur-hover);
}
.ghost-btn:hover { border-color: var(--ink); color: var(--ink); }
</style>
