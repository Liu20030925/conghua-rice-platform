<template>
  <!-- 功能页背景：右缘金铜稻穗线稿 + 底部垄线 contour。
       左缘那张 50% 透明的田野照片已去掉——在浅纸上它只剩一块发白的雾，
       既压不住标题，又让整页显得脏；稻穗与垄线两种线稿足够立住纸感。 -->
  <div class="scene-bg" :class="`sb-${variant}`" aria-hidden="true">


    <!-- 右缘大穗线稿：一笔茎 + 两列谷粒，铜墨双勾 -->
    <svg class="scene-ear" viewBox="0 0 160 520" fill="none">
      <path class="ear-stem" d="M84 8C78 96 74 188 66 268C60 330 52 402 40 508" />
      <path class="ear-leaf" d="M70 210C40 190 22 160 18 122C48 142 66 172 70 210Z" />
      <path class="ear-leaf" d="M62 330C92 312 112 284 118 246C88 264 68 294 62 330Z" />
      <g class="ear-grains">
        <ellipse cx="66" cy="40" rx="7" ry="16" transform="rotate(-24 66 40)" />
        <ellipse cx="92" cy="30" rx="7" ry="16" transform="rotate(16 92 30)" />
        <ellipse cx="62" cy="76" rx="7" ry="16" transform="rotate(-26 62 76)" />
        <ellipse cx="90" cy="66" rx="7" ry="16" transform="rotate(14 90 66)" />
        <ellipse cx="58" cy="112" rx="7" ry="16" transform="rotate(-24 58 112)" />
        <ellipse cx="86" cy="102" rx="7" ry="16" transform="rotate(12 86 102)" />
        <ellipse cx="56" cy="148" rx="7" ry="16" transform="rotate(-22 56 148)" />
        <ellipse cx="82" cy="138" rx="7" ry="16" transform="rotate(10 82 138)" />
        <ellipse cx="52" cy="184" rx="7" ry="16" transform="rotate(-20 52 184)" />
        <ellipse cx="78" cy="174" rx="7" ry="16" transform="rotate(8 78 174)" />
      </g>
      <g class="ear-awns">
        <path d="M66 26L58 10M92 16L98 2M62 62L52 48M90 52L100 40M58 98L48 86M86 88L96 78" />
      </g>
    </svg>

    <!-- 底部垄线：四道田埂 contour，从左向右缓坡 -->
    <svg class="scene-ridge" viewBox="0 0 1200 200" preserveAspectRatio="none" fill="none">
      <path d="M0 150C220 128 420 168 640 150C860 132 1040 164 1200 142" />
      <path d="M0 172C240 150 460 188 700 170C920 154 1080 184 1200 166" />
      <path d="M0 192C260 172 500 206 760 190C980 176 1120 202 1200 188" />
      <path d="M0 128C200 108 380 146 580 130C800 114 1000 142 1200 122" />
    </svg>

    <span class="scene-wash"></span>
    <span class="scene-grain"></span>
    <span class="scene-rule"></span>
  </div>
</template>

<script setup>
defineProps({
  /* 每个功能页一个色调，只影响穗线稿与垄线的颜色 */
  variant: { type: String, default: 'dawn' },
  /* 保留原接口，投稿正文聚焦时不再用光效干扰写作。 */
  lampLit: { type: Boolean, default: false }
})
</script>

<style scoped>
.scene-bg {
  position: fixed;
  inset: var(--nav-h, 56px) 0 0;
  z-index: -1;
  overflow: hidden;
  pointer-events: none;
}
/* 照片裱图移到左缘，右缘让给穗线稿 */
/* 金铜穗线稿 */
.scene-ear {
  position: absolute;
  right: clamp(6px, 1.6vw, 30px);
  top: 7vh;
  height: min(64vh, 520px);
  width: auto;
  opacity: .5;
  transform: rotate(2deg);
}
.ear-stem { stroke: #8f6a2c; stroke-width: 2.2; }
.ear-leaf { stroke: #5b7353; stroke-width: 1.6; fill: rgba(91, 115, 83, .08); }
.ear-grains ellipse { stroke: #8f6a2c; stroke-width: 1.5; fill: rgba(143, 106, 44, .1); }
.ear-awns path { stroke: rgba(143, 106, 44, .6); stroke-width: 1; }
/* 垄线 */
.scene-ridge {
  position: absolute;
  left: 0; right: 0; bottom: 0;
  height: clamp(90px, 16vh, 180px);
  width: 100%;
  opacity: .5;
}
.scene-ridge path { stroke: rgba(91, 115, 83, .34); stroke-width: 1.4; }
.scene-ridge path:nth-child(2) { stroke: rgba(143, 106, 44, .26); }
.scene-ridge path:nth-child(4) { stroke: rgba(91, 115, 83, .2); }
/* 宣纸颗粒 */
.scene-grain {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgba(85, 64, 26, .05) 1px, transparent 1.3px);
  background-size: 22px 22px;
}
.scene-wash {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(90deg, rgba(244, 238, 224, .5) 0%, rgba(244, 238, 224, .12) 30%, transparent 55%, rgba(244, 238, 224, .3) 100%),
    linear-gradient(180deg, rgba(244, 238, 224, .3), transparent 40%, rgba(244, 238, 224, .5) 96%);
}
.scene-rule {
  position: absolute;
  left: clamp(18px, 4vw, 64px);
  top: 0;
  bottom: 0;
  width: 1px;
  background: linear-gradient(180deg, transparent, rgba(33, 31, 25, .1) 20%, rgba(33, 31, 25, .1) 80%, transparent);
}
.sb-dusk .scene-ear { transform: rotate(-2deg); top: 10vh; }
.sb-dusk .scene-ridge path { stroke: rgba(156, 44, 21, .22); }
.sb-barn .scene-ear { top: 12vh; height: min(56vh, 460px); }
.sb-station .scene-ear { transform: rotate(1deg); }
.sb-station .scene-ridge path { stroke: rgba(64, 96, 108, .26); }

@media (max-width: 1400px) {
  .scene-ear { opacity: .26; }
}
@media (max-width: 900px) {
  .scene-ear { right: -30px; opacity: .16; }
  .scene-rule { display: none; }
}
@media (max-width: 560px) {
  .scene-ear { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .scene-ear { transform: none; }
}
</style>