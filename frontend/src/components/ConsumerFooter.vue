<template>
    <!-- 页脚：首页是一整卷落款；内页只留一条窄落款，不必重复首页的阵仗 -->
    <footer v-if="isHome" class="footer footer-home">
      <span class="footer-ridge" aria-hidden="true"></span>
      <div class="footer-inner">
        <div class="footer-lead">
          <div class="lead-text">
            <span class="footer-kicker mono">卷 尾 · 落 款</span>
            <h2 class="font-callig">墨落稻田。</h2>
            <p class="footer-lead-note">一纸山水，一碗新米；写到这里，把笔搁下。</p>
          </div>
          <span class="footer-stamp" aria-hidden="true">从化<br>香米</span>
          <button class="back-top" type="button" aria-label="回到页面顶部" @click="emit('back-top')">↑</button>
        </div>

        <div class="footer-grid">
          <div class="foot-brand">
            <router-link to="/" class="foot-title"><span>稻</span>从化香米</router-link>
            <p>一座持续在线的稻田地面站。<br>记录水土、农时，和一碗饭里的认真。</p>
          </div>
          <div class="foot-col">
            <h3>档案</h3>
            <router-link to="/articles">田野档案</router-link>
            <router-link to="/graph">知识星图</router-link>
            <router-link to="/map">产地地图</router-link>
          </div>
          <div class="foot-col">
            <h3>交互</h3>
            <router-link to="/quiz">答题闯关</router-link>
            <router-link to="/adaptive">自适应练习</router-link>
            <router-link to="/mistakes">错题本</router-link>
            <router-link to="/qa">智能问答</router-link>
            <router-link to="/personal">个人中心</router-link>
          </div>
          <div class="foot-col foot-coordinates">
            <h3>找到我们</h3>
            <span class="mono">23.4°N / 113.6°E</span>
            <span>中国 · 广州 · 从化</span>
            <span class="foot-status"><i aria-hidden="true"></i>粒粒皆有来处</span>
          </div>
        </div>

        <div class="foot-bottom mono">
          <span>© 2026 从化香米知识科普平台</span>
          <span>知农事 · 识好米 · 善其烹</span>
          <span>墨田长卷 · 秋收号</span>
        </div>
      </div>
    </footer>

    <!-- 内页页脚：一条窄落款，只留品牌、几处去处和版权 -->
    <footer v-else class="footer footer-mini">
      <span class="footer-ridge" aria-hidden="true"></span>
      <div class="fm-inner">
        <router-link to="/" class="fm-brand">
          <span class="fm-seal font-callig" aria-hidden="true">稻</span>
          <b class="font-callig">从化香米</b>
        </router-link>
        <nav class="fm-links" aria-label="页脚导航">
          <router-link to="/articles">田野档案</router-link>
          <router-link to="/graph">知识星图</router-link>
          <router-link to="/map">产地地图</router-link>
          <router-link to="/qa">智能问答</router-link>
          <router-link to="/quiz">答题闯关</router-link>
        </nav>
        <div class="fm-right">
          <span class="fm-note mono">知农事 · 识好米 · 善其烹</span>
          <button class="back-top fm-top" type="button" aria-label="回到页面顶部" @click="emit('back-top')">↑</button>
        </div>
      </div>
      <p class="fm-copy mono">© 2026 从化香米知识科普平台 · 墨田长卷 · 秋收号</p>
    </footer>
</template>

<script setup>
defineProps({
  isHome: { type: Boolean, default: false }
})
const emit = defineEmits(['back-top'])
</script>

<style scoped>
/* 页脚是子组件根元素：原布局里压过内容层、首页贴紧内容的两条规则在这里以 :global 保底，
   不依赖父级 scoped 作用域穿透到子组件根节点 */
:global(.consumer > .footer) { z-index: 3; }
:global(.content-home + .footer) { margin-top: 0; }

/* ============ 页脚：浓墨落款 ============ */
.footer {
  position: relative; z-index: 1;
  margin-top: 20px;
  background:
    linear-gradient(180deg, #201e17, #171610 62%, #12110d);
  color: var(--paper-warm);
  border-top: 4px solid rgba(33, 31, 25, .9);
  overflow: hidden;
}
/* ── 内页窄页脚：一条落款，约 96px 高 ── */
.footer-mini { margin-top: 14px; border-top-width: 3px; }
.footer-mini .footer-ridge { height: 10px; }
.fm-inner {
  position: relative;
  display: flex; align-items: center; gap: 18px clamp(20px, 3vw, 44px); flex-wrap: wrap;
  max-width: 1600px; margin: 0 auto;
  padding: 9px clamp(20px, 4.5vw, 76px) 8px;
}
.fm-brand {
  display: inline-flex; align-items: center; gap: 10px;
  min-height: 36px; text-decoration: none;
  color: var(--paper-warm);
}
.fm-seal {
  width: 26px; height: 26px; display: grid; place-items: center;
  border: 1px solid rgba(250, 246, 234, .42); border-radius: 2px;
  color: var(--paper-warm); font-size: 15px; line-height: 1;
}
.fm-brand b { font-weight: 400; font-size: 18px; letter-spacing: .1em; }
.fm-links { display: flex; align-items: center; gap: 2px 20px; flex-wrap: wrap; }
.fm-links a {
  min-height: 32px; display: inline-flex; align-items: center;
  color: rgba(250, 246, 234, .6); font-size: 12.5px; text-decoration: none;
  border-bottom: 1px solid transparent;
  transition: color var(--dur-fast), border-color var(--dur-fast);
}
.fm-links a:hover { color: var(--paper-warm); border-bottom-color: rgba(244, 201, 182, .55); }
.fm-right { margin-left: auto; display: flex; align-items: center; gap: 16px; }
.fm-note { color: rgba(250, 246, 234, .62); font-size: 10.5px; letter-spacing: .18em; }
.back-top.fm-top { width: 38px; height: 38px; font-size: 15px; border-color: rgba(250, 246, 234, .38); }
.fm-copy {
  position: relative;
  margin: 0; padding: 6px clamp(20px, 4.5vw, 76px) 7px;
  border-top: 1px solid rgba(250, 246, 234, .1);
  color: rgba(250, 246, 234, .55);
  font-size: 10.5px; letter-spacing: .12em;
  text-align: center;
}
/* 窄屏：品牌与回顶一行，去处一行，版权一行 */
@media (max-width: 640px) {
  .fm-inner { padding: 13px 18px 9px; gap: 8px 14px; }
  .fm-brand { order: 0; }
  .fm-right { order: 1; margin-left: auto; }
  .fm-note { display: none; }
  .fm-links { order: 2; width: 100%; gap: 0 18px; }
  .fm-links a { min-height: 30px; font-size: 12px; }
  .back-top.fm-top { width: 34px; height: 34px; font-size: 14px; }
  .fm-copy { padding: 8px 18px 10px; font-size: 9px; }
}

/* 顶部一道山脊 */
.footer-ridge {
  position: absolute; left: 0; right: 0; top: 0; height: 84px;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='900' height='84' viewBox='0 0 900 84' preserveAspectRatio='none'%3E%3Cpath d='M0 84 L0 62 L70 40 L120 56 L180 26 L246 54 L306 20 L372 50 L436 32 L500 58 L556 24 L620 50 L686 18 L748 48 L812 30 L862 52 L900 40 L900 84 Z' fill='rgba(250,246,234,0.07)'/%3E%3C/svg%3E");
  background-size: 100% 100%;
  opacity: .9;
  pointer-events: none;
}
.footer::before {
  content: ""; position: absolute; inset: 0; opacity: .16; pointer-events: none;
  background-image: radial-gradient(rgba(250, 246, 234, .5) 1px, transparent 1.2px);
  background-size: 24px 24px;
  mask-image: linear-gradient(180deg, transparent, #000 70%);
}
.footer-inner { position: relative; max-width: 1600px; margin: 0 auto; padding: 0 clamp(20px, 4.5vw, 76px); }
/* 首页有固定章节轨道占住左列：轨道显示的宽度段里，页脚同样留净空，避免与“从化香米”落款重合 */
@media (min-width: 1241px) {
  :global(.content-home + .footer) .footer-inner { padding-left: clamp(92px, 7vw, 116px); }
}
.footer-lead {
  display: flex; align-items: center; justify-content: space-between; gap: 30px;
  min-height: 252px;
  border-bottom: 1px solid rgba(250, 246, 234, .16);
}
.footer-kicker { display: inline-flex; align-items: center; gap: 10px; color: rgba(250, 246, 234, .62); font-size: 10px; letter-spacing: .22em; }
.footer-kicker::before { content: ""; width: 6px; height: 6px; background: var(--cinnabar); flex: none; transform: rotate(-4deg); }
.footer-lead h2 {
  margin: 16px 0 0;
  font-size: clamp(46px, 5.4vw, 92px);
  font-weight: 400;
  line-height: 1.02;
  letter-spacing: .06em;
  color: var(--paper-warm);
}
.footer-lead-note { margin: 16px 0 0; color: rgba(250, 246, 234, .56); font-family: var(--serif); font-size: 12.5px; letter-spacing: .06em; }
/* ── 首页页脚：留书法落款的仪式感，但不再摆满四栏 ── */
.footer-home { margin-top: 56px; }
.footer-home .footer-lead { min-height: 138px; }
.footer-home .footer-lead h2 {
  margin-top: 10px;
  font-size: clamp(30px, 3.2vw, 52px);
  letter-spacing: .07em;
  line-height: 1.06;
}
.footer-home .footer-lead-note { margin-top: 10px; font-size: 12px; }
.footer-home .footer-stamp { width: 62px; height: 62px; font-size: 13px; box-shadow: inset 0 0 0 2px #171610, inset 0 0 0 3px rgba(196, 74, 48, .8); }
.footer-home .back-top { width: 46px; height: 46px; font-size: 17px; }
/* 去处已在顶部导航与章节轨道里，页脚不再重复四栏 */
.footer-home .footer-grid { display: none; }
.footer-home .foot-bottom { padding: 14px 0 18px; }
@media (max-width: 640px) {
  .footer-home { margin-top: 40px; }
  .footer-home .footer-lead { min-height: 0; padding: 22px 0 18px; gap: 16px; }
  .footer-home .footer-lead h2 { font-size: 32px; }
  .footer-home .footer-stamp { width: 52px; height: 52px; font-size: 12px; }
  .footer-home .back-top { width: 40px; height: 40px; }
  .footer-home .foot-bottom { flex-direction: column; gap: 6px; font-size: 9.5px; }
}

/* 朱砂大印 */
.footer-stamp {
  flex: none;
  display: grid; place-items: center;
  width: 92px; height: 92px;
  margin-right: 8px;
  border: 2px solid rgba(196, 74, 48, .9);
  border-radius: 3px;
  color: rgba(224, 120, 96, .95);
  font-family: var(--serif); font-weight: 900; font-size: 18px; line-height: 1.35;
  text-align: center;
  transform: rotate(-5deg);
  box-shadow: inset 0 0 0 2px #171610, inset 0 0 0 4px rgba(196, 74, 48, .8);
  opacity: .9;
}
.back-top {
  width: 60px; height: 60px; flex: none;
  border: 1px solid rgba(250, 246, 234, .55); border-radius: 50%;
  background: transparent; color: rgba(250, 246, 234, .72);
  cursor: pointer; font-size: 22px;
  transition: background-color var(--dur-fast), border-color var(--dur-fast), color var(--dur-fast);
}
.back-top:hover { background: var(--paper-warm); color: var(--ink); transform: translateY(-4px); }
.footer-grid { display: grid; grid-template-columns: 2.2fr 1fr 1.2fr 1.5fr; gap: 40px; padding: 54px 0; }
.foot-title { display: inline-flex; align-items: center; gap: 12px; min-height: 44px; font-family: var(--display); font-size: 19px; letter-spacing: .06em; color: var(--paper-warm); }
.foot-title > span {
  width: 32px; height: 32px; display: grid; place-items: center;
  border: 1px solid rgba(250, 246, 234, .45); border-radius: 2px;
  color: var(--paper-warm); font-size: 16px;
  transform: rotate(-3deg);
}
.foot-brand p { margin: 18px 0 22px; color: rgba(250, 246, 234, .6); font-size: 12px; line-height: 1.95; }
.foot-col { position: relative; }
.foot-col h3 { margin: 0 0 16px; padding-bottom: 10px; color: rgba(250, 246, 234, .72); font-family: var(--sans); font-size: 12px; font-weight: 600; letter-spacing: .18em; }
.foot-col h3::after { content: ""; display: block; width: 32px; height: 2px; margin-top: 6px; background: linear-gradient(90deg, rgba(250, 246, 234, .6) 60%, transparent); }
.foot-col a, .foot-col > span { display: flex; align-items: center; width: fit-content; min-height: 40px; color: var(--paper-warm); font-size: 12.5px; transition: color var(--dur-fast), padding-left var(--dur-fast); }
.foot-col a:hover { color: var(--paper-warm); padding-left: 6px; text-decoration: underline; text-underline-offset: 4px; }
.foot-coordinates > span { font-family: var(--mono); font-size: 10px; letter-spacing: .08em; color: rgba(250, 246, 234, .6); }
.foot-status { display: inline-flex; align-items: center; gap: 8px; }
.foot-status i { width: 7px; height: 7px; border-radius: 50%; background: var(--green-soft); }
.foot-bottom {
  display: flex; justify-content: space-between; gap: 20px;
  padding: 18px 0 24px;
  border-top: 1px solid rgba(250, 246, 234, .16);
  color: rgba(250, 246, 234, .58); font-size: 10px;
}


@media (max-width: 800px) {
  .footer-grid { grid-template-columns: 1.5fr 1fr 1fr; }
  .foot-coordinates { grid-column: 1 / -1; }
  .footer-lead { min-height: 200px; flex-wrap: wrap; }
  .footer-stamp { width: 74px; height: 74px; font-size: 15px; }
}
@media (max-width: 560px) {
  .footer-inner { padding-inline: 20px; }
  .footer-lead { min-height: 180px; }
  .footer-lead h2 { font-size: 40px; }
  .footer-kicker { font-size: 9px; }
  .footer-stamp { display: none; }
  .back-top { width: 48px; height: 48px; }
  .footer-grid { grid-template-columns: 1fr 1fr; gap: 34px 20px; }
  .foot-brand { grid-column: 1 / -1; }
  .foot-bottom { flex-direction: column; gap: 6px; }
}
/* 内页页脚在所有视口高度下保持同一副样子：矮屏由功能页整体等比缩小（v-fit）腾出位置，
   页脚自己不再被压扁 */
</style>
