<template>
  <!-- ================= 01 风土 ================= -->
  <section id="terroir" class="manifesto section-shell" aria-labelledby="manifesto-title">
    <div class="chapter-grid">
      <header class="chapter-head" v-gather="{ dir: 'left', fx: 'fly' }">
        <span class="chapter-index mono">01</span>
        <span class="chapter-label mono">TERROIR / 风土</span>
        <span class="chapter-note">不是风景明信片，是正在发生的农耕生活。</span>
        <span class="chapter-vert font-callig" aria-hidden="true">水土有灵</span>

        <!-- 卷脊：章节栏从标题一路空到段尾，这里挂一条纵向边注，把这段留白做成可读的产地常数 -->
        <aside class="chapter-spine" aria-label="产地常数">
          <p class="spine-kicker mono">产地常数 / SITE DATA</p>
          <ul class="spine-list">
            <li><b>60—320</b><span>稻田海拔 · m</span></li>
            <li><b>21.6</b><span>年均气温 · ℃</span></li>
            <li><b>1,800</b><span>年降水量 · mm</span></li>
            <li><b>340</b><span>无霜期 · 天</span></li>
            <li><b>水稻土</b><span>主土类 · 冲积土次之</span></li>
          </ul>
          <p class="spine-foot mono">常年参考值，只作读图背景，不作农事依据。</p>
          <span class="spine-seal font-callig" aria-hidden="true">水土</span>
        </aside>
      </header>

      <div class="chapter-body">
        <!-- 一屏排版：左「题与文」右「今日稻事」，四录小注压成通栏一条，
             图组收到最下 —— 三段落各占一行，左栏不再空出半屏 -->
        <div class="manifesto-grid">
          <div class="manifesto-left">
            <h2 id="manifesto-title" class="font-callig" v-gather="{ dir: 'left', fx: 'wipe' }">别把稻田，<br>只当成<span>风景。</span></h2>
            <p class="lead-paragraph" v-gather="{ dir: 'up', fx: 'fly', delay: 100 }">一条河从山里来，一季稻向阳光生长。我们记录那些常被略过的细节：水层深浅、稻花开放时间，以及农人弯下腰时看见了什么。</p>
            <p v-gather="{ dir: 'up', fx: 'fly', delay: 140 }">这里没有悬浮的“田园牧歌”。只有泥土、节气、经验，和一粒米从种子走到餐桌的真实路径。</p>
            <router-link class="ink-link" to="/articles" v-gather="{ dir: 'up', fx: 'fly', delay: 180 }">读从化香米的风土档案 <span aria-hidden="true">↗</span></router-link>
          </div>
          <aside class="field-note" aria-label="今日稻事" v-gather="{ dir: 'right', fx: 'fly', delay: 120 }">
            <div class="field-note-head mono">
              <span>今日稻事 / DAILY NOTE</span>
              <time>{{ rice.date || '十一月 · 晚造' }}</time>
            </div>
            <h3>{{ rice.title }}</h3>
            <p>{{ rice.advice || rice.excerpt }}</p>
            <div class="season-brief">
              <div class="season-row">
                <span class="season-name">{{ term.current.name }}</span>
                <span class="season-note">{{ term.current.note }}</span>
              </div>
              <p class="season-next mono">
                距「{{ term.next.name }}」还有 <b>{{ term.daysToNext }}</b> 天 · 节气日期按常年估算
              </p>
              <div class="season-acts">
                <router-link :to="{ path: '/search', query: { q: term.current.name } }">
                  查「{{ term.current.name }}」的档案 <span aria-hidden="true">→</span>
                </router-link>
                <router-link to="/quiz">按节气练一轮 <span aria-hidden="true">→</span></router-link>
              </div>
            </div>
            <router-link to="/qa">带着问题去问稻香 <span aria-hidden="true">→</span></router-link>
          </aside>
        </div>

        <!-- 四录：水、土、时、米，通栏一条，接住文字与图组之间的空档 -->
        <ul class="terroir-notes" v-gather="{ dir: 'up', fx: 'fly', delay: 180 }">
          <li><b class="font-callig">水</b><span>流溪河上游，山塘与水库引水灌溉，水源清洁、水温适宜。</span></li>
          <li><b class="font-callig">土</b><span>水稻土与冲积土为主，土层深厚，有机质含量较高。</span></li>
          <li><b class="font-callig">时</b><span>一造约一百二十天，从浸种催芽到新米入仓。</span></li>
          <li><b class="font-callig">米</b><span>垩白更少，米质更优。</span></li>
        </ul>

        <div class="origin-collage">
          <figure class="origin-main shape-fan sh-tilt-a" v-gather="{ dir: 'up', fx: 'zoom' }">
            <img src="/images/aerial-river.webp" alt="航拍视角下，流溪河蜿蜒穿过从化的田块" loading="lazy" decoding="async">
            <figcaption class="mono"><span>画 一</span> 水不是背景，是稻作的起点。<em>流溪河上游</em></figcaption>
          </figure>
          <figure class="origin-side shape-fan sh-tilt-b" v-gather="{ dir: 'down', fx: 'flip', delay: 100 }">
            <img src="/images/ducks-field.webp" alt="鸭子穿行在绿色稻田间，参与稻鸭共作" loading="lazy" decoding="async">
            <figcaption class="mono"><span>画 二</span> 稻田里，还有一支“除虫鸭卫队”。</figcaption>
          </figure>
          <figure class="origin-corner shape-stone sh-tilt-c" v-gather="{ dir: 'left', fx: 'rotate', delay: 160 }">
            <img src="/images/rice-flower.webp" alt="正在开放的稻花近景" loading="lazy" decoding="async">
            <figcaption class="mono"><span>画 三</span> 稻花近景 · 田野细节</figcaption>
          </figure>
          <figure class="origin-slip shape-tear-h" v-gather="{ dir: 'up', fx: 'fly', delay: 220 }">
            <img src="/images/grain-macro.webp" alt="双手捧着洁白饱满的新米" loading="lazy" decoding="async">
            <figcaption class="mono"><span>画 四</span> 稻穗灌浆 · 田里的细节</figcaption>
          </figure>
          <div class="origin-stamp" aria-hidden="true">风土<br>实录<br><b>2026</b></div>
        </div>
        <p class="origin-index mono" v-gather="{ dir: 'up', fx: 'fly', delay: 260 }">
          <span>图版顺序</span>一 · 流溪河上游　二 · 稻鸭共作　三 · 稻花近景　四 · 稻穗灌浆
          <em>四帧皆摄于从化田间</em>
        </p>
      </div>
    </div>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { riceCalendar } from '../../api'
import { termToday } from '../../data/solarTerms'

const rice = ref({
  title: '晚造新米登场，先别急着多放水。',
  date: '十一月 · 晚造',
  excerpt: '新米含水量通常比陈米高，淘洗后不妨少放一点水，让米粒保留分明的口感。',
  advice: ''
})

/* 当日的节气定位：日期用常年值，只作阅读节奏，不作农事依据 */
const term = termToday()

onMounted(() => {
  riceCalendar().then(data => {
    if (data?.title) rice.value = { ...rice.value, ...data }
  }).catch(() => {})
})
</script>

<style scoped>
/* 章节骨架/卷脊共享样式在 Home.vue 以 :deep 提供（五卷共用一份）；本文件只放 01 卷自有样式。 */
#terroir .chapter-label { color: var(--qing); }
/* 墨段里大卷号提亮，纸段沿用墨色默认值 */
#terroir .chapter-index { color: rgba(250, 246, 234, .28); }

/* ---------- 01 风土：浓墨一段（卷序 01 墨 → 02 纸 → 03 墨 → 04 纸 → 05 墨） ---------- */
.manifesto {
  position: relative;
  padding-block: var(--section-space);
  color: var(--ink);
  /* 墨段：纸底文字变量整体反相，段内元素按变量走即可 */
  --ink: #f2ecdd;
  --ink-strong: #fffdf7;
  --ink-2: #ded4bd;
  --ink-3: rgba(250, 246, 234, .84);
  --muted: rgba(250, 246, 234, .76);
  --gold: #d9bb7f;
  --gold-ink: #ecd8a6;
  --gold-soft: #f4e6c2;
  --paper-muted: rgba(250, 246, 234, .62);
  --line: rgba(250, 246, 234, .18);
  --line-strong: rgba(250, 246, 234, .42);
  --green: #93ae84;
  --green-deep: #a9c39b;
  --qing: #a8c1c5;
  --ink-15: rgba(250, 246, 234, .16);
  --ink-40: rgba(250, 246, 234, .40);
  --vert-ink: rgba(250, 246, 234, .38);
  background:
    linear-gradient(112deg, rgba(250, 246, 234, .05) 0%, transparent 36%, transparent 64%, rgba(217, 187, 127, .05) 100%),
    linear-gradient(180deg, #1b1912, #17160f 48%, #1d1b14);
  border-block: 1px solid rgba(250, 246, 234, .14);
  overflow: hidden;
}
/* 卷内自有气韵：墨气沿对角缓慢漂移呼吸。
   只用线性渐变（没有圆心半径），彻底避开“纸上一枚圆盘”的老问题 */
.manifesto::before {
  content: "";
  position: absolute; inset: -1%;
  z-index: 0;
  pointer-events: none;
  background:
    linear-gradient(112deg,
      rgba(250, 246, 234, .10) 0%,
      rgba(250, 246, 234, .03) 22%,
      transparent 42%,
      transparent 58%,
      rgba(217, 187, 127, .035) 78%,
      rgba(217, 187, 127, .09) 100%);
  animation: aura-drift 24s ease-in-out infinite alternate;
}
/* 段内那张「今日稻事」仍是纸卡：把文字变量还原成墨，否则白底浅字 */
.manifesto .field-note {
  --ink: #211f19;
  --ink-2: #2a261f;
  --ink-3: #3c362a;
  --muted: #443e30;
  --gold-ink: #55401a;
  --paper-muted: #4c4638;
  --line: rgba(33, 31, 25, .14);
  --line-strong: rgba(33, 31, 25, .32);
  color: var(--ink);
}
.manifesto-grid { display: grid; grid-template-columns: minmax(0, 1.1fr) minmax(0, .9fr); gap: clamp(24px, 3vw, 56px); align-items: start; }
.manifesto h2 {
  margin: 0;
  font-weight: 400;
  font-size: clamp(38px, 4.4vw, 72px);
  line-height: 1.12;
  letter-spacing: .03em;
  color: var(--ink-strong);
}
.manifesto h2 span { position: relative; color: var(--gold); }
.manifesto h2 span::after {
  content: ""; position: absolute; left: 0; right: 0; bottom: -.06em; height: 2px;
  background: linear-gradient(90deg, var(--gold), transparent 92%);
  opacity: .55;
}
.manifesto-left { min-width: 0; }
.manifesto-left .lead-paragraph { margin: 0; color: var(--ink); font-family: var(--serif); font-size: 15.5px; line-height: 1.95; }
.manifesto-left p { margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 13.5px; line-height: 1.95; }
.manifesto-left .ink-link { align-self: flex-start; }

/* 四录通栏：水、土、时、米，横在文字与图组之间，兼作两段的分隔 */
.manifesto-left { display: flex; flex-direction: column; gap: clamp(12px, 1.4vw, 18px); }
.terroir-notes {
  display: grid; grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: clamp(8px, 1.1vw, 16px);
  margin: clamp(14px, 1.6vw, 20px) 0 0; padding: 0 0 2px; list-style: none;
  border-top: 1px solid var(--line-strong);
}
.terroir-notes li { display: flex; flex-direction: column; gap: 6px; padding-top: 11px; }
.terroir-notes b { font-weight: 400; font-size: clamp(19px, 1.6vw, 24px); line-height: 1; color: var(--ink-strong); letter-spacing: .08em; }
.terroir-notes b::after { content: ""; display: block; width: 18px; height: 1px; margin-top: 8px; background: var(--gold); }
.terroir-notes span { color: var(--ink-3); font-size: 11px; line-height: 1.8; letter-spacing: .02em; }

.field-note {
  position: relative;
  margin-top: 0;
  padding: 16px 18px 16px;
  border: 1px solid var(--line);
  border-left: 3px solid var(--gold);
  background:
    linear-gradient(180deg, rgba(255, 253, 246, .7), rgba(241, 230, 203, .55)),
    var(--paper);
  box-shadow: var(--shadow-soft);
}
.field-note::after {
  content: "稻事"; position: absolute; top: -16px; right: 8px;
  color: rgba(166, 51, 31, .72); font-family: var(--serif); font-size: 10px;
  padding: 3px 4px; transform: rotate(-4deg);
  border: 1px solid rgba(166, 51, 31, .55);
  background: var(--paper-warm);
}
.field-note-head { display: flex; justify-content: space-between; gap: 12px; color: var(--gold-ink); font-size: 10px; letter-spacing: .14em; }
.field-note h3 { margin: 9px 0 6px; color: var(--ink); font-family: var(--serif); font-weight: 700; font-size: 16px; line-height: 1.5; letter-spacing: .01em; }
.field-note p { margin: 0 0 6px; color: var(--ink-3); font-size: 12.5px; line-height: 1.8; }
.field-note a { display: inline-flex; min-height: 38px; align-items: center; gap: 14px; color: var(--ink); font-size: 12px; transition: color var(--dur-fast); }
.field-note a:hover { color: var(--green-deep); }
/* 节气条：纸卡里的一段时间刻度 */
.season-brief {
  margin: 10px 0 2px; padding-top: 10px;
  border-top: 1px dashed rgba(33, 31, 25, .22);
}
.season-row { display: flex; align-items: baseline; gap: 10px; flex-wrap: wrap; }
.season-name { font-family: var(--callig); font-size: 21px; line-height: 1.2; color: var(--ink); letter-spacing: .08em; }
.season-note { font-family: var(--serif); font-size: 12px; color: var(--ink-3); line-height: 1.75; }
.season-brief .season-next { margin: 6px 0 0; color: var(--muted); font-size: 11px; letter-spacing: .06em; }
.season-brief .season-next b { color: var(--cinnabar); font-family: var(--mono); font-size: 14px; }
.season-acts { display: flex; gap: 16px; flex-wrap: wrap; margin-top: 2px; }
.season-acts a { min-height: 34px; color: var(--ink); font-size: 12px; }
.season-acts a:hover { color: var(--cinnabar); }

.origin-collage {
  position: relative;
  display: grid; grid-template-columns: 1.58fr 1fr;
  gap: clamp(8px, 1vw, 14px);
  margin-top: clamp(10px, 1.3vw, 18px);
  margin-left: clamp(-40px, -2.4vw, -16px);
  /* 图组给一个固定高度：四帧仍是一张拼贴，但不再按 4:3 撑满一屏 */
  height: clamp(186px, 24vh, 246px);
}
.origin-main, .origin-side { position: relative; margin: 0; overflow: hidden; box-shadow: var(--shadow-soft); height: 100%; }
.origin-side { height: calc(100% - 14px); margin-top: 14px; }
.origin-main img, .origin-side img { width: 100%; height: 100%; object-fit: cover; }
/* 第三块小画：卵石形纸片，压在主图右下，避开两张图的题注 */
.origin-corner {
  position: absolute; left: 39%; bottom: clamp(-22px, -1.6vw, -10px); z-index: 3;
  width: min(158px, 17%);
  margin: 0; overflow: hidden;
  border: 5px solid var(--paper-warm);
  box-shadow: 0 18px 32px -20px rgba(33, 31, 25, .6);
}
/* 第四张：横条出血照，压在主图左下，收住最左的空处 */
.origin-slip {
  position: absolute; left: clamp(-24px, -1.4vw, -8px); bottom: clamp(-28px, -2vw, -14px); z-index: 4;
  width: min(228px, 27%);
  margin: 0; overflow: hidden;
  border: 5px solid var(--paper-warm);
  box-shadow: 0 18px 32px -20px rgba(33, 31, 25, .6);
}
.origin-slip img { aspect-ratio: 3 / 1.55; }
.origin-slip figcaption {
  position: absolute; left: 8px; bottom: 8px;
  padding: 4px 7px;
  background: rgba(23, 22, 16, .82);
  color: var(--paper-warm);
  font-size: 9px; letter-spacing: .08em;
}
.origin-slip figcaption span { color: var(--gold-soft); letter-spacing: .16em; }
/* 第三块小画压在两张图之间：宽度与位移在上面那条规则里统一，这里只管图与题注 */
.origin-corner img { aspect-ratio: 4 / 3.4; }
.origin-corner figcaption {
  position: absolute; left: 8px; bottom: 8px;
  padding: 4px 7px;
  background: rgba(23, 22, 16, .82);
  color: var(--paper-warm);
  font-size: 9px; letter-spacing: .08em;
}
.origin-corner figcaption span { color: var(--gold-soft); letter-spacing: .16em; }
.origin-collage img { width: 100%; height: 100%; object-fit: cover; filter: grayscale(.35) sepia(.1) saturate(.82) contrast(1.02); transition: transform 6s var(--ease-out), filter 6s; }
.origin-collage figure:hover img { transform: scale(1.05); filter: grayscale(.18) saturate(1); }
.origin-main figcaption, .origin-side figcaption {
  position: absolute;
  display: flex; gap: 10px; align-items: baseline;
  padding: 6px 10px;
  background: rgba(23, 22, 16, .82);
  color: var(--paper-warm);
  font-size: 10px; letter-spacing: .08em;
}
/* 主图题注走右上角，给左下的横条图让位 */
.origin-main figcaption { right: 14px; top: 12px; }
.origin-side figcaption { left: 14px; bottom: 12px; }
.origin-collage figcaption em { font-style: normal; opacity: .55; margin-left: 6px; }
/* 图版索引：收住图组下方那一截空 */
.origin-index {
  margin: clamp(10px, 1.2vw, 16px) 0 0;
  padding-top: 9px;
  border-top: 1px solid var(--line-strong);
  display: flex; flex-wrap: wrap; align-items: baseline; gap: 10px;
  color: var(--ink-3); font-size: 10.5px; letter-spacing: .08em;
}
.origin-index span { color: var(--gold-ink); letter-spacing: .2em; }
.origin-index em { margin-left: auto; font-style: normal; color: var(--ink-mute); }
.origin-collage figcaption span { color: var(--gold-soft); letter-spacing: .2em; }
.origin-stamp {
  position: absolute; right: -6px; top: -36px; z-index: 2;
  padding: 12px 11px;
  border: 1.5px solid var(--cinnabar-deep);
  color: var(--cinnabar-deep);
  background: var(--paper);
  font-family: var(--serif); font-weight: 900; font-size: 13px; line-height: 1.5; letter-spacing: .18em;
  text-align: center;
  transform: rotate(6deg);
  box-shadow: inset 0 0 0 1.5px var(--paper), inset 0 0 0 3px var(--cinnabar-deep), var(--shadow-soft);
  animation: stamp-fall .42s var(--ease-out) both;
}
.origin-stamp b { font-weight: 400; font-size: 10px; letter-spacing: .1em; color: rgba(166, 51, 31, .7); }

/* 一卷一屏（原 Home.vue 同名段，本卷一份）：段内 flex 居中，窄屏/超长时允许变高 */
.manifesto {
  --screen-pad: clamp(32px, 4.4vh, 52px);
  display: flex;
  align-items: center;
  min-height: 100vh;
  min-height: 100svh;
  padding-block: var(--screen-pad);
}
.manifesto > .chapter-grid { width: 100%; }

/* ---------- 超大书法底字 ---------- */
#terroir { position: relative; overflow: hidden; }
#terroir::after {
  content: "田";
  position: absolute; right: -28px; top: 26px;
  font-family: var(--callig);
  font-size: 190px; line-height: 1;
  color: rgba(250, 246, 234, .05);
  pointer-events: none; z-index: 0;
}
#terroir > .section-shell { position: relative; z-index: 1; }

@keyframes aura-drift {
  0% { transform: translate3d(-1.8%, 1.2%, 0) scale(1); opacity: .78; }
  50% { opacity: 1; }
  100% { transform: translate3d(1.8%, -1.4%, 0) scale(1.07); opacity: .88; }
}

/* 气韵伪元素在正文之上；把卷内两块正文提到 1 层（原 Home.vue 卷内气韵段） */
.manifesto .chapter-head, .manifesto .chapter-body { position: relative; z-index: 1; }

@media (prefers-reduced-motion: reduce) {
  .manifesto::before { animation: none; }
}

/* 响应式（原 Home.vue 响应式段中 01 卷部分） */
@media (max-width: 1100px) {
  .origin-collage { margin-left: 0; grid-template-columns: 1.4fr 1fr; gap: 10px; }
  .origin-corner { left: 34%; width: min(168px, 26%); }
  .origin-slip { width: min(220px, 34%); }
}
@media (max-width: 760px) {
  .manifesto-grid { grid-template-columns: 1fr; }
  #terroir::after { font-size: 90px; right: -10px; top: 8px; }
}
@media (max-width: 560px) {
  .origin-collage { grid-template-columns: 1fr; gap: 14px; }
  .origin-side { margin-top: 0; }
  .origin-main img, .origin-side img { aspect-ratio: 4 / 3; }
  .origin-corner { left: 40%; width: min(148px, 44%); bottom: -12px; }
  .origin-slip { width: min(176px, 46%); bottom: -14px; }
}
</style>
