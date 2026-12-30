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
          <figure class="dp-shot" role="button" tabindex="0" v-tilt="{ max: 5, lift: 4 }"
            @mouseenter="emit('zoom', $event, active)" @mouseleave="emit('zoom-leave')"
            @click="emit('open-full', active)" @keydown.enter.prevent="emit('open-full', active)">
            <img :key="active.image" :src="active.image || '/images/origin-field.webp'"
              :alt="active.name" width="640" height="360" loading="lazy" @error="emit('image-error', $event)" decoding="async">
            <span class="dp-badge mono" data-depth style="--depth:26px">SITE {{ String(bases.findIndex((b) => baseKey(b) === activeKey) + 1).padStart(2, '0') }}</span>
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
  background: rgba(4,10,16, .56);
  backdrop-filter: blur(2px);
  animation: mask-in .24s ease both;
}
@keyframes mask-in { from { opacity: 0; } to { opacity: 1; } }

.drawer {
  position: fixed; top: 0; right: 0; bottom: 0; z-index: 301;
  width: min(360px, 88vw);
  display: flex; flex-direction: column;
  padding: 18px 18px 14px;
  background: linear-gradient(180deg, rgba(8,26,38, .99), rgba(5,13,20, .99));
  border-left: 1px solid rgba(110,220,245, .26);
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
  border: 1px solid rgba(158,248,255, .5);
  border-right: 0;
  border-radius: 4px 0 0 4px;
  background: linear-gradient(180deg, rgba(20,80,110, .99), rgba(8,26,38, 1));
  color: rgba(200,242,255, .94);
  font-size: 11px; line-height: 1;
  cursor: pointer;
  box-shadow:
    0 18px 34px -16px #000,
    0 0 22px rgba(58,200,230, .16),
    inset 0 1px 0 rgba(190,240,255, .22);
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
  border-color: rgba(190,240,255, .82);
  color: #eaf8ff;
  background: linear-gradient(180deg, rgba(30,110,150, 1), rgba(10,32,46, 1));
  box-shadow: 0 18px 34px -16px #000, 0 0 26px rgba(110,220,245, .3), inset 0 1px 0 rgba(210,245,255, .3);
}
.drawer-grip:hover span { transform: translateX(-2px); }
.drawer-grip span { display: block; transition: transform var(--dur-base); }

.drawer-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; padding-bottom: 12px; border-bottom: 1px solid rgba(58,182,206, .22); }
.drawer-head .kicker { color: rgba(158,248,255, .6); font-size: 8.5px; letter-spacing: .22em; }
.drawer-head h2 { margin: 4px 0 0; font-weight: 400; font-size: 19px; letter-spacing: .04em; color: #dff6ff; }
.drawer-close {
  width: 26px; height: 26px;
  border: 1px solid rgba(58,182,206, .4);
  border-radius: 2px;
  background: transparent; color: #dff6ff;
  font-size: 11px; cursor: pointer;
  transition: border-color var(--dur-fast), color var(--dur-fast);
}
.drawer-close:hover { border-color: rgba(158,248,255, .6); color: #dff6ff; }

.dpreview {
  padding: 12px 0 14px;
  border-bottom: 1px solid rgba(58,182,206, .22);
}
.dp-shot {
  position: relative;
  flex: 0 0 auto;
  aspect-ratio: 16 / 9;
  margin: 0 0 10px;
  overflow: hidden;
  border: 1px solid rgba(110,220,245, .22);
  border-radius: 2px;
  background: #050d14;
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
  border: 1px solid rgba(158,248,255, .4);
  border-radius: 2px;
  background: rgba(5,17,25, .85);
  color: rgba(210,245,255, .85);
  font-size: 8px; letter-spacing: .14em;
}
.dpreview h3 {
  margin: 0 0 4px;
  font-weight: 400; font-size: 15px; line-height: 1.45; letter-spacing: .02em;
  color: #eaf8ff;
}
.dp-addr { margin: 0 0 6px; color: rgba(158,248,255, .76); font-size: 10.5px; }
.dp-desc {
  margin: 0;
  color: rgba(223,246,255, .86);
  font-family: var(--serif); font-size: 11.5px; line-height: 1.8;
  display: -webkit-box; -webkit-line-clamp: 3; line-clamp: 3; -webkit-box-orient: vertical;
  overflow: hidden;
}
.dp-tags { display: flex; gap: 5px; margin-top: 8px; }
.dp-tags span {
  padding: 2px 7px;
  border: 1px solid rgba(110,220,245, .2);
  border-radius: 999px;
  color: rgba(190,240,255, .62);
  font-size: 8.5px; letter-spacing: .05em;
}
.dp-hint { margin: 6px 0 0; color: rgba(190,225,240, .74); font-size: 9.5px; letter-spacing: .1em; }

.drawer-list { flex: 1 1 auto; margin: 8px 0 0; padding: 0; list-style: none; overflow-y: auto; scrollbar-width: thin; }
.drawer-list li + li { border-top: 1px solid rgba(58,182,206, .16); }
.dl-row {
  display: flex; align-items: center; gap: 10px;
  width: 100%; min-height: 50px; padding: 8px 6px;
  border: 0; background: transparent; text-align: left;
  cursor: pointer;
  transition: background var(--dur-fast), padding-left var(--dur-fast);
}
.dl-row > b { flex: none; width: 22px; color: rgba(110,220,245, .85); font-size: 9.5px; letter-spacing: .1em; font-weight: 400; }
.dl-text { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; }
.dl-text em { font-style: normal; color: #dff6ff; font-size: 12.5px; line-height: 1.5; }
.dl-text i { font-style: normal; color: rgba(190,225,240, .74); font-size: 10px; }
.dl-go { color: rgba(110,220,245, .6); font-size: 12px; transition: transform var(--dur-fast), color var(--dur-fast); }
.dl-row:hover { background: rgba(58,200,230, .07); padding-left: 10px; }
.dl-row:hover .dl-go { color: rgba(158,248,255, .85); transform: translateX(2px); }
.dl-row.on { background: rgba(58,200,230, .1); }
.dl-row.on > b { color: #eaf8ff; }
.dl-row.on .dl-text em { color: #eaf8ff; }
/* 抽屉一拉开，条目自上而下逐条落位 */
.drawer.open .dl-row { animation: dl-in .46s var(--ease-out) both; animation-delay: calc(var(--i, 0) * 42ms + 90ms); }
@keyframes dl-in {
  from { opacity: 0; transform: translateX(14px); }
  to { opacity: 1; transform: none; }
}
.drawer.open .dpreview { animation: dp-in .42s var(--ease-out) both; }
@keyframes dp-in { from { opacity: 0; transform: translateY(-6px); } to { opacity: 1; transform: none; } }

.drawer-foot { margin: 10px 0 0; color: rgba(190,225,240, .74); font-size: 8.5px; letter-spacing: .16em; text-align: center; }
@keyframes shot-in { from { opacity: 0; transform: scale(1.04); } to { opacity: 1; transform: none; } }

/* 图片可点：指针变成放大镜 */
.dp-shot { cursor: zoom-in; }
.dp-shot:focus-visible { outline: 1px solid rgba(158,248,255, .7); outline-offset: 2px; }

@media (max-width: 980px) {
  .drawer { width: min(340px, 92vw); }
}

@media (prefers-reduced-motion: reduce) {
  .drawer { transition: none; }
}

/* ===== 重设计微调：展开图卷 ===== */
.drawer{border-left:3px double rgba(110,220,245,.55);background:linear-gradient(180deg,rgba(8,26,38,.99),rgba(5,13,20,.99))}
.drawer::before{content:"";position:absolute;left:0;top:0;bottom:0;width:7px;background:linear-gradient(90deg,#1f7d9c,#6edcf5 45%,#0a4a63);pointer-events:none}
.drawer-head{border-bottom:3px double rgba(110,220,245,.4)}
.drawer-head .kicker{color:#6edcf5;font-size:9.5px}
.drawer-head h2{font-family:var(--display);color:#eaf8ff;letter-spacing:.08em}
.drawer-close{width:44px;height:44px;border-radius:3px;color:#dff6ff;border-color:rgba(110,220,245,.45)}
.drawer-grip{width:32px;border-color:rgba(110,220,245,.6);color:#eaf8ff;background:linear-gradient(180deg,rgba(20,80,110,.99),rgba(24,36,30,1))}
.dp-shot{border:1px solid rgba(110,220,245,.5);box-shadow:inset 0 0 0 4px rgba(5,17,25,.6)}
.dp-badge{background:var(--cinnabar);border-color:#8f2b19;color:#eaf8ff;border-radius:2px;transform:rotate(-2deg)}
.dpreview h3{font-family:var(--display);color:#eaf8ff}
.dp-addr{color:#6edcf5}
.dp-desc{color:rgba(223,246,255,.86)}
.dp-tags span{border-radius:2px;border-color:rgba(110,220,245,.45);color:#dff6ff;padding:4px 9px}
.dl-row{min-height:56px;border-radius:2px}
.dl-row>b{width:30px;height:30px;display:grid;place-items:center;border:1px solid rgba(110,220,245,.45);border-radius:2px;color:#6edcf5;background:rgba(30,130,170,.16)}
.dl-row.on>b{background:var(--cinnabar);border-color:#8f2b19;color:#eaf8ff;transform:rotate(-2deg)}
.dl-text em{color:#eaf8ff}
.dl-text i{color:rgba(223,246,255,.68)}
.drawer-foot{color:rgba(223,246,255,.74)}
@media(prefers-reduced-motion:reduce){.drawer.open .dl-row,.drawer.open .dpreview,.dp-shot img{animation:none}.dl-row,.dl-go{transition:none}}


/* ===== 3D 升级：沿河基地册 ===== */
/* 预览实景倾斜、编号签浮起；列表行像田埂签牌逐张抬起 */
.dp-shot{box-shadow:0 16px 30px -18px rgba(0,0,0,.8),inset 0 0 0 4px rgba(5,17,25,.6)}
.dl-row{transition:background var(--dur-fast),padding-left var(--dur-fast),transform var(--dur-fast),box-shadow var(--dur-fast)}
.dl-row:hover{transform:translateX(3px) translateY(-1px);box-shadow:0 10px 20px -14px rgba(0,0,0,.85),inset 2px 0 0 #3ab6ce}
.dl-row.on{box-shadow:inset 2px 0 0 var(--cinnabar),inset 0 0 16px rgba(58,182,206,.1)}
.dl-row>b{box-shadow:0 2px 0 rgba(10,60,80,.55)}
.dl-row.on>b{box-shadow:0 3px 8px -3px rgba(0,0,0,.7)}
.drawer-foot{position:relative;padding-top:10px}
.drawer-foot::before{content:"";position:absolute;left:0;right:0;top:0;height:2px;background:linear-gradient(90deg,transparent,rgba(127,163,173,.55),rgba(110,220,245,.6),rgba(127,163,173,.55),transparent);background-size:200% 100%;animation:river-flow 5s linear infinite}
@keyframes river-flow{from{background-position:200% 0}to{background-position:-100% 0}}
@media(prefers-reduced-motion:reduce){.drawer-foot::before{animation:none}.dl-row{transition:none}.dl-row:hover{transform:none}}


/* ===== 空隙修正：细暖金滚动条、左金边不压内容、底部收紧 ===== */
.drawer { padding: 18px 18px 12px 26px; }
.drawer-list {
  scrollbar-width: thin;
  scrollbar-color: rgba(58,182,206, .55) rgba(5,13,20, .6);
  padding-right: 4px;
}
.drawer-list::-webkit-scrollbar { width: 6px; }
.drawer-list::-webkit-scrollbar-track { background: rgba(5,13,20, .6); }
.drawer-list::-webkit-scrollbar-thumb {
  background: rgba(58,182,206, .55);
  border-radius: 3px;
}
.drawer-list::-webkit-scrollbar-thumb:hover { background: rgba(58,182,206, .85); }
.drawer-foot { margin-top: 8px; }
.dpreview { padding: 10px 0 12px; }
@media (max-width: 980px) {
  .drawer-grip { right: calc(min(340px, 92vw) - 1px); }
}

/* ===== 回冷青 + 单层边框/单道柔影 ===== */
.drawer {
  border-left: 1px solid rgba(110,220,245,.4);
  background: rgba(5,13,20,.98);
  box-shadow: -24px 0 48px -28px rgba(0,0,0,.9);
}
.drawer::before { content: none; }
.drawer-head { border-bottom: 1px solid rgba(110,220,245,.3); }
.drawer-grip {
  border: 1px solid rgba(110,220,245,.5);
  border-right: 0;
  background: rgba(8,26,38,.98);
  color: #dff6ff;
  box-shadow: -12px 12px 28px -18px rgba(0,0,0,.9);
}
.drawer-grip:hover {
  border-color: rgba(158,248,255,.7);
  background: rgba(10,38,56,.98);
  box-shadow: -12px 12px 28px -18px rgba(0,0,0,.9);
}
.dp-shot { border: 1px solid rgba(110,220,245,.4); box-shadow: none; }
.dl-row:hover { transform: none; box-shadow: none; background: rgba(58,182,206,.1); }
.dl-row.on { box-shadow: none; background: rgba(58,182,206,.14); }
.dl-row > b { box-shadow: none; }
.dl-row.on > b { box-shadow: none; transform: none; }
.drawer-foot::before { display: none; }
@media (prefers-reduced-motion: reduce) {
  .drawer, .dl-row { transition: none; }
}
</style>
