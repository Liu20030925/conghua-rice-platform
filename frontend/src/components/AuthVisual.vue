<template>
  <!-- 登录 / 注册左侧：稻田长卷照片 + 大字题名。
       照片做缓慢 ken-burns 缩放，底部墨色渐层保证题字可读；纯装饰层。 -->
  <aside class="auth-visual">
    <figure class="v-photo">
      <img src="/images/banner-dawn.jpg" alt="晨雾中的从化稻田" draggable="false" />
    </figure>
    <div class="v-scrim" aria-hidden="true"></div>
    <span class="v-side mono" aria-hidden="true">稻作千年 · 一季一候</span>

    <div class="v-type">
      <span class="v-kicker mono">CONGHUA RICE · KNOWLEDGE ARCHIVE</span>
      <h1 class="v-title font-callig">从化香米</h1>
      <p class="v-sub">知识科普平台</p>
      <p class="v-line mono">知农事 / 识好米 / 善其烹</p>
    </div>

    <span class="v-seal font-callig" aria-hidden="true">稻</span>

    <div class="v-foot mono" aria-hidden="true">
      <span>23.4°N · 113.6°E</span>
      <span>北回归线上的稻作</span>
    </div>
  </aside>
</template>

<style scoped>
.auth-visual {
  position: relative;
  overflow: hidden;
  border: 1px solid rgba(255, 214, 152, .22);
  border-radius: 3px;
  background: #0a0f14;
  box-shadow: 0 40px 90px -50px rgba(0, 0, 0, .9);
  min-height: 0;
}
.v-photo {
  position: absolute;
  inset: 0;
  margin: 0;
  overflow: hidden;
}
.v-photo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(.18) sepia(.16) saturate(.92) brightness(.82) contrast(1.05);
  animation: v-ken 22s var(--ease-out) infinite alternate;
  will-change: transform;
}
@keyframes v-ken {
  from { transform: scale(1); }
  to { transform: scale(1.09); }
}
.v-scrim {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    linear-gradient(180deg, rgba(6, 10, 14, .55), transparent 34%, transparent 52%, rgba(6, 10, 14, .9) 100%),
    radial-gradient(90% 70% at 20% 12%, rgba(0, 0, 0, .28), transparent 60%);
}
.v-side {
  position: absolute;
  left: 14px;
  top: 50%;
  transform: translateY(-50%);
  writing-mode: vertical-rl;
  color: rgba(238, 246, 251, .5);
  font-size: 9px;
  letter-spacing: .34em;
}
.v-type {
  position: absolute;
  left: clamp(30px, 4vw, 58px);
  bottom: clamp(30px, 5vh, 54px);
  right: 24px;
  color: #f6f1e6;
}
.v-kicker {
  color: rgba(255, 214, 152, .72);
  font-size: 9px;
  letter-spacing: .28em;
}
.v-title {
  margin: 14px 0 0;
  font-weight: 400;
  font-size: clamp(44px, 5vw, 76px);
  line-height: 1;
  letter-spacing: .12em;
  color: #fff8ec;
  text-shadow: 0 2px 26px rgba(0, 0, 0, .55);
}
.v-sub {
  margin: 16px 0 0;
  font-family: var(--serif);
  font-size: 15px;
  letter-spacing: .3em;
  text-indent: .3em;
  color: rgba(244, 246, 240, .78);
}
.v-line {
  margin: 22px 0 0;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 214, 152, .22);
  color: rgba(238, 246, 251, .5);
  font-size: 10px;
  letter-spacing: .2em;
}
.v-seal {
  position: absolute;
  right: 22px;
  top: 22px;
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border: 1.5px solid #dca58f;
  border-radius: 3px;
  color: #f0c2ad;
  font-size: 22px;
  transform: rotate(4deg);
  box-shadow: inset 0 0 0 1px rgba(6, 10, 14, .6);
}
.v-foot {
  position: absolute;
  right: 22px;
  bottom: 16px;
  display: flex;
  gap: 14px;
  color: rgba(238, 246, 251, .4);
  font-size: 8.5px;
  letter-spacing: .14em;
}
@media (prefers-reduced-motion: reduce) {
  .v-photo img { animation: none; }
}
</style>
