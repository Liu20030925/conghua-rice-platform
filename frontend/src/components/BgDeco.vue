<template>
  <div class="bg-deco" :class="variant" aria-hidden="true">
    <span v-for="n in 12" :key="n"></span>
  </div>
</template>

<script setup>
defineProps({ variant: { type: String, default: 'grain' } })
</script>

<style scoped>
/* 全页背景动效层：宣纸底衬 + 漂浮墨点花粉 */
.bg-deco {
  position: fixed; inset: 0; z-index: 0;
  pointer-events: none; overflow: hidden;
}

/* 底衬：墨晕/田青淡气晕缓慢呼吸 */
.bg-deco::before {
  content: ""; position: absolute; inset: 0;
  background:
    radial-gradient(ellipse 42% 34% at 14% 8%, rgba(43, 41, 36, .05), transparent 70%),
    radial-gradient(ellipse 40% 36% at 88% 92%, rgba(58, 107, 79, .05), transparent 70%),
    radial-gradient(ellipse 36% 30% at 78% 12%, rgba(61, 90, 102, .04), transparent 70%);
  animation: breathe 12s ease-in-out infinite alternate;
}
@keyframes breathe { from { opacity: .7; } to { opacity: 1.15; } }

/* 墨点花粉：细小微粒，无辉光（原两团大圆气团已移除：
   44vw 径向渐变在浅纸上会形成可见圆盘压住标题，且缩放动画每帧重绘） */
.bg-deco span {
  position: absolute;
  width: 3px; height: 3px;
  border-radius: 50%;
  background: rgba(43, 41, 36, .26);
  animation: dust-float 14s linear infinite;
  opacity: 0;
}
.bg-deco span:nth-child(3n) { background: rgba(58, 107, 79, .35); }
.bg-deco span:nth-child(4n) { background: rgba(168, 120, 31, .3); }
@keyframes dust-float {
  0% { transform: translateY(12vh) scale(.7); opacity: 0; }
  12% { opacity: .9; }
  80% { opacity: .5; }
  100% { transform: translateY(-104vh) scale(1.15); opacity: 0; }
}
.bg-deco span:nth-child(1) { left: 8%; bottom: 0; animation-duration: 15s; }
.bg-deco span:nth-child(2) { left: 22%; bottom: 0; animation-duration: 19s; animation-delay: 3s; }
.bg-deco span:nth-child(3) { left: 35%; bottom: 0; animation-duration: 13s; animation-delay: 6s; width: 3px; height: 3px; }
.bg-deco span:nth-child(4) { left: 48%; bottom: 0; animation-duration: 17s; animation-delay: 1.4s; }
.bg-deco span:nth-child(5) { left: 58%; bottom: 0; animation-duration: 21s; animation-delay: 8s; width: 3px; height: 3px; }
.bg-deco span:nth-child(6) { left: 68%; bottom: 0; animation-duration: 14s; animation-delay: 4.6s; }
.bg-deco span:nth-child(7) { left: 76%; bottom: 0; animation-duration: 18s; animation-delay: 9.2s; }
.bg-deco span:nth-child(8) { left: 84%; bottom: 0; animation-duration: 12s; animation-delay: 2.2s; width: 3px; height: 3px; }
.bg-deco span:nth-child(9) { left: 91%; bottom: 0; animation-duration: 16s; animation-delay: 5.8s; }
.bg-deco span:nth-child(10) { left: 13%; bottom: 0; animation-duration: 20s; animation-delay: 10.4s; }
.bg-deco span:nth-child(11) { left: 43%; bottom: 0; animation-duration: 15s; animation-delay: 7.6s; }
.bg-deco span:nth-child(12) { left: 63%; bottom: 0; animation-duration: 13s; animation-delay: 11s; width: 3px; height: 3px; }

/* 问答/测验/星图页：赭金暖调（丰收） */
.sparkle::before {
  background:
    radial-gradient(ellipse 42% 34% at 14% 8%, rgba(168, 120, 31, .06), transparent 70%),
    radial-gradient(ellipse 40% 36% at 88% 92%, rgba(58, 107, 79, .05), transparent 70%);
}

/* 地图页：黛青调（山水） */
.mapdot::before {
  background:
    radial-gradient(ellipse 42% 34% at 14% 8%, rgba(61, 90, 102, .07), transparent 70%),
    radial-gradient(ellipse 40% 36% at 88% 92%, rgba(58, 107, 79, .05), transparent 70%);
}

@media (prefers-reduced-motion: reduce) {
  .bg-deco span, .bg-deco::before { animation: none; }
}
</style>
