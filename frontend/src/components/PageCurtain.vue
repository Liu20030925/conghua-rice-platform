<template>
  <div
    v-if="gate.active"
    :key="gate.key"
    class="page-curtain"
    :class="[`m-${gate.motion}`, { 'is-closed': phase !== 'enter', 'is-opening': phase === 'open' }]"
    role="status"
    :aria-label="`正在展开：${gate.label || '下一页'}`"
  >
    <div class="pc-sheet pc-a"></div>
    <div class="pc-sheet pc-b"></div>
    <div v-if="gate.motion === 'scan'" class="pc-scan" aria-hidden="true"></div>

    <div class="pc-face">
      <span class="pc-emblem" aria-hidden="true"></span>
      <span class="pc-brand">从化香米 · INK SCROLL</span>
      <span class="pc-thread" aria-hidden="true"></span>
      <span class="pc-seal" aria-hidden="true">{{ gate.seal }}</span>
      <p class="pc-name">
        <b class="mono">{{ gate.no }}</b>
        <span>{{ gate.label }}</span>
      </p>
      <i class="pc-rule" aria-hidden="true"><span></span></i>
      <p class="pc-hint mono" aria-hidden="true">正在展开 / LOADING</p>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { gate } from '../utils/pageGate'

/* 幕布的三个阶段全部用 transition 驱动：
   enter（纸面在画外）→ closed（合上，300ms）→ open（拉开 460ms，同时淡出，页面渐现）。
   不用 keyframes —— 动画被移除时属性会瞬跳，反而看不到形态。 */
const phase = ref('enter')
let rafA = 0
let rafB = 0

/* 注意：:key 换的是根元素，组件实例不会重建，所以每次换页都要手动把阶段拨回 enter */
const restart = () => {
  cancelAnimationFrame(rafA)
  cancelAnimationFrame(rafB)
  phase.value = 'enter'
  rafA = requestAnimationFrame(() => {
    rafB = requestAnimationFrame(() => {
      phase.value = 'closed'
    })
  })
}

onMounted(restart)
watch(() => gate.key, restart)
watch(
  () => gate.opening,
  (v) => {
    if (v) phase.value = 'open'
  }
)
onBeforeUnmount(() => {
  cancelAnimationFrame(rafA)
  cancelAnimationFrame(rafB)
})
</script>

<style scoped>
/* ============================================================
   换页幕布：一种形态对一类页面，节奏完全一致
   合拢 300ms → 停留至 580ms → 拉开 460ms（纸面同时淡出，页面渐现）
   scroll 卷首 / turn 识田 / scan 检索 / flip 试田 / ripple 问田 / wipe 记田 / lift 归仓 / fade 后台
   ============================================================ */
.page-curtain {
  position: fixed;
  inset: 0;
  /* 压在导航、弹层之上，但在开场动画（9999）之下：首次进站时开场动画先说话 */
  z-index: 9980;
  overflow: hidden;
  background: transparent;
  contain: layout paint;
}

.pc-sheet {
  position: absolute;
  background: #f4eee0;
  backface-visibility: hidden;
  will-change: transform, clip-path, opacity;
  /* 合拢：稍微慢一点起、末端收住 */
  transition:
    transform 300ms cubic-bezier(.22, .68, .28, 1),
    clip-path 300ms cubic-bezier(.22, .68, .28, 1),
    opacity 300ms var(--ease-out);
}
/* 拉开：纸面边滑开边淡出，页面是渐现出来的 */
.page-curtain.is-opening .pc-sheet {
  transition:
    transform 460ms cubic-bezier(.72, 0, .18, 1),
    clip-path 460ms cubic-bezier(.72, 0, .18, 1),
    opacity 340ms cubic-bezier(.4, 0, .7, .5) 100ms;
}
.page-curtain.is-opening .pc-sheet { opacity: 0; }

/* 纸面渐变沿拼缝方向铺开：合起来是一整张纸，看不出两块 */
.m-scroll .pc-sheet,
.m-scan .pc-sheet { background: linear-gradient(90deg, #efe8d6 0%, #f6f1e4 38%, #f7f2e6 62%, #eee7d5 100%); }
.m-turn .pc-a,
.m-flip .pc-a,
.m-wipe .pc-a,
.m-lift .pc-a { background: linear-gradient(180deg, #f2ebdb 0%, #f8f3e7 42%, #f5efe1 68%, #ece4d1 100%); }
.m-ripple .pc-a,
.m-fade .pc-a { background: radial-gradient(72% 72% at 50% 46%, #f9f4e9 0%, #f3eddd 62%, #ece4d1 100%); }

/* ---------- scroll：上下两片合拢（卷首） ---------- */
.m-scroll .pc-a { top: 0; left: 0; right: 0; height: 50.4%; transform: translateY(-101%); }
.m-scroll .pc-b { bottom: 0; left: 0; right: 0; height: 50.4%; transform: translateY(101%); }
.m-scroll.is-closed .pc-a { transform: translateY(0); }
.m-scroll.is-closed .pc-b { transform: translateY(0); }

/* ---------- turn：整幅书页横向翻过，带轻微收展模拟纸页起伏（识田 / 读档） ---------- */
.m-turn .pc-a { inset: 0; transform-origin: right center; transform: translateX(-101%) scaleX(1.06); }
.m-turn .pc-b { display: none; }
.m-turn.is-closed .pc-a { transform: translateX(0) scaleX(1); }
.m-turn.is-opening .pc-a { transform: translateX(101%) scaleX(1.06); }

/* ---------- scan：上下闸门 + 一道朱砂扫描线（检索 / 星图 / 地图） ---------- */
.m-scan .pc-a { top: 0; left: 0; right: 0; height: 50.4%; transform: translateY(-101%); }
.m-scan .pc-b { bottom: 0; left: 0; right: 0; height: 50.4%; transform: translateY(101%); }
.m-scan.is-closed .pc-a { transform: translateY(0); }
.m-scan.is-closed .pc-b { transform: translateY(0); }
.pc-scan {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  z-index: 1;
  height: 2px;
  background: linear-gradient(90deg, transparent, rgba(166, 51, 31, .85) 18%, rgba(217, 88, 58, .95) 50%, rgba(166, 51, 31, .85) 82%, transparent);
  box-shadow: 0 0 20px rgba(166, 51, 31, .45);
  pointer-events: none;
  transform: translateY(-2vh);
  opacity: 0;
  transition: transform 300ms cubic-bezier(.3, .8, .3, 1), opacity 160ms ease;
}
.m-scan.is-closed .pc-scan { transform: translateY(50vh); opacity: 1; }
.m-scan.is-opening .pc-scan { transform: translateY(110vh); opacity: 0; transition: transform 460ms cubic-bezier(.72, 0, .18, 1), opacity 260ms ease 60ms; }

/* ---------- flip：签牌 / 答题卡自顶边立起再落下（试田） ---------- */
.m-flip .pc-a { inset: 0; transform-origin: center top; transform: scaleY(0.06); }
.m-flip .pc-b { display: none; }
.m-flip.is-closed .pc-a { transform: scaleY(1); }
.m-flip.is-opening .pc-a { transform: scaleY(0.06); }

/* ---------- ripple：自底部升起的圆形涟漪（问田） ---------- */
.m-ripple .pc-a { inset: 0; clip-path: circle(0% at 50% 100%); }
.m-ripple .pc-b { display: none; }
.m-ripple.is-closed .pc-a { clip-path: circle(150% at 50% 100%); }
.m-ripple.is-opening .pc-a { clip-path: circle(0% at 50% 100%); }

/* ---------- wipe：斜切的笔锋横扫（记田） ---------- */
.m-wipe .pc-a { top: 0; bottom: 0; left: -12%; width: 124%; transform: translateX(-101%) skewX(-6deg); }
.m-wipe .pc-b { display: none; }
.m-wipe.is-closed .pc-a { transform: translateX(0) skewX(-6deg); }
.m-wipe.is-opening .pc-a { transform: translateX(101%) skewX(-6deg); }

/* ---------- lift：整幅自下而上揭起（归仓） ---------- */
.m-lift .pc-a { inset: 0; transform: translateY(101%); }
.m-lift .pc-b { display: none; }
.m-lift.is-closed .pc-a { transform: translateY(0); }
.m-lift.is-opening .pc-a { transform: translateY(-101%); }

/* ---------- fade：整幅淡入（后台 / 分享 / 404） ---------- */
.m-fade .pc-a { inset: 0; opacity: 0; }
.m-fade .pc-b { display: none; }
.m-fade.is-closed .pc-a { opacity: 1; }
.m-fade.is-opening .pc-a { opacity: 0; }

/* ---------- 中心内容（共用，只换印章字） ---------- */
.pc-face {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: grid;
  place-content: center;
  justify-items: center;
  gap: 13px;
  opacity: 0;
  transform: translateY(6px);
  transition: opacity 300ms var(--ease-out) 60ms, transform 300ms var(--ease-out) 60ms;
}
.page-curtain.is-closed .pc-face { opacity: 1; transform: none; }
.page-curtain.is-opening .pc-face { opacity: 0; transform: scale(1.03); transition: opacity 180ms var(--ease-out); }

/* ============ 中心功能水印：每种过渡一个专属符号，印在印章背后 ============ */
.pc-emblem {
  position: absolute;
  inset: 0;
  z-index: 0;
  display: grid;
  place-items: center;
  pointer-events: none;
  animation: pc-emblem-in .6s var(--ease-out) .08s both;
}
.pc-emblem::before,
.pc-emblem::after {
  content: "";
  position: absolute;
  left: 50%;
  top: 50%;
}
.pc-brand, .pc-thread, .pc-seal, .pc-name, .pc-rule, .pc-hint { position: relative; z-index: 1; }
@keyframes pc-emblem-in { from { transform: scale(.82); } to { transform: scale(1); } }

/* scroll 卷首 · 日轮 + 地平线 */
.m-scroll .pc-emblem::before {
  width: 86px; height: 86px; margin: -43px 0 0 -43px;
  border-radius: 50%;
  border: 1.5px solid rgba(33, 31, 25, .16);
  box-shadow: 0 0 0 11px rgba(33, 31, 25, .035);
}
.m-scroll .pc-emblem::after {
  width: 116px; height: 1px; margin: 43px 0 0 -58px;
  background: linear-gradient(90deg, transparent, rgba(33, 31, 25, .26) 32%, rgba(33, 31, 25, .26) 68%, transparent);
}

/* turn 识田 · 对开书页 */
.m-turn .pc-emblem::before {
  width: 42px; height: 58px; margin: -29px 0 0 -44px;
  border: 1px solid rgba(33, 31, 25, .16);
  background: rgba(33, 31, 25, .05);
  border-radius: 2px 8px 8px 2px;
  transform: rotate(-4deg);
}
.m-turn .pc-emblem::after {
  width: 42px; height: 58px; margin: -29px 0 0 2px;
  border: 1px solid rgba(33, 31, 25, .16);
  background: rgba(33, 31, 25, .05);
  border-radius: 8px 2px 2px 8px;
  transform: rotate(4deg);
}

/* scan 检索 · 雷达同心圆 + 十字 */
.m-scan .pc-emblem::before {
  width: 84px; height: 84px; margin: -42px 0 0 -42px;
  border-radius: 50%;
  border: 1px solid rgba(33, 31, 25, .16);
  background:
    radial-gradient(circle, transparent 20%, rgba(33, 31, 25, .07) 21%, transparent 22%),
    radial-gradient(circle, transparent 46%, rgba(33, 31, 25, .07) 47%, transparent 48%);
}
.m-scan .pc-emblem::after {
  width: 84px; height: 84px; margin: -42px 0 0 -42px;
  background:
    linear-gradient(rgba(33, 31, 25, .13), rgba(33, 31, 25, .13)) 50% 0 / 1px 100% no-repeat,
    linear-gradient(rgba(33, 31, 25, .13), rgba(33, 31, 25, .13)) 0 50% / 100% 1px no-repeat;
}

/* flip 试田 · 答题卡四宫格 + 选中点 */
.m-flip .pc-emblem::before {
  width: 72px; height: 72px; margin: -36px 0 0 -36px;
  border: 1.5px solid rgba(33, 31, 25, .2);
  background:
    linear-gradient(rgba(33, 31, 25, .13), rgba(33, 31, 25, .13)) 50% 0 / 1px 100% no-repeat,
    linear-gradient(rgba(33, 31, 25, .13), rgba(33, 31, 25, .13)) 0 50% / 100% 1px no-repeat;
}
.m-flip .pc-emblem::after {
  width: 9px; height: 9px; margin: -22.5px 0 0 -22.5px;
  border-radius: 50%;
  background: rgba(166, 51, 31, .55);
}

/* ripple 问田 · 涟漪 */
.m-ripple .pc-emblem::before {
  width: 84px; height: 84px; margin: -42px 0 0 -42px;
  border-radius: 50%;
  border: 1px solid rgba(33, 31, 25, .16);
  box-shadow: 0 0 0 18px rgba(33, 31, 25, .04), 0 0 0 36px rgba(33, 31, 25, .02);
}
.m-ripple .pc-emblem::after {
  width: 10px; height: 10px; margin: -5px 0 0 -5px;
  border-radius: 50%;
  background: rgba(33, 31, 25, .3);
}

/* wipe 记田 · 笔锋 */
.m-wipe .pc-emblem::before {
  width: 4px; height: 80px; margin: -40px 0 0 -2px;
  background: linear-gradient(180deg, rgba(33, 31, 25, .28), rgba(33, 31, 25, .05));
  transform: rotate(34deg);
}
.m-wipe .pc-emblem::after {
  width: 46px; height: 1px; margin: 22px 0 0 -34px;
  background: linear-gradient(90deg, rgba(33, 31, 25, 0), rgba(33, 31, 25, .22));
  transform: rotate(-28deg);
}

/* lift 归仓 · 上升稻穗 */
.m-lift .pc-emblem::before {
  width: 2px; height: 70px; margin: -35px 0 0 -1px;
  background: linear-gradient(180deg, rgba(33, 31, 25, .22), rgba(33, 31, 25, .1));
}
.m-lift .pc-emblem::after {
  width: 0; height: 0; margin: -52px 0 0 -13px;
  border-left: 13px solid transparent;
  border-right: 13px solid transparent;
  border-bottom: 17px solid rgba(33, 31, 25, .22);
}

.pc-brand {
  margin: 0;
  color: var(--muted);
  font-family: var(--serif);
  font-size: 10.5px;
  letter-spacing: .26em;
  text-indent: .26em;
  opacity: .72;
}

/* 一根细线把印章「挂」在纸上 */
.pc-thread {
  width: 1px;
  height: 30px;
  background: linear-gradient(180deg, rgba(33, 31, 25, 0), rgba(33, 31, 25, .3));
}

.pc-seal {
  display: grid;
  place-items: center;
  width: 54px;
  height: 54px;
  border-radius: 4px;
  background: linear-gradient(152deg, #bd432c, #8d2b18);
  color: #fdf8ea;
  font-family: var(--callig);
  font-size: 30px;
  line-height: 1;
  text-indent: .04em;
  box-shadow:
    0 0 0 1px rgba(255, 255, 255, .16) inset,
    0 14px 26px -16px rgba(120, 36, 20, .95);
  transform: rotate(-2.5deg);
  animation: pc-seal-in 460ms cubic-bezier(.2, .9, .3, 1.2) both;
}

.pc-name {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin: 2px 0 0;
  color: var(--ink);
  font-family: var(--serif);
  font-size: 15.5px;
  letter-spacing: .2em;
  text-indent: .2em;
}
.pc-name b {
  color: var(--cinnabar-deep);
  font-size: 10px;
  font-weight: 500;
  letter-spacing: .16em;
  text-indent: 0;
}

.pc-rule {
  display: block;
  width: 190px;
  height: 2px;
  margin-top: 3px;
  background: rgba(33, 31, 25, .1);
  overflow: hidden;
}
.pc-rule span {
  display: block;
  height: 100%;
  width: 100%;
  background: linear-gradient(90deg, rgba(166, 51, 31, .28), var(--cinnabar) 58%, #d9583a);
  transform-origin: left center;
  animation: pc-fill 560ms cubic-bezier(.16, .72, .28, 1) both;
}

.pc-hint {
  margin: 2px 0 0;
  color: var(--muted);
  font-size: 8.5px;
  letter-spacing: .3em;
  text-indent: .3em;
  opacity: .8;
}

@keyframes pc-seal-in {
  from { opacity: 0; transform: rotate(-2.5deg) scale(.86); }
  to { opacity: 1; transform: rotate(-2.5deg) scale(1); }
}
@keyframes pc-fill {
  from { transform: scaleX(0); }
  to { transform: scaleX(1); }
}

@media (max-width: 760px) {
  .pc-rule { width: 150px; }
  .pc-name { font-size: 14px; }
  .pc-brand { font-size: 9.5px; }
}

@media (prefers-reduced-motion: reduce) {
  .pc-sheet, .pc-face, .pc-seal, .pc-rule span, .pc-scan, .pc-emblem { transition: none; animation: none; }
}
</style>
