<template>
    <!-- 悬停大图：跟着鼠标所在那张图的垂直中线弹在它左侧，看清细节 -->
    <Teleport to="body">
      <transition name="zoom">
        <div v-if="zoomShot" class="zoom-pop" role="presentation"
          :style="{ width: zoomShot.w + 'px', top: zoomShot.top + 'px', right: zoomShot.right + 'px' }">
          <img :src="zoomShot.src" :alt="zoomShot.name" decoding="async">
          <div class="zp-cap">
            <b class="mono">放大预览</b>
            <span>{{ zoomShot.name }}</span>
          </div>
        </div>
      </transition>
    </Teleport>

    <!-- 点图放大：铺满一屏看原图，点任意处退出 -->
    <Teleport to="body">
      <transition name="lb">
        <div v-if="fullShot" class="lightbox" role="dialog" aria-modal="true" aria-label="图片大图" @click="emit('close-full')">
          <figure class="lb-frame" @click.stop>
            <img :src="fullShot.src" :alt="fullShot.name" decoding="async">
            <figcaption>
              <b class="mono">SITE {{ String(bases.findIndex((b) => baseKey(b) === baseKey(fullShot.item)) + 1).padStart(2, '0') }}</b>
              <span>{{ fullShot.name }}</span>
            </figcaption>
          </figure>
          <button class="lb-close" type="button" aria-label="关闭大图" @click.stop="emit('close-full')">✕</button>
          <p class="lb-hint mono">点任意处退出</p>
        </div>
      </transition>
    </Teleport>
</template>

<script setup>
defineProps({
  bases: { type: Array, default: () => [] },
  zoomShot: { type: Object, default: null },
  fullShot: { type: Object, default: null }
})
const emit = defineEmits(['close-full'])

const baseKey = (b) => String(b.id ?? b.name)
</script>

<style scoped>
.zoom-pop {
  position: fixed;
  z-index: 320;
  padding: 5px;
  border: 1px solid rgba(255, 198, 124, .38);
  border-radius: 3px;
  background: linear-gradient(160deg, rgba(18, 30, 40, .97), rgba(6, 12, 18, .99));
  box-shadow: 0 30px 60px -28px #000, 0 0 40px rgba(255, 176, 96, .12);
  pointer-events: none;
  transform-origin: right center;
}
.zoom-pop img {
  display: block; width: 100%;
  aspect-ratio: 16 / 9; object-fit: cover;
  border-radius: 2px;
  filter: saturate(1.02) brightness(.98);
}
.zp-cap {
  display: flex; align-items: baseline; justify-content: space-between; gap: 12px;
  padding: 7px 3px 2px;
}
.zp-cap b { color: rgba(255, 214, 152, .55); font-size: 8px; letter-spacing: .18em; font-weight: 400; }
.zp-cap span { color: rgba(240, 248, 252, .84); font-size: 11px; letter-spacing: .02em; }

.zoom-enter-active, .zoom-leave-active {
  transition: opacity .16s ease, transform .22s var(--ease-out);
}
.zoom-enter-from, .zoom-leave-to { opacity: 0; transform: translateX(12px) scale(.96); }
/* 悬停大图不接鼠标（接了会在卡片与它之间来回闪），想看原图点卡片里的图 */

/* ---------- 点图放大：一屏看原图 ---------- */
.lightbox {
  position: fixed; inset: 0; z-index: 400;
  display: grid; place-items: center;
  padding: 5vh 4vw;
  background: rgba(2, 6, 10, .88);
  backdrop-filter: blur(7px);
  cursor: zoom-out;
}
.lb-frame {
  position: relative;
  margin: 0;
  max-width: min(1160px, 92vw);
  max-height: 86vh;
  padding: 6px;
  border: 1px solid rgba(255, 198, 124, .4);
  border-radius: 3px;
  background: linear-gradient(160deg, rgba(18, 30, 40, .98), rgba(6, 12, 18, 1));
  box-shadow: 0 44px 90px -42px #000, 0 0 64px rgba(255, 176, 96, .14);
  cursor: default;
}
.lb-frame img {
  display: block;
  max-width: 100%;
  max-height: calc(86vh - 62px);
  object-fit: contain;
  border-radius: 2px;
}
.lb-frame figcaption {
  display: flex; align-items: baseline; gap: 12px;
  padding: 10px 4px 4px;
}
.lb-frame figcaption b { color: rgba(255, 214, 152, .6); font-size: 8.5px; letter-spacing: .18em; font-weight: 400; }
.lb-frame figcaption span { color: rgba(244, 249, 252, .9); font-size: 13px; letter-spacing: .03em; }

.lb-close {
  position: absolute; right: 24px; top: 22px;
  width: 40px; height: 40px;
  display: grid; place-items: center;
  border: 1px solid rgba(255, 198, 124, .34);
  border-radius: 3px;
  background: rgba(10, 18, 26, .8);
  color: rgba(255, 236, 208, .8);
  font-size: 14px; line-height: 1;
  cursor: pointer;
  transition: border-color var(--dur-fast), color var(--dur-fast), background var(--dur-fast), transform var(--dur-fast);
}
.lb-close:hover { border-color: rgba(255, 214, 152, .78); color: #fff6e6; background: rgba(255, 186, 96, .16); transform: rotate(90deg); }
.lb-hint {
  position: absolute; left: 50%; bottom: 20px;
  transform: translateX(-50%);
  margin: 0;
  color: rgba(150, 196, 214, .38);
  font-size: 9px; letter-spacing: .2em;
}

.lb-enter-active, .lb-leave-active { transition: opacity .24s ease; }
.lb-enter-active .lb-frame, .lb-leave-active .lb-frame { transition: transform .34s var(--ease-out), opacity .24s ease; }
.lb-enter-from, .lb-leave-to { opacity: 0; }
.lb-enter-from .lb-frame, .lb-leave-to .lb-frame { transform: scale(.93); opacity: 0; }
</style>
