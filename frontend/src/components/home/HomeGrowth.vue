<template>
  <!-- ================= 02 生长（浓墨一段） ================= -->
  <section id="growth" class="growth" aria-labelledby="growth-title">
    <span class="growth-ridge" aria-hidden="true"></span>
    <div class="section-shell">
      <div class="chapter-grid">
        <header class="chapter-head" v-gather="{ dir: 'up', fx: 'fly' }">
          <span class="chapter-index mono">02</span>
          <span class="chapter-label mono">GROWING SEASON / 生长</span>
          <span class="chapter-note">点击农时，翻动一粒米的一生。</span>
          <span class="chapter-vert font-callig" aria-hidden="true">四时有序</span>

          <!-- 卷脊：把这一造的日期排成竖列，与右侧「DAY 计数」互为经纬 -->
          <aside class="chapter-spine" aria-label="本造农事日历">
            <p class="spine-kicker mono">本造日历 / FIELD LOG</p>
            <ul class="spine-list">
              <li><b class="mono">08.06</b><span>浸种催芽，秧田落谷</span></li>
              <li><b class="mono">08.24</b><span>移栽下田，浅水返青</span></li>
              <li><b class="mono">10.08</b><span>抽穗扬花，保水护穗</span></li>
              <li><b class="mono">11.12</b><span>八成黄时，排水晒田</span></li>
              <li><b class="mono">11.20</b><span>抢晴收割，低温烘干</span></li>
            </ul>
            <p class="spine-foot mono">日期取常年值，实际前后浮动一周上下。</p>
            <span class="spine-seal font-callig" aria-hidden="true">四时</span>
          </aside>
        </header>

        <div class="chapter-body">
          <div class="growth-heading" v-gather="{ dir: 'left', fx: 'wipe' }">
            <h2 id="growth-title" class="font-callig">120 天，<br>时间有了香气。</h2>
            <p>稻谷不赶时间。从秧苗到新米，每一次低头、抽穗与转黄，都有自己的节律。</p>
          </div>

          <div class="stage-tabs mono" role="tablist" aria-label="稻作生长阶段" @keydown.left.prevent="stepStage(-1)" @keydown.right.prevent="stepStage(1)">
            <button v-for="(stage, index) in stages" :key="stage.name" type="button" role="tab"
              :id="`stage-tab-${index}`" :aria-selected="activeStage === index"
              :aria-controls="`stage-panel-${index}`" :tabindex="activeStage === index ? 0 : -1"
              :class="{ active: activeStage === index }" @click="activeStage = index">
              <span>{{ String(index + 1).padStart(2, '0') }}</span>{{ stage.name }}
            </button>
          </div>

          <div class="stage-panel" role="tabpanel" :id="`stage-panel-${activeStage}`"
            :aria-labelledby="`stage-tab-${activeStage}`">
            <div class="stage-copy" :key="`copy-${activeStage}`">
              <span class="stage-day mono">DAY {{ currentStage.day }}</span>
              <h3 class="font-callig">{{ currentStage.title }}</h3>
              <p>{{ currentStage.text }}</p>
              <dl>
                <div><dt class="mono">田野关键词</dt><dd>{{ currentStage.keyword }}</dd></div>
                <div><dt class="mono">观察重点</dt><dd>{{ currentStage.observation }}</dd></div>
              </dl>
              <ul class="stage-works" :key="`works-${activeStage}`">
                <li v-for="work in currentStage.works" :key="work">
                  <span class="mono">农事</span>{{ work }}
                </li>
              </ul>
              <div class="stage-controls">
                <button type="button" @click="stepStage(-1)" aria-label="上一个生长阶段">←</button>
                <span class="mono">{{ String(activeStage + 1).padStart(2, '0') }} / {{ String(stages.length).padStart(2, '0') }}</span>
                <button type="button" @click="stepStage(1)" aria-label="下一个生长阶段">→</button>
              </div>
            </div>
            <figure class="stage-media" v-tilt="{ max: 5, lift: 5 }">
              <transition name="stage-image" mode="out-in">
                <img :key="currentStage.image" :src="currentStage.image" :alt="currentStage.alt" loading="lazy" decoding="async">
              </transition>
              <span class="stage-wash" aria-hidden="true"></span>
              <figcaption class="mono" data-depth style="--depth:30px">从化稻作 / {{ currentStage.name }} / DAY {{ currentStage.day }}</figcaption>
            </figure>
          </div>

          <div class="stage-scale mono" aria-hidden="true">
            <span v-for="(stage, index) in stages" :key="stage.name" :class="{ on: activeStage === index }">
              <i></i><b>D{{ stage.day }}</b>
            </span>
          </div>

          <!-- 对读：米质三则并进同一张表，数字才有参照，也省下一整块版面 -->
          <div class="stage-compare" v-gather="{ dir: 'up', fx: 'fly', delay: 120 }">
            <div class="compare-head">
              <p class="mono">米质对读 / IN COMPARISON</p>
              <p class="mono compare-legend">同一造、同一种做法下的常见差别 · 指标随品种与年份浮动</p>
            </div>
            <div class="compare-grid mono" role="table" aria-label="从化香米与常规籼米的常见差别">
              <div class="compare-row compare-row-head" role="row">
                <span role="columnheader">项目</span>
                <span role="columnheader">从化香米 · 丝苗型</span>
                <span role="columnheader">常规籼米</span>
              </div>
              <div v-for="row in compareRows" :key="row.item" class="compare-row" role="row">
                <span role="cell">{{ row.item }}</span>
                <span role="cell">{{ row.ours }}</span>
                <span role="cell">{{ row.theirs }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, ref } from 'vue'

const stages = [
  {
    name: '育苗', day: '01', title: '一切，从一场唤醒开始。',
    text: '精选的稻种浸水、催芽，再落入秧田。此时渺小的一点绿，已经带着整季收成的可能。',
    keyword: '浸种 / 催芽 / 秧田', observation: '芽齐、根壮，才经得起移栽。',
    works: ['浸种催芽，控温控水', '秧田整地，做畦落谷', '覆膜保温，防倒春寒'],
    image: '/images/seedling-bed.webp', alt: '秧田里整齐出土的嫩绿秧苗'
  },
  {
    name: '分蘖', day: '25', title: '一株秧，慢慢长成一丛。',
    text: '移栽后的秧苗在节上分出新茎。水层、光照与温度彼此配合，决定未来稻穗的数量。',
    keyword: '浅水 / 日照 / 新茎', observation: '不是越密越好，要留足生长空间。',
    works: ['移栽后浅水返青', '分蘖期追肥一次', '够苗后及时晒田'],
    image: '/images/origin-field.webp', alt: '水田中郁绿成丛的分蘖期水稻'
  },
  {
    name: '抽穗', day: '70', title: '稻花只开一小会儿。',
    text: '穗从叶鞘中抽出，不起眼的稻花陆续开放。田野最安静的时刻，却是籽粒形成的关键。',
    keyword: '抽穗 / 扬花 / 授粉', observation: '稻花微小，通常选择在上午开放。',
    works: ['保水护穗，不轻易断水', '看天防病，少动多察', '扬花期避开喷药'],
    image: '/images/rice-flower.webp', alt: '绿色稻穗上开放的细小稻花'
  },
  {
    name: '成熟', day: '105', title: '低头，是饱满留下的重量。',
    text: '灌浆让谷粒逐渐充实，绿色慢慢退场。农人看叶色、捏谷粒，等待水分与风味恰到好处。',
    keyword: '灌浆 / 转黄 / 适收', observation: '收得太早或太晚，都会影响米质。',
    works: ['灌浆期保持湿润', '八成黄时排水晒田', '看天抢晴，适期收割'],
    image: '/images/paddy-sunset.webp', alt: '夕阳下农人查看已经成熟的稻穗'
  },
  {
    name: '新米', day: '120', title: '田野的最后一章，是饭香。',
    text: '收割、干燥、碾磨之后，稻谷成为新米。恰当储存与烹煮，能让积蓄一季的风味完整留下。',
    keyword: '干燥 / 碾磨 / 储存', observation: '避光、密封，更要留住合适水分。',
    works: ['低温烘干，慢慢降水', '轻碾轻磨，少伤米粒', '避光密封，小份存放'],
    image: '/images/grain-macro.webp', alt: '双手捧着洁白饱满的新米'
  }
]

/* 02 卷对读表：把自家米放回同类里看 */
const compareRows = [
  { item: '粒形', ours: '细长，长宽比 3.2 以上', theirs: '中长，长宽比 2.6 上下' },
  { item: '垩白度', ours: '≤ 4.5%，白心少、断面透光', theirs: '8—12%，白心常见' },
  { item: '直链淀粉', ours: '15—18%，爽口不粘', theirs: '20% 上下，偏软' },
  { item: '胶稠度', ours: '60—70 mm，冷后不回生', theirs: '50 mm 上下，冷后易硬' },
  { item: '香气', ours: '蒸煮时有淡淡芋香', theirs: '基本无香' }
]

const activeStage = ref(0)
const currentStage = computed(() => stages[activeStage.value])
const stepStage = (direction) => {
  activeStage.value = (activeStage.value + direction + stages.length) % stages.length
  document.getElementById(`stage-tab-${activeStage.value}`)?.focus({ preventScroll: true })
}
</script>

<style scoped>
/* 章节骨架/卷脊共享样式在 Home.vue 以 :deep 提供（五卷共用一份）；本文件只放 02 卷自有样式。 */
/* ---------- 02 生长：纸段 ---------- */
.growth {
  position: relative;
  padding-block: var(--section-space);
  color: var(--ink);
  /* 去掉顶部那层大半径径向晕：在纯纸上会显出可见圆盘边界，压住标题；
     改用 .growth::before 的两团卷角气晕，缓慢漂移又有呼吸 */
  background: linear-gradient(180deg, var(--paper), var(--paper-warm) 52%, var(--paper));
  border-block: 1px solid var(--line);
  overflow: hidden;
}
/* 卷内气韵：田青与赭金两道斜向气带，缓慢来去（线性渐变，无圆心） */
.growth::before {
  content: "";
  position: absolute; inset: -2%;
  z-index: 0;
  pointer-events: none;
  background:
    linear-gradient(112deg,
      rgba(91, 115, 83, .075) 0%,
      rgba(91, 115, 83, .025) 24%,
      transparent 44%,
      transparent 58%,
      rgba(154, 118, 53, .03) 78%,
      rgba(154, 118, 53, .075) 100%);
  animation: aura-drift 27s ease-in-out infinite alternate-reverse;
}
.growth-ridge {
  position: absolute; left: 0; right: 0; top: 0; height: 96px;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='900' height='96' viewBox='0 0 900 96' preserveAspectRatio='none'%3E%3Cpath d='M0 96 L0 70 L64 44 L120 64 L182 30 L248 62 L312 24 L378 56 L442 36 L508 66 L566 28 L630 56 L696 22 L760 54 L824 34 L874 58 L900 44 L900 96 Z' fill='rgba(33,31,25,0.05)'/%3E%3C/svg%3E");
  background-size: 100% 100%;
  pointer-events: none;
}
.growth::after {
  content: "生"; position: absolute; right: -20px; bottom: -60px;
  font-family: var(--callig); font-size: 240px; line-height: 1;
  color: rgba(33, 31, 25, .05);
  pointer-events: none;
}
.growth-heading { margin-bottom: clamp(10px, 1.3vw, 16px); }
.growth-heading h2 {
  margin: 0; font-weight: 400;
  font-size: clamp(31px, 3.6vw, 50px);
  line-height: 1.12; letter-spacing: .03em;
  color: var(--ink-strong);
}
.growth-heading p { margin: 8px 0 0; max-width: 520px; color: var(--ink-3); font-size: 12.5px; }

.stage-tabs {
  display: grid; grid-template-columns: repeat(5, 1fr);
  border: 1px solid var(--line-strong);
  background: rgba(33, 31, 25, .03);
}
.stage-tabs button {
  position: relative;
  display: flex; align-items: center; justify-content: center; gap: 10px;
  min-height: 42px; padding: 0 12px;
  border: 0; background: transparent;
  color: var(--ink-3);
  font-family: var(--sans); font-size: 13px; letter-spacing: .1em;
  cursor: pointer;
  transition: color var(--dur-fast), background var(--dur-fast);
}
.stage-tabs button + button { border-left: 1px solid var(--line); }
.stage-tabs button::after {
  content: ""; position: absolute; left: 14px; right: 14px; bottom: 0;
  height: 2px; background: linear-gradient(90deg, var(--cinnabar), var(--gold));
  transform: scaleX(0); transform-origin: left;
  transition: transform var(--dur-base) var(--ease-brush);
}
.stage-tabs button:hover { color: var(--ink); background: rgba(33, 31, 25, .05); }
.stage-tabs button.active { color: var(--gold); font-weight: 600; }
.stage-tabs button.active::after { transform: scaleX(1); }

.stage-panel {
  display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1.14fr);
  gap: clamp(24px, 3vw, 56px);
  margin-top: clamp(14px, 1.8vw, 20px);
  align-items: stretch;
}
.stage-copy { animation: ink-fade-up .5s var(--ease-out) both; }
.stage-day { color: var(--gold); font-size: 12px; font-weight: 600; letter-spacing: .18em; }
.stage-copy h3 { margin: 10px 0 10px; font-weight: 400; font-size: clamp(22px, 2.2vw, 34px); line-height: 1.32; color: var(--ink-strong); }
.stage-copy p { margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 13px; line-height: 1.8; }
.stage-copy dl { display: grid; gap: 4px; margin: 12px 0 0; }
.stage-copy dl div { display: flex; gap: 14px; padding: 7px 0 0; border-top: 1px dashed var(--line-strong); }
.stage-copy dt { flex: none; width: 76px; color: var(--gold); font-size: 10px; letter-spacing: .12em; }
.stage-copy dd { margin: 0; color: var(--ink); font-size: 12.5px; }
.stage-controls { display: flex; align-items: center; gap: 18px; margin-top: 12px; }

/* 这一段的农事：三条素排，补住文案区下方的空档 */
.stage-works {
  margin: 12px 0 0; padding: 10px 0 0;
  border-top: 1px dashed var(--line-strong);
  list-style: none;
  display: flex; flex-direction: column; gap: 3px;
}
.stage-works li {
  display: grid; grid-template-columns: 44px 1fr;
  gap: 12px; align-items: baseline;
  color: var(--ink-3); font-family: var(--serif); font-size: 12.5px; line-height: 1.5;
}
.stage-works .mono { color: var(--green); font-size: 10px; letter-spacing: .16em; }
.stage-controls button {
  width: 40px; height: 40px;
  border: 1px solid var(--line-strong); border-radius: 50%;
  background: transparent; color: var(--ink);
  cursor: pointer; font-size: 16px;
  transition: background-color var(--dur-fast), border-color var(--dur-fast), color var(--dur-fast);
}
.stage-controls button:hover { border-color: var(--ink); background: rgba(33, 31, 25, .06); }
.stage-controls span { color: var(--muted); font-size: 11px; }

/* 图版按固定比例裁切：图片自身的长宽比不再决定整块面板的高度 */
.stage-media { position: relative; margin: 0; aspect-ratio: 16 / 9; max-height: 36vh; overflow: hidden; box-shadow: var(--shadow-soft); border: 1px solid var(--line); }
.stage-media img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; filter: grayscale(.05) sepia(.04) saturate(1.05) brightness(1.01); background: linear-gradient(135deg, #efe3c2, #e2d3ac); transition: transform 1.2s var(--ease-out), filter .8s; }
.stage-media:hover img { transform: scale(1.03); filter: grayscale(0) saturate(1.1) brightness(1.02); }
.stage-wash { position: absolute; inset: 0; pointer-events: none; background: linear-gradient(180deg, rgba(23, 22, 16, .08), transparent 40%, rgba(23, 22, 16, .3)); }
.stage-media figcaption { position: absolute; right: 16px; bottom: 14px; z-index: 2; padding: 5px 9px; background: rgba(23, 22, 16, .82); color: rgba(250, 246, 234, .85); font-size: 9px; letter-spacing: .14em; }
.stage-image-enter-active, .stage-image-leave-active { transition: opacity .46s var(--ease-out), filter .46s, transform .46s; }
.stage-image-enter-from { opacity: 0; filter: blur(12px); transform: scale(1.03); }
.stage-image-leave-to { opacity: 0; filter: blur(6px); }

/* 120 天刻度：把五个农时串成一条时间尺 */
.stage-scale {
  display: grid; grid-template-columns: repeat(5, 1fr);
  gap: clamp(8px, 1.2vw, 18px);
  margin-top: clamp(10px, 1.2vw, 16px);
  color: var(--ink-3);
  font-size: 11px; letter-spacing: .12em;
}
.stage-scale span { display: flex; align-items: center; gap: 9px; }
.stage-scale i {
  flex: 1; height: 1px; background: var(--line-strong);
  transition: background var(--dur-fast);
}
.stage-scale b { flex: none; font-weight: 400; }
.stage-scale span.on { color: var(--gold); }
.stage-scale span.on i { background: var(--cinnabar); }

/* 对读表：自家米放回同类里，数字才有参照（米质三则并在这里） */
.stage-compare { margin-top: clamp(12px, 1.4vw, 18px); }
.compare-head { display: flex; align-items: baseline; justify-content: space-between; gap: 16px; flex-wrap: wrap; margin-bottom: 4px; }
.compare-head p { margin: 0; color: var(--gold-ink); font-size: 9.5px; letter-spacing: .18em; }
.compare-head .compare-legend { color: var(--muted); letter-spacing: .06em; }
.compare-grid { border-top: 1px solid var(--line); }
.compare-row {
  display: grid; grid-template-columns: 96px minmax(0, 1.16fr) minmax(0, 1fr);
  gap: clamp(10px, 1.6vw, 26px);
  align-items: baseline;
  padding: 4px 0;
  border-bottom: 1px solid var(--line);
  color: var(--ink-3);
  font-size: 11px; line-height: 1.6; letter-spacing: .02em;
}
.compare-row span:first-child { color: var(--muted); letter-spacing: .14em; }
.compare-row span:nth-child(2) { color: var(--ink); }
/* 从化这一列用稻青压一道竖线，视线一眼落在自己这一行 */
.compare-row span:nth-child(2) { position: relative; padding-left: 14px; }
.compare-row span:nth-child(2)::before {
  content: ""; position: absolute; left: 0; top: .2em; bottom: .2em;
  width: 1px; background: var(--green); opacity: .45;
}
.compare-row-head { color: var(--muted); font-size: 9.5px; letter-spacing: .16em; padding-bottom: 8px; }
.compare-row-head span:nth-child(2) { color: var(--green); }
.compare-row-head span:nth-child(2)::before { opacity: 1; }

/* 一卷一屏（原 Home.vue 同名段，本卷一份）：段内 flex 居中，窄屏/超长时允许变高 */
.growth {
  --screen-pad: clamp(32px, 4.4vh, 52px);
  display: flex;
  align-items: center;
  min-height: 100vh;
  min-height: 100svh;
  padding-block: var(--screen-pad);
}
.growth > .section-shell { width: 100%; }

@keyframes aura-drift {
  0% { transform: translate3d(-1.8%, 1.2%, 0) scale(1); opacity: .78; }
  50% { opacity: 1; }
  100% { transform: translate3d(1.8%, -1.4%, 0) scale(1.07); opacity: .88; }
}

/* 气韵伪元素在正文之上；把卷内两块正文提到 1 层（原 Home.vue 卷内气韵段） */
.growth .chapter-head, .growth .chapter-body { position: relative; z-index: 1; }

@media (prefers-reduced-motion: reduce) {
  .growth::before { animation: none; }
}

/* 响应式（原 Home.vue 响应式段中 02 卷部分） */
@media (max-width: 1100px) {
  .stage-panel { gap: 24px; }
  .stage-media { aspect-ratio: 16 / 10; max-height: 34vh; }
}
@media (max-width: 760px) {
  .stage-tabs button { padding: 0 6px; font-size: 11px; gap: 6px; }
  .stage-panel { grid-template-columns: 1fr; }
  .stage-media { aspect-ratio: 16 / 9; max-height: none; }
  .growth::after { font-size: 150px; right: -18px; bottom: -30px; }
}
@media (max-width: 560px) {
  .stage-tabs button span { display: none; }
}

/* ===== 3D 增强：抽穗阶梯 / 刻度生长 / 图版金泽 ===== */
.stage-tabs button { transition: transform .4s var(--ease-out), color .25s, background .25s, box-shadow .4s; }
.stage-tabs button:nth-child(2) { transform: translateY(-3px); }
.stage-tabs button:nth-child(3) { transform: translateY(-6px); }
.stage-tabs button:nth-child(4) { transform: translateY(-9px); }
.stage-tabs button:nth-child(5) { transform: translateY(-12px); }
.stage-tabs button:hover { transform: translateY(-14px); }
.stage-tabs button.active {
  background: linear-gradient(180deg, rgba(208,165,95,.22), rgba(208,165,95,.06));
  box-shadow: 0 14px 22px -12px rgba(140,100,30,.6), inset 0 1px 0 rgba(255,244,214,.7);
  text-shadow: 0 0 14px rgba(208,165,95,.55);
}
.stage-scale i { transition: background .4s, box-shadow .4s, height .4s; }
.stage-scale span.on i {
  height: 3px; border-radius: 2px;
  background: linear-gradient(90deg, #8fb573, #d0a55f, #e8c476);
  box-shadow: 0 0 12px rgba(208,165,95,.65);
}
.stage-scale span.on b { text-shadow: 0 0 12px rgba(208,165,95,.6); }
.stage-media::after {
  content: ""; position: absolute; top: -20%; bottom: -20%; left: -45%; width: 34%;
  background: linear-gradient(100deg, transparent, rgba(255,236,190,.34), transparent);
  transform: skewX(-16deg); pointer-events: none; z-index: 3;
  transition: left 1s var(--ease-out);
}
.stage-media:hover::after { left: 118%; }
.stage-day { text-shadow: 0 0 16px rgba(208,165,95,.5); }
.compare-row { transition: transform .35s var(--ease-out), background .35s; }
.compare-row:not(.compare-row-head):hover {
  transform: perspective(800px) rotateX(2.5deg) translateY(-2px);
  background: rgba(208,165,95,.07);
}
.stage-controls button { transition: transform .3s var(--ease-out), border-color .25s, background .25s, box-shadow .3s; }
.stage-controls button:hover { transform: translateY(-3px); box-shadow: 0 10px 18px -10px rgba(74,54,18,.55); }
@media (prefers-reduced-motion: reduce) {
  .stage-tabs button, .stage-tabs button:hover { transform: none; }
  .stage-media::after { display: none; }
  .compare-row:hover, .stage-controls button:hover { transform: none; }
}

</style>
