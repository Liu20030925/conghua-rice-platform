<template>
  <!-- ================= 卷首 ================= -->
  <section ref="heroEl" class="hero" aria-labelledby="hero-title" @pointermove="onHeroMove" @pointerleave="onHeroLeave">
    <!-- 开场动画重播：钉在卷首右上角的印章式按钮，刻度盘反向双旋 + 朱砂弧 -->
    <button class="intro-replay" type="button" @click="$emit('replay')" aria-label="重播开场动画" title="重播开场动画">
      <span class="ir-dial" aria-hidden="true">
        <svg class="ir-ring ir-ticks" viewBox="0 0 48 48">
          <circle cx="24" cy="24" r="21" />
        </svg>
        <svg class="ir-ring ir-arcs" viewBox="0 0 48 48">
          <circle cx="24" cy="24" r="21" />
        </svg>
        <span class="ir-glyph">↻</span>
      </span>
      <span class="ir-label">
        <b class="font-callig">重播开场</b>
        <i class="mono">REPLAY INTRO</i>
      </span>
    </button>

    <div class="hero-scroll">
      <span class="scroll-axis axis-top" aria-hidden="true"></span>
      <span class="scroll-axis axis-bottom" aria-hidden="true"></span>

      <div class="hero-copy">
        <div class="hero-kicker hero-enter enter-1 mono">
          <span>稻 · 光 · 计 划</span>
          <i class="kicker-rule" aria-hidden="true"></i>
          <span>INK SCROLL / 卷 一</span>
          <i class="live-dot" aria-hidden="true"></i>
        </div>

        <h1 id="hero-title" class="hero-title hero-enter enter-2 font-callig">
          <span class="title-line line-one">一米，</span>
          <span class="title-line line-two">一世界。</span>
        </h1>

        <div class="hero-intro hero-enter enter-3">
          <p>在北回归线上，读取一粒米的一百二十天。<br>关于水土、农时，也关于一碗饭为何值得认真对待。</p>
          <div class="hero-actions">
            <button class="pulse-button" type="button" @click="$emit('enter')">
              展卷入田 <span aria-hidden="true">↘</span>
            </button>
            <router-link class="ghost-link" to="/map">
              去看田埂 <span aria-hidden="true">→</span>
            </router-link>
          </div>
        </div>

        <div class="hero-coordinate hero-enter enter-4 mono">
          <span><b><span class="coord-num" data-to="23">23</span>°<span class="coord-num" data-to="26">26</span>′</b>北回归线穿境</span>
          <span><b><span class="coord-num" data-to="120">120</span></b>天，从秧苗到新米</span>
          <span><b>壹</b>本期田野观察</span>
        </div>
      </div>

      <figure class="hero-media hero-enter enter-2">
        <figure class="media-mount shape-torn" v-tilt="{ max: 7, base: -0.5, lift: 6 }">
          <!-- 真实照片 + WebGL 景深 3D：照片只作纹理，DOM 无 img；
               开场期间暂停渲染 -->
          <HeroField :paused="paused" />
          <figcaption class="mono" data-depth style="--depth:34px">
            <span>画心 · 田野封面</span>
            <span>流溪河上游 / 晚造稻田</span>
          </figcaption>
        </figure>
        <span class="hero-seal font-callig" aria-hidden="true">稻香</span>
        <span class="hero-folio mono" aria-hidden="true">二〇二六 · 秋</span>
      </figure>
    </div>
  </section>
</template>

<script setup>
import { defineAsyncComponent, ref } from 'vue'
const HeroField = defineAsyncComponent(() => import('../HeroField.vue'))

/* paused = 首页开场是否正在播放（Home 的 showIntro）：开场期间暂停卷首稻田渲染，
   避免与开场双 WebGL 同跑。replay 重播开场，enter 展卷入田（滚到档案卷）。 */
defineProps({ paused: { type: Boolean, default: false } })
defineEmits(['replay', 'enter'])

/* 卷首多层视差：指针位置写成 --mx/--my（-1..1），题字/文案/画心/印章各按
   不同深度错层移动，CSS transition 做阻尼。减少动态或触屏时不挂效果。 */
const heroEl = ref(null)
const heroParallax = window.matchMedia('(pointer: fine)').matches &&
  !window.matchMedia('(prefers-reduced-motion: reduce)').matches
const onHeroMove = (e) => {
  if (!heroParallax || !heroEl.value) return
  const r = heroEl.value.getBoundingClientRect()
  const mx = ((e.clientX - r.left) / r.width - 0.5) * 2
  const my = ((e.clientY - r.top) / r.height - 0.5) * 2
  heroEl.value.style.setProperty('--mx', mx.toFixed(3))
  heroEl.value.style.setProperty('--my', my.toFixed(3))
}
const onHeroLeave = () => {
  if (!heroEl.value) return
  heroEl.value.style.setProperty('--mx', '0')
  heroEl.value.style.setProperty('--my', '0')
}
</script>

<style scoped>
/* ---------- 卷首 ---------- */
.hero { position: relative; min-height: 94vh; display: flex; padding: clamp(76px, 9vh, 120px) var(--page-pad) 48px; }

/* 重播开场：卷首右上角的墨底印章按钮。金线刻度盘双环反向慢旋 + 朱砂弧，
   悬停时暖光自盘心漫开、弧线加粗，入场后有一次扫光提示。 */
.intro-replay {
  position: absolute;
  top: clamp(10px, 1.8vh, 20px);
  right: var(--page-pad);
  z-index: 6;
  isolation: isolate;
  overflow: hidden;
  display: inline-flex; align-items: center; gap: 13px;
  padding: 8px 24px 8px 9px;
  border: 1px solid rgba(198, 160, 100, .42);
  border-radius: 999px;
  background: linear-gradient(152deg, #2e2820 0%, #1b1710 62%, #0f0d09 100%);
  color: #f6efdf;
  cursor: pointer;
  box-shadow:
    0 1px 0 rgba(255, 244, 220, .16) inset,
    0 0 0 1px rgba(0, 0, 0, .28),
    0 20px 38px -24px rgba(24, 20, 14, .95);
  animation: ir-in 560ms var(--ease-out) .9s both;
  transition: transform 240ms var(--ease-out), box-shadow 240ms var(--ease-out), border-color 240ms;
}
/* 暖光：悬停时自盘心向文字方向漫开 */
.intro-replay::before {
  content: "";
  position: absolute; inset: 0; z-index: -1;
  border-radius: inherit;
  background: radial-gradient(70% 140% at 18% 50%, rgba(201, 96, 58, .55) 0%, rgba(201, 96, 58, 0) 68%);
  opacity: 0;
  transition: opacity 320ms var(--ease-out);
}
/* 入场后一次扫光：只跑一遍，不常驻 */
.intro-replay::after {
  content: "";
  position: absolute; top: -30%; bottom: -30%; left: -40%;
  width: 34%;
  background: linear-gradient(100deg, transparent, rgba(255, 240, 208, .34), transparent);
  transform: skewX(-18deg);
  opacity: 0;
  pointer-events: none;
  animation: ir-sweep 900ms var(--ease-out) 1.7s 1 both;
}
.intro-replay:hover {
  border-color: rgba(226, 138, 96, .8);
  transform: translateY(-2px);
  box-shadow:
    0 1px 0 rgba(255, 244, 220, .22) inset,
    0 0 0 1px rgba(0, 0, 0, .3),
    0 26px 44px -24px rgba(24, 20, 14, 1),
    0 0 22px -6px rgba(201, 96, 58, .55);
}
.intro-replay:hover::before { opacity: 1; }
.intro-replay:active { transform: translateY(0) scale(.985); }
.intro-replay:focus-visible { outline: 2px solid #e2b877; outline-offset: 3px; }

.ir-dial { position: relative; display: grid; place-items: center; flex: none; width: 42px; height: 42px; }
.ir-ring { position: absolute; inset: 0; width: 100%; height: 100%; }
.ir-ring circle { fill: none; transform-origin: 24px 24px; }
/* 外圈：细密刻度，慢转 */
.ir-ticks { animation: ir-spin 26s linear infinite; }
.ir-ticks circle {
  stroke: rgba(226, 190, 132, .5);
  stroke-width: 2;
  stroke-dasharray: 1 7.4;
  stroke-linecap: round;
  transition: stroke 280ms;
}
/* 内圈：朱砂弧，反向转得更快 */
.ir-arcs { animation: ir-spin 9s linear infinite reverse; }
.ir-arcs circle {
  stroke: #d9583a;
  stroke-width: 1.8;
  stroke-dasharray: 26 106;
  stroke-linecap: round;
  filter: drop-shadow(0 0 3px rgba(217, 88, 58, .55));
  transition: stroke-width 280ms var(--ease-out), stroke 280ms;
}
.intro-replay:hover .ir-ticks circle { stroke: rgba(244, 214, 160, .85); }
.intro-replay:hover .ir-arcs circle { stroke-width: 2.6; stroke: #f0703f; }
.ir-glyph {
  position: relative; z-index: 1;
  font-family: var(--sans); font-size: 18px; line-height: 1;
  color: #f3c9a2;
  transition: color 260ms, transform 460ms var(--ease-out);
}
.intro-replay:hover .ir-glyph { color: #ffd7b0; transform: rotate(-180deg); }

.ir-label { display: flex; flex-direction: column; align-items: flex-start; gap: 4px; line-height: 1.05; text-align: left; }
.ir-label b {
  font-family: var(--callig); font-weight: 400;
  font-size: 17px; letter-spacing: .16em;
  color: #f8f1e0;
  text-shadow: 0 1px 6px rgba(0, 0, 0, .45);
  transition: color 260ms;
}
.ir-label i {
  font-style: normal;
  font-size: 8px; letter-spacing: .26em;
  color: rgba(240, 224, 194, .5);
  transition: color 260ms;
}
.intro-replay:hover .ir-label b { color: #fffaf0; }
.intro-replay:hover .ir-label i { color: rgba(255, 214, 176, .78); }

@keyframes ir-spin { to { transform: rotate(360deg); } }
@keyframes ir-in {
  from { opacity: 0; transform: translateY(-14px) scale(.9); }
  60% { opacity: 1; }
  to { opacity: 1; transform: none; }
}
@keyframes ir-sweep {
  0% { left: -40%; opacity: 0; }
  18% { opacity: 1; }
  70% { opacity: .9; }
  100% { left: 112%; opacity: 0; }
}

.hero-scroll {
  position: relative; flex: 1;
  display: grid;
  grid-template-columns: minmax(0, 5fr) minmax(0, 7fr);
  gap: clamp(24px, 3vw, 52px);
  align-items: center;
  padding: 34px clamp(20px, 2.6vw, 46px);
}
/* 上下卷轴：细墨线 + 两端轴头 */
.scroll-axis { position: absolute; left: 0; right: 0; height: 1px; background: linear-gradient(90deg, transparent, var(--ink-40) 12%, var(--ink-40) 88%, transparent); }
.scroll-axis::before, .scroll-axis::after {
  content: ""; position: absolute; top: -3px;
  width: 7px; height: 7px;
  background: var(--ink);
  border-radius: 1px;
}
.scroll-axis::before { left: 0; }
.scroll-axis::after { right: 0; }
.axis-top { top: 0; }
.axis-bottom { bottom: 0; }

.hero-copy { display: flex; flex-direction: column; align-items: flex-start; position: relative; z-index: 1; }
.hero-kicker {
  display: flex; align-items: center; gap: 14px; flex-wrap: wrap;
  color: var(--muted); font-size: 10px; letter-spacing: .2em;
}
.hero-kicker span:first-child { color: var(--cinnabar-deep); font-family: var(--serif); letter-spacing: .3em; }
.kicker-rule { width: 34px; height: 1px; background: var(--ink-40); }
.live-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--green); box-shadow: 0 0 0 3px rgba(91, 115, 83, .18); }

/* 匾额式书法题字 */
.hero-title {
  margin: clamp(24px, 4vh, 48px) 0 0;
  font-weight: 400;
  font-size: clamp(64px, 8.4vw, 138px);
  line-height: .92;
  letter-spacing: .02em;
  color: var(--ink-strong);
  animation: clip-reveal 1.1s var(--ease-brush) both;
  position: relative;
}
.hero-title::after {
  content: "";
  position: absolute;
  left: -.08em; top: 54%;
  width: 1.15em; height: .82em;
  background: radial-gradient(ellipse at center, rgba(33, 31, 25, .075), transparent 68%);
  filter: blur(10px);
  z-index: -1;
  pointer-events: none;
}
.title-line { display: block; white-space: nowrap; }
.line-two { margin-left: clamp(16px, 3vw, 58px); color: var(--ink); }
.line-two::after { content: "。"; color: var(--cinnabar); font-size: .55em; }

.hero-intro { margin-top: clamp(22px, 3.4vh, 42px); max-width: 430px; }
.hero-intro p { margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 15px; line-height: 2.05; }
.hero-intro p::first-letter { color: var(--cinnabar-deep); font-family: var(--callig); font-size: 22px; }
.hero-actions { display: flex; align-items: center; gap: 28px; margin-top: 32px; flex-wrap: wrap; }

/* 主按钮：纸底墨框，悬停墨自下浸上 */
.pulse-button {
  position: relative;
  isolation: isolate;
  overflow: hidden;
  display: inline-flex; align-items: center; gap: 14px;
  min-height: 54px; padding: 0 28px;
  border: 1px solid var(--ink);
  border-radius: 2px;
  background: var(--paper-warm);
  color: var(--ink);
  font-family: var(--sans); font-size: 14px; letter-spacing: .1em;
  cursor: pointer;
  box-shadow: 0 1px 0 rgba(33, 31, 25, .18);
  transition: color .28s ease, transform var(--dur-fast), box-shadow var(--dur-fast);
}
.pulse-button::before {
  content: "";
  position: absolute; inset: 0; z-index: -1;
  background: var(--ink);
  transform: scaleY(0);
  transform-origin: center bottom;
  transition: transform .46s var(--ease-brush);
}
.pulse-button:hover { color: var(--paper-warm); transform: translateY(-1px); box-shadow: var(--shadow-hover); }
.pulse-button:hover::before { transform: scaleY(1); }
.pulse-button:active { transform: translateY(0); }
.ghost-link {
  display: inline-flex; gap: 24px; align-items: center;
  min-height: 48px;
  border-bottom: 1px solid var(--line-strong);
  color: var(--ink-2); font-size: 14px;
  transition: gap var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast);
}
.ghost-link:hover { gap: 36px; color: var(--green-deep); border-color: var(--green); }

.hero-coordinate {
  display: flex; gap: clamp(18px, 2.6vw, 44px); flex-wrap: wrap;
  margin-top: clamp(28px, 4.6vh, 54px);
  padding-top: 18px;
  border-top: 1px solid var(--line-strong);
  color: var(--muted); font-size: 11px; letter-spacing: .06em;
}
.hero-coordinate b {
  margin-right: 8px;
  color: var(--cinnabar-deep);
  font-family: var(--serif); font-weight: 600; font-size: 15px;
}

/* 画心：照片裱在纸本上，略作水墨设色（撕边后由外层投影） */
.hero-media { position: relative; margin: 0; z-index: 2; filter: drop-shadow(0 20px 26px rgba(33, 31, 25, .26)); }
.media-mount {
  position: relative;
  margin: 0;
  height: clamp(480px, 74vh, 800px);
  padding: 13px 13px 46px;
  background:
    linear-gradient(180deg, rgba(255, 253, 246, .92), rgba(250, 246, 234, .98));
  border: 1px solid var(--line-strong);
  box-shadow:
    0 1px 0 rgba(255, 253, 246, .8) inset,
    0 2px 0 rgba(33, 31, 25, .06),
    0 26px 50px -32px rgba(33, 31, 25, .6);
  transform: rotate(-.5deg);
  transition: transform .5s var(--ease-brush), box-shadow .5s;
}
.hero-media:hover .media-mount { box-shadow: 0 34px 60px -32px rgba(33, 31, 25, .65); }
.media-mount figcaption {
  position: absolute; left: 26px; right: 26px; bottom: 22px;
  display: flex; justify-content: space-between; gap: 12px;
  color: var(--muted); font-size: 9px; letter-spacing: .14em;
}
.media-mount figcaption span:first-child { color: var(--cinnabar-deep); letter-spacing: .2em; }

/* 朱砂方印：稻香 */
.hero-seal {
  position: absolute;
  right: -22px; top: -26px;
  width: 82px; height: 82px;
  display: grid; place-items: center;
  writing-mode: vertical-rl;
  border: 2px solid var(--cinnabar);
  border-radius: 3px;
  background: rgba(250, 246, 234, .86);
  color: var(--cinnabar-deep);
  font-size: 26px; line-height: 1.05; letter-spacing: .08em;
  transform: rotate(3deg);
  box-shadow: inset 0 0 0 2px var(--paper), inset 0 0 0 4px rgba(166, 51, 31, .7);
  animation: seal-fall .6s var(--ease-out) .8s both;
  z-index: 3;
}
@keyframes seal-fall {
  0% { opacity: 0; transform: scale(1.7) rotate(-8deg); filter: blur(4px); }
  62% { opacity: 1; transform: scale(.94) rotate(4deg); filter: blur(0); }
  100% { opacity: .92; transform: scale(1) rotate(3deg); }
}
.hero-folio { position: absolute; right: 4px; bottom: -24px; color: var(--paper-muted); font-size: 9px; letter-spacing: .18em; }

.hero-enter { opacity: 0; animation: rise-in 260ms var(--ease-out) forwards; }
.enter-1 { animation-delay: 0ms; }
.enter-2 { animation-delay: 20ms; }
.enter-3 { animation-delay: 40ms; }
.enter-4 { animation-delay: 40ms; }

/* 卷首多层视差：用独立的 translate 属性与入场动画/倾斜 transform 叠加，互不覆盖。
   题字逆指针退、画心顺指针进、印章浮得最靠前，transition 做阻尼。 */
.hero { --mx: 0; --my: 0; }
.line-one, .line-two, .hero-intro, .hero-coordinate, .hero-media, .hero-seal {
  transition: translate .8s var(--ease-out);
}
.line-one { translate: calc(var(--mx) * -14px) calc(var(--my) * -8px); }
.line-two { translate: calc(var(--mx) * -24px) calc(var(--my) * -13px); }
.hero-intro { translate: calc(var(--mx) * -6px) calc(var(--my) * -4px); }
.hero-coordinate { translate: calc(var(--mx) * -4px) calc(var(--my) * -3px); }
.hero-media { translate: calc(var(--mx) * 16px) calc(var(--my) * 10px); }
.hero-seal { translate: calc(var(--mx) * 30px) calc(var(--my) * 18px); }

@media (prefers-reduced-motion: reduce) {
  .line-one, .line-two, .hero-intro, .hero-coordinate, .hero-media, .hero-seal {
    translate: none; transition: none;
  }
  .hero-enter { animation: none; opacity: 1; }
  .intro-replay { animation: none; }
  .intro-replay::after { display: none; }
  .ir-ring { animation: none; }
  .intro-replay:hover .ir-glyph { transform: none; }
}

/* 响应式（原 Home.vue 响应式段中卷首部分） */
@media (max-width: 1100px) {
  .hero { min-height: auto; padding-top: 46px; }
  .hero-scroll { grid-template-columns: 1fr; gap: 38px; padding: 26px 0; }
  .hero-media { width: 100%; }
  .media-mount { height: clamp(380px, 58vh, 600px); }
}
@media (max-width: 760px) {
  .hero-title { font-size: clamp(58px, 17vw, 96px); }
  .media-mount { height: clamp(300px, 48vh, 460px); padding: 9px 9px 40px; }
  /* 窄屏：按钮收成紧凑胶囊，英文副标省掉，别和题字抢地方 */
  .intro-replay { gap: 9px; padding: 6px 15px 6px 6px; top: 8px; }
  .ir-dial { width: 34px; height: 34px; }
  .ir-glyph { font-size: 15px; }
  .ir-label b { font-size: 14px; letter-spacing: .1em; }
  .ir-label i { display: none; }
  .line-two { margin-left: 12px; }
  .hero-seal { width: 62px; height: 62px; font-size: 20px; right: -10px; top: -14px; }
}
@media (max-width: 560px) {
  .hero { padding-top: 38px; }
  .hero-coordinate { gap: 14px; }
  .hero-folio { display: none; }
}

/* ===== 3D 增强：金尘漂移 / 印章呼吸 / 画心金泽 / 题字景深 ===== */
.hero::before {
  content: ""; position: absolute; inset: 0; z-index: 0; pointer-events: none;
  background-image:
    radial-gradient(circle, rgba(208,165,95,.5) 1.4px, transparent 1.9px),
    radial-gradient(circle, rgba(201,180,88,.4) 1px, transparent 1.5px),
    radial-gradient(circle, rgba(143,181,115,.35) 1.2px, transparent 1.7px);
  background-size: 190px 230px, 260px 310px, 340px 280px;
  background-position: 12% 20%, 68% 8%, 40% 72%;
  animation: hero-dust 26s linear infinite;
  opacity: .55;
}
@keyframes hero-dust {
  from { background-position: 12% 20%, 68% 8%, 40% 72%; }
  to { background-position: 12% -80%, 68% -92%, 40% -28%; }
}
.hero-title { text-shadow: 0 2px 0 rgba(250,246,234,.9), 0 14px 28px rgba(74,54,18,.22), 0 34px 54px rgba(74,54,18,.14); }
.live-dot { animation: live-pulse 2.6s ease-in-out infinite; }
@keyframes live-pulse {
  0%,100% { box-shadow: 0 0 0 3px rgba(91,115,83,.18), 0 0 0 0 rgba(91,115,83,.35); }
  50% { box-shadow: 0 0 0 3px rgba(91,115,83,.12), 0 0 0 9px rgba(91,115,83,0); }
}
.hero-seal { animation: seal-fall .6s var(--ease-out) .8s both, seal-breathe 4.2s ease-in-out 1.6s infinite; }
@keyframes seal-breathe {
  0%,100% { box-shadow: inset 0 0 0 2px var(--paper), inset 0 0 0 4px rgba(166,51,31,.7), 0 0 0 0 rgba(166,51,31,0); }
  50% { box-shadow: inset 0 0 0 2px var(--paper), inset 0 0 0 4px rgba(166,51,31,.85), 0 10px 26px -8px rgba(166,51,31,.55); }
}
.media-mount { overflow: hidden; }
.media-mount::after {
  content: ""; position: absolute; top: -20%; bottom: -20%; left: -45%; width: 36%;
  background: linear-gradient(100deg, transparent, rgba(255,236,190,.42), transparent);
  transform: skewX(-16deg); pointer-events: none; z-index: 3;
  transition: left 1.1s var(--ease-out);
}
.hero-media:hover .media-mount::after { left: 118%; }
.hero-coordinate b { text-shadow: 0 0 14px rgba(208,165,95,.45); }
.pulse-button span { display: inline-block; animation: enter-bob 2.2s ease-in-out infinite; }
@keyframes enter-bob { 0%,100% { transform: translate(0,0); } 50% { transform: translate(2px,3px); } }
.scroll-axis { overflow: visible; }
.axis-bottom::after { animation: axis-glow 3.4s ease-in-out infinite; }
@keyframes axis-glow { 0%,100% { box-shadow: 0 0 0 0 rgba(208,165,95,0); } 50% { box-shadow: 0 0 12px 2px rgba(208,165,95,.65); } }
@media (prefers-reduced-motion: reduce) {
  .hero::before, .live-dot, .pulse-button span, .axis-bottom::after { animation: none; }
  .hero-seal { animation: none; opacity: .92; }
  .media-mount::after { display: none; }
}


/* 首页按钮明显化（只改首页，不动导航） */
.pulse-button {
  min-height: 58px; padding: 0 34px;
  border: 2px solid #22381f; border-radius: 999px;
  background: linear-gradient(180deg, #3d5a3a, #2c4529);
  color: #f7efda;
  font-size: 15px; font-weight: 700; letter-spacing: .14em;
  box-shadow: 0 5px 0 #1b2c19, 0 20px 30px -16px rgba(34, 56, 31, .65);
  transition: transform .22s var(--ease-out), box-shadow .22s, background .22s;
}
.pulse-button::before { display: none; }
.pulse-button:hover {
  color: #fff8e2;
  transform: translateY(-3px);
  background: linear-gradient(180deg, #46663f, #33502e);
  box-shadow: 0 8px 0 #1b2c19, 0 26px 36px -16px rgba(34, 56, 31, .7);
}
.pulse-button:active { transform: translateY(2px); box-shadow: 0 2px 0 #1b2c19; }
.pulse-button:focus-visible { outline: 3px solid var(--cinnabar); outline-offset: 3px; }
.ghost-link {
  display: inline-flex; align-items: center; gap: 10px;
  min-height: 58px; padding: 0 28px;
  border: 2px solid rgba(120, 92, 40, .65); border-radius: 999px;
  background: linear-gradient(180deg, #fffdf6, #f3ead3);
  color: var(--ink);
  font-size: 15px; font-weight: 700; letter-spacing: .1em;
  box-shadow: 0 5px 0 rgba(120, 92, 40, .4), 0 18px 26px -16px rgba(88, 64, 20, .55);
  transition: transform .22s var(--ease-out), box-shadow .22s, border-color .22s;
}
.ghost-link:hover {
  transform: translateY(-3px);
  border-color: var(--gold-ink);
  box-shadow: 0 8px 0 rgba(120, 92, 40, .45), 0 24px 32px -16px rgba(88, 64, 20, .6);
}
.ghost-link:active { transform: translateY(2px); box-shadow: 0 2px 0 rgba(120, 92, 40, .4); }
.ghost-link:focus-visible { outline: 3px solid var(--cinnabar); outline-offset: 3px; }
@media (prefers-reduced-motion: reduce) {
  .pulse-button, .ghost-link { transition: none; }
  .pulse-button:hover, .ghost-link:hover,
  .pulse-button:active, .ghost-link:active { transform: none; }
}

</style>
