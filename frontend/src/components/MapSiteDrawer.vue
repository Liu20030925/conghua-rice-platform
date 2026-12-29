<template>
    <!-- 全部产区：从右侧弹开。挂到 body 上，才不会被困在 content 的层叠上下文里被导航压住 -->
    <Teleport to="body">
      <div v-if="open" class="drawer-mask" @click="emit('close')"></div>
    </Teleport>
    <Teleport to="body">
    <aside class="drawer" :class="{ open }" :aria-hidden="!open" aria-label="全部产区">
      <header class="drawer-head">
        <div>
          <span class="kicker mono">ALL SITES</span>
          <h2 class="font-display">全部产区</h2>
        </div>
        <button class="drawer-close" type="button" aria-label="关闭" @click="emit('close')">✕</button>
      </header>
      <!-- 悬停即预览：图、名、地址、说明都在这儿，不用点开另一处 -->
      <div class="dpreview" :class="{ 'is-empty': !active }">
        <template v-if="active">
          <figure class="dp-shot" role="button" tabindex="0"
            @mouseenter="emit('zoom', $event, active)" @mouseleave="emit('zoom-leave')"
            @click="emit('open-full', active)" @keydown.enter.prevent="emit('open-full', active)">
            <img :key="active.image" :src="active.image || '/images/origin-field.webp'"
              :alt="active.name" width="640" height="360" loading="lazy" @error="emit('image-error', $event)" decoding="async">
            <span class="dp-badge mono">SITE {{ String(bases.findIndex((b) => baseKey(b) === activeKey) + 1).padStart(2, '0') }}</span>
          </figure>
          <h3 class="font-display">{{ active.name }}</h3>
          <p class="dp-addr">📍 {{ active.address || '广州市从化区' }}</p>
          <p class="dp-desc">{{ active.description || '这一处基地的资料还在补充。' }}</p>
          <div class="dp-tags"><span>丝苗米</span><span>晚造</span><span>生态种植</span></div>
        </template>
        <p v-else class="dp-hint mono">把指针移到下面的产区上，这里会显示它的图和说明</p>
      </div>

      <ul class="drawer-list">
        <li v-for="(b, i) in bases" :key="b.id ?? b.name" :style="{ '--i': i }">
          <button type="button" class="dl-row" :class="{ on: activeKey === baseKey(b) }"
            @mouseenter="emit('preview', b)" @focus="emit('preview', b)" @click="emit('select', b)">
            <b class="mono">{{ String(i + 1).padStart(2, '0') }}</b>
            <span class="dl-text">
              <em>{{ b.name }}</em>
              <i>{{ b.address || '广州市从化区' }}</i>
            </span>
            <span class="dl-go" aria-hidden="true">→</span>
          </button>
        </li>
      </ul>
      <p class="drawer-foot mono">{{ bases.length }} SITES · 沿流溪河 · 北回归线穿境</p>
    </aside>
    <!-- 抽屉左沿的拉手：独立定位，不跟着抽屉滑动，点完它原地不动 -->
    <transition name="grip">
      <button v-if="open" class="drawer-grip" type="button"
        aria-label="收起全部产区" title="收起全部产区" @click="emit('close')">
        <span aria-hidden="true">›</span><em>收起</em>
      </button>
    </transition>
    </Teleport>
</template>

<script setup>
defineProps({
  open: { type: Boolean, default: false },
  bases: { type: Array, default: () => [] },
  active: { type: Object, default: null },
  activeKey: { type: String, default: '' }
})
const emit = defineEmits(['close', 'preview', 'select', 'zoom', 'zoom-leave', 'open-full', 'image-error'])

const baseKey = (b) => String(b.id ?? b.name)
</script>

<style scoped>
/* ---------- 全部产区抽屉 ---------- */
.drawer-mask {
  position: fixed; inset: 0; z-index: 300;
  background: rgba(2, 6, 10, .54);
  backdrop-filter: blur(2px);
  animation: mask-in .24s ease both;
}
@keyframes mask-in { from { opacity: 0; } to { opacity: 1; } }

.drawer {
  position: fixed; top: 0; right: 0; bottom: 0; z-index: 301;
  width: min(360px, 88vw);
  display: flex; flex-direction: column;
  padding: 18px 18px 14px;
  background: linear-gradient(180deg, rgba(12, 24, 34, .98), rgba(6, 12, 18, .99));
  border-left: 1px solid rgba(255, 198, 124, .26);
  box-shadow: -30px 0 60px -30px #000;
  transform: translateX(104%);
  transition: transform .42s cubic-bezier(.22, 1, .3, 1);
}
.drawer.open { transform: none; }

/* 抽屉左沿的竖向拉手：与详情卡的侧边拉手同一套语言 */
.drawer-grip {
  position: fixed;
  right: calc(min(360px, 88vw) - 1px);
  top: 50%;
  z-index: 302;
  width: 20px; height: 96px;
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 7px;
  padding: 0;
  border: 1px solid rgba(255, 206, 140, .5);
  border-right: 0;
  border-radius: 4px 0 0 4px;
  background: linear-gradient(180deg, rgba(40, 62, 80, .99), rgba(13, 25, 35, 1));
  color: rgba(255, 232, 198, .94);
  font-size: 11px; line-height: 1;
  cursor: pointer;
  box-shadow:
    0 18px 34px -16px #000,
    0 0 22px rgba(255, 186, 96, .16),
    inset 0 1px 0 rgba(255, 226, 186, .22);
  transform: translateY(-50%) translateZ(0);
  backface-visibility: hidden;
  will-change: transform;
  transition: border-color var(--dur-fast), color var(--dur-fast), background var(--dur-fast), box-shadow var(--dur-fast);
}
/* 进：淡入 + 从竖直方向展开一点，像把带子抽出来；出：原地淡掉，绝不跟着抽屉滑 */
.grip-enter-active { transition: opacity .26s ease, transform .32s var(--ease-out); }
.grip-leave-active { transition: opacity .12s ease; }
.grip-enter-from { opacity: 0; transform: translateY(-50%) translateZ(0) scaleY(.86); }
.grip-leave-to { opacity: 0; }
.drawer-grip em { font-style: normal; writing-mode: vertical-rl; font-family: var(--serif); font-size: 10px; letter-spacing: .26em; text-indent: .26em; }
.drawer-grip:hover {
  border-color: rgba(255, 226, 172, .82);
  color: #fff8ea;
  background: linear-gradient(180deg, rgba(54, 82, 102, 1), rgba(18, 33, 45, 1));
  box-shadow: 0 18px 34px -16px #000, 0 0 26px rgba(255, 200, 120, .3), inset 0 1px 0 rgba(255, 236, 204, .3);
}
.drawer-grip:hover span { transform: translateX(-2px); }
.drawer-grip span { display: block; transition: transform var(--dur-base); }

.drawer-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; padding-bottom: 12px; border-bottom: 1px solid rgba(120, 200, 230, .14); }
.drawer-head .kicker { color: rgba(255, 214, 152, .6); font-size: 8.5px; letter-spacing: .22em; }
.drawer-head h2 { margin: 4px 0 0; font-weight: 400; font-size: 19px; letter-spacing: .04em; color: #f2f8fc; }
.drawer-close {
  width: 26px; height: 26px;
  border: 1px solid rgba(150, 190, 215, .24);
  border-radius: 2px;
  background: transparent; color: rgba(206, 226, 238, .7);
  font-size: 11px; cursor: pointer;
  transition: border-color var(--dur-fast), color var(--dur-fast);
}
.drawer-close:hover { border-color: rgba(255, 214, 152, .6); color: #ffe9c8; }

.dpreview {
  padding: 12px 0 14px;
  border-bottom: 1px solid rgba(120, 200, 230, .14);
}
.dp-shot {
  position: relative;
  flex: 0 0 auto;
  aspect-ratio: 16 / 9;
  margin: 0 0 10px;
  overflow: hidden;
  border: 1px solid rgba(255, 198, 124, .22);
  border-radius: 2px;
  background: #071018;
}
.dp-shot img {
  display: block; width: 100%; height: 100%;
  aspect-ratio: 16 / 9; object-fit: cover;
  filter: grayscale(.24) sepia(.1) saturate(.92) brightness(.9);
  animation: shot-in var(--dur-scene, 260ms) var(--ease-out) both;
}
.dp-badge {
  position: absolute; left: 8px; top: 7px;
  padding: 2px 6px;
  border: 1px solid rgba(255, 214, 152, .4);
  border-radius: 2px;
  background: rgba(6, 14, 20, .72);
  color: rgba(255, 236, 208, .85);
  font-size: 8px; letter-spacing: .14em;
}
.dpreview h3 {
  margin: 0 0 4px;
  font-weight: 400; font-size: 15px; line-height: 1.45; letter-spacing: .02em;
  color: #fff6e6;
}
.dp-addr { margin: 0 0 6px; color: rgba(255, 214, 152, .76); font-size: 10.5px; }
.dp-desc {
  margin: 0;
  color: rgba(232, 240, 246, .6);
  font-family: var(--serif); font-size: 11.5px; line-height: 1.8;
  display: -webkit-box; -webkit-line-clamp: 3; line-clamp: 3; -webkit-box-orient: vertical;
  overflow: hidden;
}
.dp-tags { display: flex; gap: 5px; margin-top: 8px; }
.dp-tags span {
  padding: 2px 7px;
  border: 1px solid rgba(255, 198, 124, .2);
  border-radius: 999px;
  color: rgba(255, 226, 186, .62);
  font-size: 8.5px; letter-spacing: .05em;
}
.dp-hint { margin: 6px 0 0; color: rgba(150, 196, 214, .4); font-size: 9.5px; letter-spacing: .1em; }

.drawer-list { flex: 1 1 auto; margin: 8px 0 0; padding: 0; list-style: none; overflow-y: auto; scrollbar-width: thin; }
.drawer-list li + li { border-top: 1px solid rgba(120, 200, 230, .1); }
.dl-row {
  display: flex; align-items: center; gap: 10px;
  width: 100%; min-height: 50px; padding: 8px 6px;
  border: 0; background: transparent; text-align: left;
  cursor: pointer;
  transition: background var(--dur-fast), padding-left var(--dur-fast);
}
.dl-row > b { flex: none; width: 22px; color: rgba(255, 210, 150, .5); font-size: 9.5px; letter-spacing: .1em; font-weight: 400; }
.dl-text { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; }
.dl-text em { font-style: normal; color: rgba(232, 240, 246, .88); font-size: 12.5px; line-height: 1.5; }
.dl-text i { font-style: normal; color: rgba(160, 196, 214, .5); font-size: 10px; }
.dl-go { color: rgba(255, 198, 124, .35); font-size: 12px; transition: transform var(--dur-fast), color var(--dur-fast); }
.dl-row:hover { background: rgba(255, 186, 96, .07); padding-left: 10px; }
.dl-row:hover .dl-go { color: rgba(255, 214, 152, .85); transform: translateX(2px); }
.dl-row.on { background: rgba(255, 186, 96, .1); }
.dl-row.on > b { color: #ffe9c6; }
.dl-row.on .dl-text em { color: #fff6e6; }
/* 抽屉一拉开，条目自上而下逐条落位 */
.drawer.open .dl-row { animation: dl-in .46s var(--ease-out) both; animation-delay: calc(var(--i, 0) * 42ms + 90ms); }
@keyframes dl-in {
  from { opacity: 0; transform: translateX(14px); }
  to { opacity: 1; transform: none; }
}
.drawer.open .dpreview { animation: dp-in .42s var(--ease-out) both; }
@keyframes dp-in { from { opacity: 0; transform: translateY(-6px); } to { opacity: 1; transform: none; } }

.drawer-foot { margin: 10px 0 0; color: rgba(150, 196, 214, .34); font-size: 8.5px; letter-spacing: .16em; text-align: center; }
@keyframes shot-in { from { opacity: 0; transform: scale(1.04); } to { opacity: 1; transform: none; } }

/* 图片可点：指针变成放大镜 */
.dp-shot { cursor: zoom-in; }
.dp-shot:focus-visible { outline: 1px solid rgba(255, 214, 152, .7); outline-offset: 2px; }

@media (max-width: 980px) {
  .drawer { width: min(340px, 92vw); }
}

@media (prefers-reduced-motion: reduce) {
  .drawer { transition: none; }
}

/* ===== 重设计微调：展开图卷 ===== */
.drawer{border-left:3px double rgba(232,201,138,.55);background:linear-gradient(180deg,rgba(24,36,30,.99),rgba(10,18,15,.99))}
.drawer::before{content:"";position:absolute;left:0;top:0;bottom:0;width:7px;background:linear-gradient(90deg,#8f6a2c,#e8c98a 45%,#55401a);pointer-events:none}
.drawer-head{border-bottom:3px double rgba(232,201,138,.4)}
.drawer-head .kicker{color:#e8c98a;font-size:9.5px}
.drawer-head h2{font-family:var(--display);color:#faf6ea;letter-spacing:.08em}
.drawer-close{width:44px;height:44px;border-radius:3px;color:#f4eee0;border-color:rgba(232,201,138,.45)}
.drawer-grip{width:32px;border-color:rgba(232,201,138,.6);color:#faf6ea;background:linear-gradient(180deg,rgba(61,81,56,.99),rgba(24,36,30,1))}
.dp-shot{border:1px solid rgba(232,201,138,.5);box-shadow:inset 0 0 0 4px rgba(12,20,16,.6)}
.dp-badge{background:var(--cinnabar);border-color:#8f2b19;color:#faf6ea;border-radius:2px;transform:rotate(-2deg)}
.dpreview h3{font-family:var(--display);color:#faf6ea}
.dp-addr{color:#e8c98a}
.dp-desc{color:rgba(244,238,224,.86)}
.dp-tags span{border-radius:2px;border-color:rgba(232,201,138,.45);color:#f4eee0;padding:4px 9px}
.dl-row{min-height:56px;border-radius:2px}
.dl-row>b{width:30px;height:30px;display:grid;place-items:center;border:1px solid rgba(232,201,138,.45);border-radius:2px;color:#e8c98a;background:rgba(143,106,44,.16)}
.dl-row.on>b{background:var(--cinnabar);border-color:#8f2b19;color:#faf6ea;transform:rotate(-2deg)}
.dl-text em{color:#faf6ea}
.dl-text i{color:rgba(244,238,224,.68)}
.drawer-foot{color:rgba(244,238,224,.62)}
@media(prefers-reduced-motion:reduce){.drawer.open .dl-row,.drawer.open .dpreview,.dp-shot img{animation:none}.dl-row,.dl-go{transition:none}}

</style>
