<template>
  <div class="ink-scroll-bg" aria-hidden="true">
    <span class="paper-glow"></span>
    <span ref="sunEl" class="sun-disc"></span>
    <span class="cloud cloud-a"></span>
    <span class="cloud cloud-b"></span>

    <!-- 远山：淡墨一抹 -->
    <svg ref="rangeFarEl" class="range range-far" viewBox="0 0 1600 260" preserveAspectRatio="none" focusable="false">
      <path d="M0 260 V176 C62 154 108 176 168 136 C228 96 264 142 326 124 C388 106 426 140 498 110 C570 80 606 130 678 120 C750 110 788 142 858 114 C928 86 976 126 1048 138 C1118 150 1168 118 1238 128 C1308 138 1366 106 1438 130 C1508 154 1556 140 1600 152 V260 Z" />
      <path d="M0 260 V198 C92 182 132 200 208 172 C284 144 340 178 418 158 C496 138 548 172 626 164 C704 156 754 186 834 166 C914 146 968 180 1048 172 C1128 164 1184 188 1264 174 C1344 160 1404 184 1478 172 C1530 164 1568 172 1600 176 V260 Z" />
    </svg>

    <!-- 中景：浓一点的墨块，山脚有雾 -->
    <svg ref="rangeMidEl" class="range range-mid" viewBox="0 0 1600 200" preserveAspectRatio="none" focusable="false">
      <path d="M0 200 V144 C74 128 118 154 196 118 C274 82 318 132 398 112 C478 92 520 128 600 100 C680 72 730 120 812 106 C894 92 942 126 1024 108 C1106 90 1158 124 1240 100 C1322 76 1376 118 1456 106 C1524 96 1568 112 1600 104 V200 Z" />
      <path d="M0 200 V168 C110 152 176 176 268 158 C360 140 420 168 516 154 C612 140 668 168 764 156 C860 144 918 170 1014 160 C1110 150 1166 174 1262 162 C1358 150 1420 172 1512 164 C1552 160 1580 164 1600 166 V200 Z" />
    </svg>

    <!-- 近景：梯田等高线与田埂 -->
    <svg class="terrace" viewBox="0 0 1600 180" preserveAspectRatio="none" focusable="false">
      <g class="terrace-lines">
        <path d="M-20 26 C180 10 340 40 560 24 S920 6 1140 26 S1500 44 1620 30" />
        <path d="M-20 56 C190 40 360 70 590 54 S940 36 1160 58 S1510 74 1620 60" />
        <path d="M-20 88 C200 72 380 102 620 86 S960 68 1180 90 S1520 106 1620 92" />
        <path d="M-20 122 C210 106 400 136 650 120 S980 102 1200 124 S1530 140 1620 126" />
        <path d="M-20 158 C220 142 420 170 680 154 S1000 138 1220 160 S1540 174 1620 162" />
      </g>
      <g class="terrace-seed">
        <circle cx="590" cy="24" r="1.7" />
        <circle cx="1160" cy="58" r="1.7" />
        <circle cx="400" cy="136" r="1.7" />
        <circle cx="1220" cy="160" r="1.7" />
      </g>
    </svg>

    <!-- 稻浪：田边两层稻穗，随风轻摆 -->
    <span class="rice-field rice-back"></span>
    <span class="rice-field rice-front"></span>

    <span class="mist mist-low"></span>
    <span class="mist mist-high"></span>

    <!-- 漂浮墨点 / 稻花 -->
    <i v-for="n in 14" :key="n" class="dust" :style="{ '--i': n }"></i>
  </div>
  <router-view />
  <PageCurtain />
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import PageCurtain from './components/PageCurtain.vue'

// 视差改为直接写元素 transform：避免每帧改 :root 自定义属性导致全文档样式重算 + 大面积重绘
const sunEl = ref(null)
const rangeFarEl = ref(null)
const rangeMidEl = ref(null)
let raf = 0
let lastP = -1

const applyParallax = () => {
  raf = 0
  const y = Math.min(window.scrollY || 0, 900)
  const key = Math.round(y / 4)
  if (key === lastP) return
  lastP = key
  if (sunEl.value) sunEl.value.style.transform = `translateY(${y * -0.04}px)`
  if (rangeFarEl.value) rangeFarEl.value.style.transform = `translateY(${y * -0.055}px)`
  if (rangeMidEl.value) rangeMidEl.value.style.transform = `translateY(${y * -0.025}px)`
}

const onScroll = () => {
  if (raf) return
  raf = requestAnimationFrame(applyParallax)
}

onMounted(() => {
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  window.addEventListener('scroll', onScroll, { passive: true })
  applyParallax()
})
onUnmounted(() => {
  if (raf) cancelAnimationFrame(raf)
  window.removeEventListener('scroll', onScroll)
})
</script>

<style>
* { margin: 0; padding: 0; box-sizing: border-box; }
a { color: inherit; text-decoration: none; }

/* ============================================================
   水墨山水长卷（全局固定背景）
   远山如黛、中景浓墨、近景田垄、田边稻浪、云气低回。
   ============================================================ */
.ink-scroll-bg {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  overflow: hidden;
}
.ink-scroll-bg > * { position: absolute; }

/* 纸面暖光：顶部改为极扁的一带（120rem × 14rem，圆心在视口上方 -10%），
   只在首屏顶部透出一线暖光，滚进卷内会被卷的实心背景自然遮住。
   之前那层 52rem × 34rem、alpha .55 的圆盘亮斑已彻底去掉 */
.paper-glow {
  inset: -8%;
  background:
    radial-gradient(120rem 14rem at 50% -10%, rgba(255, 252, 243, .18), transparent 62%),
    radial-gradient(40rem 28rem at 92% 8%, rgba(154, 118, 53, .06), transparent 64%),
    radial-gradient(46rem 30rem at 6% 86%, rgba(91, 115, 83, .045), transparent 66%);
}
/* 原来 26s 的顶光漂移已去掉：全站每页都有一层固定背景，常驻动画只是在烧 GPU，
   滚到内页也看不见它动 */

/* 日轮：赭色淡阳，宣纸上的落款圆 */
.sun-disc {
  top: clamp(40px, 7vh, 96px);
  right: clamp(6%, 11vw, 18%);
  width: clamp(120px, 13vw, 220px);
  height: clamp(120px, 13vw, 220px);
  border-radius: 50%;
  background:
    radial-gradient(circle at 50% 46%, rgba(166, 51, 31, .18), rgba(154, 118, 53, .13) 46%, rgba(154, 118, 53, 0) 72%);
  filter: blur(2px);
  transform: translateY(0);
}

/* 云气：原来两条 46s / 62s 的横向流云是整页最贵的一层合成。
   纸卷留白本身就够，取消这层，山与雾才有前后关系 */
.cloud { display: none; }

/* 山：越远越淡，滚动时轻微上移（视差） */
.range { left: 0; right: 0; width: 100%; }
.range-far {
  bottom: 168px;
  height: clamp(150px, 22vh, 260px);
  transform: translateY(0);
  will-change: transform;
}
.range-far path { fill: rgba(74, 98, 107, .13); }
.range-mid {
  bottom: 96px;
  height: clamp(120px, 18vh, 210px);
  transform: translateY(0);
  will-change: transform;
}
.range-mid path { fill: rgba(33, 31, 25, .1); }
.range-far path:nth-child(2) { fill: rgba(74, 98, 107, .08); }
.range-mid path:nth-child(2) { fill: rgba(33, 31, 25, .07); }

/* 梯田：近处等高墨线 */
.terrace {
  left: -2%; right: -2%;
  bottom: 56px;
  width: 104%;
  height: clamp(110px, 15vh, 180px);
  opacity: .5;
}
.terrace-lines path {
  fill: none;
  stroke: rgba(91, 115, 83, .32);
  stroke-width: 1.1;
}
.terrace-seed circle { fill: rgba(166, 51, 31, .5); }

/* 稻浪：两层稻穗剪影，随风摇摆 */
.rice-field {
  left: -4%; right: -4%;
  bottom: -8px;
  height: clamp(74px, 11vh, 132px);
  background-repeat: repeat-x;
  background-position: 0 bottom, 60px bottom;
  transform-origin: bottom center;
}
.rice-back {
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='340' height='90' viewBox='0 0 340 90'%3E%3Cg fill='none' stroke='rgba(91,115,83,0.16)' stroke-width='2.6' stroke-linecap='round'%3E%3Cpath d='M70 90 C 66 62, 74 38, 70 14'/%3E%3Cpath d='M70 26 q -18 -4 -25 -22 q 20 3 25 22'/%3E%3Cpath d='M70 26 q 18 -4 25 -22 q -20 3 -25 22'/%3E%3Cpath d='M170 90 C 174 66, 166 44, 171 22'/%3E%3Cpath d='M171 34 q -17 -4 -23 -20 q 19 2 23 20'/%3E%3Cpath d='M171 34 q 17 -4 23 -20 q -19 2 -23 20'/%3E%3Cpath d='M268 90 C 264 64, 272 42, 268 18'/%3E%3Cpath d='M268 30 q -18 -4 -25 -21 q 20 2 25 21'/%3E%3Cpath d='M268 30 q 18 -4 25 -21 q -20 2 -25 21'/%3E%3C/g%3E%3C/svg%3E");
  background-size: 340px 90px, 340px 90px;
}
.rice-front {
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='260' height='120' viewBox='0 0 260 120'%3E%3Cg fill='none' stroke='rgba(61,81,56,0.24)' stroke-width='2.2' stroke-linecap='round'%3E%3Cpath d='M40 120 C 38 88, 44 56, 40 26'/%3E%3Cpath d='M40 40 q -16 -4 -22 -22 q 18 2 22 22'/%3E%3Cpath d='M40 40 q 16 -4 22 -22 q -18 2 -22 22'/%3E%3Cpath d='M40 66 q -15 -3 -21 -20 q 17 1 21 20'/%3E%3Cpath d='M40 66 q 15 -3 21 -20 q -17 1 -21 20'/%3E%3Cpath d='M118 120 C 121 92, 114 66, 119 40'/%3E%3Cpath d='M119 54 q -15 -4 -20 -20 q 17 2 20 20'/%3E%3Cpath d='M119 54 q 15 -4 20 -20 q -17 2 -20 20'/%3E%3Cpath d='M196 120 C 193 94, 200 70, 196 44'/%3E%3Cpath d='M196 58 q -16 -4 -22 -21 q 18 2 22 21'/%3E%3Cpath d='M196 58 q 16 -4 22 -21 q -18 2 -22 21'/%3E%3C/g%3E%3C/svg%3E");
  background-size: 260px 120px, 260px 120px;
  opacity: .9;
}

/* 低雾：贴地一层，只作静态层次（原 38s / 52s 的漂移已去掉） */
.mist {
  left: -20%; right: -20%;
  height: 140px;
  background: linear-gradient(90deg, transparent, rgba(253, 250, 241, .5) 30%, rgba(236, 229, 211, .42) 55%, rgba(253, 250, 241, .5) 72%, transparent);
  filter: blur(26px);
}
.mist-low { bottom: 58px; }
.mist-high { bottom: 210px; height: 92px; opacity: .5; }

/* 漂浮墨点：14 个常驻上升动画已取消，只留纸纤维本身的颗粒 */
.dust {
  width: 3px; height: 3px;
  border-radius: 50%;
  background: rgba(33, 31, 25, .26);
  bottom: -4vh;
  display: none;
}
.dust:nth-child(3n) { background: rgba(91, 115, 83, .3); }
.dust:nth-child(4n) { background: rgba(154, 118, 53, .28); }
.dust:nth-child(1) { left: 8%; }
.dust:nth-child(2) { left: 16%; }
.dust:nth-child(3) { left: 24%; }
.dust:nth-child(4) { left: 33%; }
.dust:nth-child(5) { left: 41%; }
.dust:nth-child(6) { left: 49%; }
.dust:nth-child(7) { left: 56%; }
.dust:nth-child(8) { left: 64%; }
.dust:nth-child(9) { left: 72%; }
.dust:nth-child(10) { left: 79%; }
.dust:nth-child(11) { left: 86%; }
.dust:nth-child(12) { left: 92%; }
.dust:nth-child(13) { left: 97%; }
.dust:nth-child(14) { left: 3%; }
@keyframes dust-rise {
  0% { transform: translateY(0) translateX(0); opacity: 0; }
  12% { opacity: .9; }
  72% { opacity: .45; }
  100% { transform: translateY(-104vh) translateX(18px); opacity: 0; }
}

@media (max-width: 760px) {
  .range-far { bottom: 96px; height: 120px; }
  .range-mid { bottom: 44px; height: 92px; }
  .terrace { bottom: 24px; height: 92px; }
  .rice-field { height: 64px; }
  .cloud-a { top: 26%; }
  .sun-disc { opacity: .8; }
}

@media (prefers-reduced-motion: reduce) {
  .ink-scroll-bg *, .ink-scroll-bg { animation: none !important; }
  .range, .sun-disc { transform: none !important; }
}
</style>
