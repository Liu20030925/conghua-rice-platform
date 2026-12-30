<template>
  <!-- ================= 04 出发 ================= -->
  <section id="index" class="explore section-shell" aria-labelledby="explore-title">
    <div class="chapter-grid">
      <header class="chapter-head" v-gather="{ dir: 'right', fx: 'fly' }">
        <span class="chapter-index mono">04</span>
        <span class="chapter-label mono">INDEX / 出发</span>
        <span class="chapter-note">六条小径，通向同一片土地。带 ✳ 的入口需要登录。</span>
        <span class="chapter-vert font-callig" aria-hidden="true">行则将至</span>

        <!-- 卷脊：入口的数目与门类，先给出这一卷的“说明书” -->
        <aside class="chapter-spine" aria-label="入口速记">
          <p class="spine-kicker mono">入口速记 / QUICK COUNT</p>
          <ul class="spine-list">
            <li><b>06</b><span>条小径</span></li>
            <li><b>04</b><span>条需登录</span></li>
            <li><b>03</b><span>类练习</span></li>
            <li><b>02</b><span>条图文入口</span></li>
          </ul>
          <p class="spine-foot mono">指针停在右侧清单上，左边图版就换成那一段路上所见。</p>
          <span class="spine-seal font-callig" aria-hidden="true">行止</span>
        </aside>
      </header>

      <div class="chapter-body">
        <div class="explore-sticky">
          <h2 id="explore-title" class="font-callig" v-gather="{ dir: 'right', fx: 'zoom' }">往田里，<br>再走一步。</h2>
          <p v-gather="{ dir: 'right', fx: 'fly', delay: 100 }">选一个你最好奇的入口。</p>
          <figure class="explore-preview shape-torn sh-tilt-a" v-tilt="{ max: 6, base: -0.9, lift: 6 }" v-gather="{ dir: 'up', fx: 'flip', delay: 180 }">
            <transition name="preview" mode="out-in">
              <img :key="exploreItems[activeExplore].image" :src="exploreItems[activeExplore].image"
                :alt="exploreItems[activeExplore].alt" loading="lazy" decoding="async">
            </transition>
            <!-- 换版时一道纸光横扫过去：图换了，眼睛知道它换了 -->
            <span :key="`wipe-${activeExplore}`" class="preview-wipe" aria-hidden="true"></span>
            <figcaption class="mono" data-depth style="--depth:30px">{{ exploreItems[activeExplore].caption }}</figcaption>
          </figure>
          <div class="explore-meta" v-gather="{ dir: 'right', fx: 'fly', delay: 120 }">
            <span class="mono">PLATE {{ String(activeExplore + 1).padStart(2, '0') }} / 06</span>
            <p>图上这段弯道在流溪河上游，两岸的田块顺着水势铺开。</p>
          </div>
          <!-- 六帧索引：把左栏的空档填成可点的缩略图墙，指到哪一张，上面的大图就换哪一张 -->
          <div class="explore-frames" role="list" aria-label="六条小径的图版索引"
            v-gather="{ dir: 'up', fx: 'zoom', delay: 60 }">
            <button v-for="(item, index) in exploreItems" :key="item.to" type="button" class="explore-frame"
              :class="{ on: index === activeExplore }" role="listitem" :aria-label="item.title"
              @mouseenter="activeExplore = index" @focus="activeExplore = index" @click="goExplore(item.to)">
              <img :src="item.image" alt="" loading="lazy" decoding="async">
              <span class="mono">{{ String(index + 1).padStart(2, '0') }}</span>
            </button>
          </div>

          <!-- 三条动线：第一次来的人先走哪条路，把六条小径收成三句话 -->
          <div class="explore-routes" v-gather="{ dir: 'up', fx: 'fly', delay: 160 }">
            <p class="mono">三条动线 / ROUTES</p>
            <ol>
              <li v-for="(route, index) in exploreRoutes" :key="route.label">
                <b class="mono">{{ ['一', '二', '三'][index] }}</b>
                <span>{{ route.label }}</span>
                <em class="mono">{{ route.path }}</em>
              </li>
            </ol>
          </div>
        </div>

        <nav class="explore-index" aria-label="探索平台">
          <p class="explore-index-head mono">六条小径 / SIX PATHS</p>
          <router-link v-for="(item, index) in exploreItems" :key="item.to" :to="item.to" class="explore-row"
            v-gather="{ dir: index % 2 ? 'right' : 'left', fx: 'fly', delay: index * 60 }" @mouseenter="activeExplore = index" @focus="activeExplore = index">
            <span class="explore-number mono">{{ String(index + 1).padStart(2, '0') }}</span>
            <div>
              <span class="explore-en mono">{{ item.en }}<em v-if="item.auth" class="explore-auth" title="登录后可用">✳</em></span>
              <h3 class="font-callig">{{ item.title }}</h3>
              <p>{{ item.description }}</p>
            </div>
            <span class="explore-arrow" aria-hidden="true">↗</span>
          </router-link>
          <!-- 六条小径：末行与左栏动线同底，不再另加收尾说明 -->
        </nav>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const exploreItems = [
  {
    to: '/map', en: 'ORIGIN ATLAS', title: '产地地图',
    description: '沿着流溪河，找到香米生长的村落与田块。',
    image: '/images/river-valley.webp', alt: '流溪河谷与两岸稻田的航拍画面', caption: '流溪河两岸 / 稻区观察'
  },
  {
    to: '/graph', en: 'KNOWLEDGE CONSTELLATION', title: '知识星图',
    description: '从一个词出发，看见品种、农艺与风味如何相连。',
    image: '/images/variety-simiao.webp', alt: '丝苗米与稻穗的细节', caption: '一粒米里 / 彼此关联的知识'
  },
  {
    to: '/qa', en: 'ASK THE FIELD', title: '智能问答', auth: true,
    description: '把好奇说出来，答案会附上知识来源。',
    image: '/images/qa-book.webp', alt: '翻开的书本与一碗米饭', caption: '有问有答 / 也有出处'
  },
  {
    to: '/quiz', en: 'FIELD QUIZ', title: '答题闯关', auth: true,
    description: '十道小题，看看你是米饭行家还是田野新手。',
    image: '/images/quiz-basket.webp', alt: '竹编簸箕中盛满金黄稻谷', caption: '农事小考 / 现在开始'
  },
  {
    to: '/adaptive', en: 'ADAPTIVE DRILL', title: '自适应练习', auth: true,
    description: 'AI 按你的水平出题，答对升难、答错降难。',
    image: '/images/adaptive-cards.webp', alt: '木桌上扇形散开的稻穗插画知识闪卡与毛笔', caption: '因材施教 / 越练越准'
  },
  {
    to: '/mistakes', en: 'MISTAKE LEDGER', title: '错题本', auth: true,
    description: '把答错的题碾成养分，AI 逐题讲解错因。',
    image: '/images/mistakes-notebook.webp', alt: '摊开的手账本上有朱砂圈画与批注，旁落稻谷', caption: '错一遍 / 就懂一遍'
  }
]

/* 04 卷动线：第一次来的人先走哪条路 */
const exploreRoutes = [
  { label: '先认田：地图看水土，星图看关系', path: '/map → /graph' },
  { label: '再读米：档案读细节，问答补空白', path: '/articles → /qa' },
  { label: '最后练：闯关摸底，错题本收尾', path: '/quiz → /mistakes' }
]

const activeExplore = ref(0)
const router = useRouter()
const goExplore = (to) => router.push(to)
</script>

<style scoped>
/* 章节骨架/卷脊共享样式在 Home.vue 以 :deep 提供（五卷共用一份）；本文件只放 04 卷自有样式。 */
/* ---------- 04 出发：纸段 ---------- */
.explore {
  position: relative;
  padding-block: var(--section-space);
  color: var(--ink);
  background:
    linear-gradient(180deg, transparent 30%, rgba(33, 31, 25, .025) 100%),
    linear-gradient(180deg, var(--paper), var(--paper-warm) 50%, var(--paper));
  border-block: 1px solid var(--line);
  overflow: hidden;
}
/* 卷内气韵：与 02 卷镜像成对，一道斜向气带穿过卷面 */
.explore::before {
  content: "";
  position: absolute; inset: -2%;
  z-index: 0;
  pointer-events: none;
  background:
    linear-gradient(248deg,
      rgba(74, 98, 107, .07) 0%,
      rgba(74, 98, 107, .022) 24%,
      transparent 44%,
      transparent 58%,
      rgba(91, 115, 83, .028) 78%,
      rgba(91, 115, 83, .07) 100%);
  animation: aura-drift 29s ease-in-out infinite alternate;
}
/* 左：画心（标题 + 预览图）｜右：六条入口目录 —— 图与功能区分栏，互不叠压 */
.explore .chapter-body {
  display: grid;
  grid-template-columns: minmax(0, .94fr) minmax(0, 1.06fr);
  gap: clamp(26px, 3.6vw, 72px);
  /* 两栏等高：左栏内容比右栏长，右栏目录按剩余高度均分，行距自动撑开，
     两栏底部对齐，不会在右下角留一块空白 */
  align-items: stretch;
}
.explore-sticky { position: relative; }
.explore-sticky h2 {
  margin: 0 0 10px; font-weight: 400;
  font-size: clamp(36px, 3.6vw, 60px);
  line-height: 1.1; letter-spacing: .03em;
  color: var(--ink-strong);
}
.explore-sticky p { margin: 0; color: var(--ink-3); font-size: 13px; }
.explore-preview {
  position: relative; margin: 14px 0 0;
  overflow: hidden;
  border: 1px solid var(--line-strong);
  padding: 8px;
  background: rgba(33, 31, 25, .04);
  box-shadow: var(--shadow-soft);
}
.explore-preview img { width: 100%; aspect-ratio: 16 / 9; object-fit: cover; filter: grayscale(.05) sepia(.04) saturate(1.04) brightness(1.01); background: linear-gradient(135deg, #efe3c2, #e2d3ac); transition: transform .8s var(--ease-out), filter .8s; }
.explore-preview:hover img { transform: scale(1.03); filter: grayscale(0) saturate(1.1) brightness(1.02); }
.explore-preview figcaption { position: absolute; left: 18px; bottom: 18px; padding: 4px 8px; background: rgba(23, 22, 16, .82); color: var(--paper-warm); font-size: 9px; letter-spacing: .12em; }
.preview-enter-active { transition: opacity .34s var(--ease-out), transform .34s var(--ease-out); }
.preview-leave-active { transition: opacity .16s ease; }
.preview-enter-from { opacity: 0; transform: scale(1.03); }
.preview-leave-to { opacity: 0; }
/* 换版扫光：图换的一瞬有一道纸光横过画心，眼睛才认得出“换了” */
.preview-wipe {
  position: absolute; inset: 10px; z-index: 2;
  pointer-events: none;
  background: linear-gradient(90deg, transparent 40%, rgba(253, 250, 241, .2) 50%, transparent 60%);
  animation: preview-wipe .66s var(--ease-out) both;
}
@keyframes preview-wipe {
  from { transform: translateX(-102%); opacity: .95; }
  to { transform: translateX(102%); opacity: 0; }
}

/* 预览图下的图注：把 03 段左侧下缘的空白填住 */
.explore-meta {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--line);
  display: grid; gap: 5px;
}
.explore-meta span { color: var(--gold-ink); font-size: 10px; letter-spacing: .16em; }
.explore-meta p { margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 12.5px; line-height: 1.8; }

/* 六帧索引：3 × 2 小图墙，补住左栏下半段空白，同时充当换图入口 */
.explore-frames {
  margin-top: 10px;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 6px;
}
.explore-frame {
  position: relative;
  padding: 0; border: 1px solid var(--line);
  background: none; cursor: pointer;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  transition: border-color var(--dur-base) var(--ease-out), transform var(--dur-base) var(--ease-out);
}
.explore-frame img {
  width: 100%; height: 100%;
  object-fit: cover;
  filter: grayscale(.08) sepia(.04) contrast(1.01) brightness(1.0) saturate(1.03);
  transition: filter var(--dur-base) var(--ease-out), transform var(--dur-base) var(--ease-out);
}
.explore-frame span {
  position: absolute; left: 6px; bottom: 5px;
  padding: 1px 5px;
  background: rgba(23, 22, 16, .78);
  color: var(--paper-warm);
  font-size: 9px; letter-spacing: .1em;
}
.explore-frame:hover img, .explore-frame.on img { filter: none; transform: scale(1.03); }
.explore-frame.on { border-color: var(--ink); }
.explore-frame.on span { background: var(--cinnabar); }
/* 图墙入场：六帧从中心向外依次翻出来，像把一叠图版摊在桌上 */
.explore-frames.gathered .explore-frame { animation: frame-in .62s var(--ease-out) both; }
.explore-frames.gathered .explore-frame:nth-child(1) { animation-delay: .04s; }
.explore-frames.gathered .explore-frame:nth-child(2) { animation-delay: .09s; }
.explore-frames.gathered .explore-frame:nth-child(3) { animation-delay: .14s; }
.explore-frames.gathered .explore-frame:nth-child(4) { animation-delay: .19s; }
.explore-frames.gathered .explore-frame:nth-child(5) { animation-delay: .24s; }
.explore-frames.gathered .explore-frame:nth-child(6) { animation-delay: .29s; }
@keyframes frame-in {
  0% { opacity: 0; transform: translateY(14px) scale(.9); }
  60% { opacity: 1; }
  100% { opacity: 1; transform: none; }
}
/* 选中的那帧抬一下，指针走过图墙时整排是有反应的 */
.explore-frame.on { transform: translateY(-3px); }

/* 三条动线：把六条小径收成三条可走的路线，接住左栏尾段的空白 */
.explore-routes { margin-top: 12px; }
.explore-routes > p {
  margin: 0 0 3px;
  padding-top: 10px;
  border-top: 1px solid var(--line);
  color: var(--gold-ink);
  font-size: 10px; letter-spacing: .16em;
}
.explore-routes ol { margin: 0; padding: 0; list-style: none; }
.explore-routes li {
  position: relative;
  display: grid; grid-template-columns: 26px minmax(0, 1fr) auto;
  gap: 12px; align-items: baseline;
  padding: 8px 0;
  border-bottom: 1px solid var(--line);
  transition: padding-left var(--dur-base) var(--ease-out);
}
.explore-routes li:hover { padding-left: 8px; }
.explore-routes li b {
  color: var(--cinnabar-deep); font-family: var(--serif); font-weight: 400; font-size: 13px;
}
.explore-routes li span { color: var(--ink); font-family: var(--serif); font-size: 12.5px; line-height: 1.8; }
.explore-routes li em { color: var(--muted); font-style: normal; font-size: 9.5px; letter-spacing: .06em; white-space: nowrap; }

.explore-index {
  display: flex; flex-direction: column;
  border-top: 2px solid var(--ink);
  border-left: 1px solid var(--line);
  padding-left: clamp(18px, 2.2vw, 40px);
}
/* 多出来的高度摊给六行，行高一致、末行与左栏图版同底 */
.explore-row { flex: 1 1 0; }
.explore-index-head {
  margin: 0; padding: 10px 10px 2px;
  color: var(--green); font-size: 10px; letter-spacing: .22em;
}
.explore-row {
  position: relative;
  display: grid; grid-template-columns: 46px 1fr auto;
  gap: clamp(14px, 2vw, 30px);
  align-items: center;
  min-height: 82px;
  padding: 10px 10px;
  border-top: 0;
  color: var(--ink);
  transform-origin: left center;
  transition: padding-left var(--dur-base) var(--ease-out), background var(--dur-base), transform .45s var(--ease-out), box-shadow .45s var(--ease-out);
}
.explore-row + .explore-row { border-top: 1px solid var(--line-strong); }
.explore-row:last-child { border-bottom: 1px solid var(--line-strong); }
.explore-row::before {
  content: ""; position: absolute; left: 0; top: 0; bottom: 0;
  width: 3px; background: var(--ink);
  transform: scaleY(0); transform-origin: top;
  transition: transform var(--dur-base) var(--ease-out);
}
.explore-row:hover {
  padding-left: 24px; background: rgba(33, 31, 25, .045);
  transform: perspective(900px) rotateY(-2.4deg) translateZ(10px);
  box-shadow: -14px 18px 30px -22px rgba(33, 31, 25, .5);
}
.explore-row:hover::before { transform: scaleY(1); }
.explore-number { color: var(--muted); font-size: 12px; transition: color var(--dur-fast); }
.explore-row:hover .explore-number { color: var(--cinnabar); }
.explore-en { color: var(--muted); font-size: 9px; letter-spacing: .18em; }
.explore-auth { margin-left: 8px; color: var(--gold-ink); font-style: normal; }
.explore-row h3 {
  margin: 3px 0 4px; font-weight: 400;
  font-size: clamp(23px, 2.1vw, 32px);
  line-height: 1.2; letter-spacing: .04em;
  transition: color var(--dur-fast);
}
.explore-row:hover h3 { color: var(--green-deep); }
.explore-row p { margin: 0; max-width: 480px; color: var(--ink-3); font-size: 12px; line-height: 1.7; }
.explore-arrow { color: var(--muted); font-size: 20px; transition: transform var(--dur-base) var(--ease-out), color var(--dur-fast); }
.explore-row:hover .explore-arrow { transform: translate(5px, -5px); color: var(--cinnabar); }

/* 一卷一屏（原 Home.vue 同名段，本卷一份）：段内 flex 居中，窄屏/超长时允许变高 */
.explore {
  --screen-pad: clamp(32px, 4.4vh, 52px);
  display: flex;
  align-items: center;
  min-height: 100vh;
  min-height: 100svh;
  padding-block: var(--screen-pad);
}
.explore > .section-shell { width: 100%; }

@keyframes aura-drift {
  0% { transform: translate3d(-1.8%, 1.2%, 0) scale(1); opacity: .78; }
  50% { opacity: 1; }
  100% { transform: translate3d(1.8%, -1.4%, 0) scale(1.07); opacity: .88; }
}

/* 气韵伪元素在正文之上；把卷内两块正文提到 1 层（原 Home.vue 卷内气韵段） */
.explore .chapter-head, .explore .chapter-body { position: relative; z-index: 1; }

@media (prefers-reduced-motion: reduce) {
  .explore::before { animation: none; }
  /* 图墙、换版扫光一律不跑，直接给终态 */
  .explore-frames.gathered .explore-frame { animation: none; }
  .preview-wipe { display: none; }
  .explore-frame.on { transform: none; }
}

/* 响应式（原 Home.vue 响应式段中 04 卷部分） */
@media (max-width: 1100px) {
  .explore-sticky { position: static; }
  .explore .chapter-body { gap: 30px; }
  .explore-preview { margin-top: 16px; }
  .explore-preview img { max-height: 34vh; }
  .explore-routes li { grid-template-columns: 22px minmax(0, 1fr); }
  .explore-routes li em { display: none; }
}
@media (max-width: 760px) {
  .explore .chapter-body { grid-template-columns: 1fr; gap: 28px; }
  .explore-index { border-left: 0; padding-left: 0; }
  .explore-preview img { max-height: none; }
}

/* ===== 3D 增强：小径侧翻加深 / 图墙浮起 / 预览金泽 ===== */
.explore-row:hover {
  transform: perspective(900px) rotateY(-3.6deg) translateZ(16px) translateY(-2px);
  box-shadow: -18px 24px 38px -22px rgba(74,54,18,.55), inset 0 1px 0 rgba(255,250,235,.7);
  background: linear-gradient(90deg, rgba(208,165,95,.13), rgba(33,31,25,.03) 55%);
}
.explore-row::before { background: linear-gradient(180deg, var(--cinnabar), #d0a55f); width: 4px; }
.explore-row:hover .explore-number { text-shadow: 0 0 12px rgba(166,51,31,.5); }
.explore-frame { transition: transform .4s var(--ease-out), box-shadow .4s, border-color .3s; }
.explore-frame:hover { transform: perspective(700px) rotateX(5deg) translateY(-5px); box-shadow: 0 16px 24px -14px rgba(74,54,18,.55); }
.explore-frame.on { box-shadow: 0 14px 26px -12px rgba(166,51,31,.5), 0 0 0 1px rgba(208,165,95,.5); }
.explore-preview { overflow: hidden; }
.explore-preview::after {
  content: ""; position: absolute; top: -20%; bottom: -20%; left: -45%; width: 34%;
  background: linear-gradient(100deg, transparent, rgba(255,236,190,.38), transparent);
  transform: skewX(-16deg); pointer-events: none; z-index: 3;
  transition: left 1s var(--ease-out);
}
.explore-preview:hover::after { left: 118%; }
.explore-routes li { transition: padding-left .35s var(--ease-out), transform .35s var(--ease-out); }
.explore-routes li:hover { transform: perspective(700px) rotateY(-2.5deg) translateZ(6px); }
@media (prefers-reduced-motion: reduce) {
  .explore-row:hover, .explore-frame:hover, .explore-routes li:hover { transform: none; }
  .explore-preview::after { display: none; }
}

</style>
