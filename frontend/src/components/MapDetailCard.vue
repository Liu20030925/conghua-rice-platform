<template>
    <!-- 右：详情卡（独立一列，压不到地图） -->
    <aside class="side" :class="{ 'is-closed': !cardOpen }">
      <button class="side-rail" type="button" :aria-expanded="cardOpen" aria-controls="origin-detail"
        :aria-label="cardOpen ? '收起详情' : '展开详情'" @click="emit('toggle-card')">
        <span class="rail-caret" aria-hidden="true">{{ cardOpen ? '›' : '‹' }}</span>
        <span class="rail-text">{{ cardOpen ? '收起' : '产区详情' }}</span>
      </button>

      <div id="origin-detail" class="side-card" :class="{ 'is-empty': !active }" aria-live="polite">
        <span class="sc-glow" aria-hidden="true"></span>
        <template v-if="active">
          <div class="sc-head">
            <span class="sc-index mono">{{ idxLabel }}</span>
            <span class="sc-live mono"><i aria-hidden="true"></i>在产</span>
          </div>
          <figure v-if="active.image" class="sc-shot" role="button" tabindex="0" v-tilt="{ max: 6, lift: 5 }"
            @mouseenter="emit('zoom', $event, active)" @mouseleave="emit('zoom-leave')"
            @click="emit('open-full', active)" @keydown.enter.prevent="emit('open-full', active)">
            <img :key="active.image" :src="active.image" :alt="active.name" width="640" height="360" loading="lazy" @error="emit('image-error', $event)" decoding="async">
            <figcaption class="mono" data-depth style="--depth:30px">{{ idxLabel }}</figcaption>
            <span class="sc-zoom-hint mono" aria-hidden="true" data-depth style="--depth:22px">放大 ⌗</span>
          </figure>
          <h2 class="sc-name font-display">{{ active.name }}</h2>
          <p class="sc-addr">📍 {{ active.address || '广州市从化区' }}</p>
          <p class="sc-desc">{{ active.description || '这一处基地的资料还在补充。' }}</p>

          <dl class="sc-meta mono">
            <div><dt>经度</dt><dd>{{ fmtCoord(active.longitude, 'E') }}</dd></div>
            <div><dt>纬度</dt><dd>{{ fmtCoord(active.latitude, 'N') }}</dd></div>
            <div><dt>水系</dt><dd>流溪河</dd></div>
          </dl>

          <div class="sc-tags">
            <span>丝苗米</span><span>晚造</span><span>生态种植</span>
          </div>

          <div class="sc-actions">
            <button class="sc-locate" type="button" @click="emit('locate')">
              <span aria-hidden="true">⌖</span> 在图上定位
            </button>
            <button class="sc-switch" type="button" aria-label="下一处基地" @click="emit('next')">下一处 →</button>
          </div>
          <button class="sc-amap" type="button" @click="emit('open-amap', active)">在高德地图打开 ↗</button>

          <div class="sc-more">
            <p class="mono">同区其他 / OTHER SITES</p>
            <ul>
              <li v-for="b in others" :key="baseKey(b)">
                <button type="button" @click="emit('pick', b)">
                  <b class="mono">{{ String(indexOf(b) + 1).padStart(2, '0') }}</b>
                  <span>{{ b.name }}</span>
                  <em class="mono">→</em>
                </button>
              </li>
            </ul>
          </div>
          <p class="sc-foot mono">数据自平台基地档案 · 点图上光点可切换</p>
        </template>

        <template v-else>
          <span class="sc-index mono">SITE —</span>
          <h2 class="sc-name font-display">点一颗光点</h2>
          <p class="sc-desc">图上每颗光点都是一处种植基地，点它这里会换成那处的地址、水系与种植方式。</p>
          <div class="sc-tags"><span>丝苗米</span><span>北回归线</span><span>流溪河</span></div>
        </template>
      </div>
    </aside>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  bases: { type: Array, default: () => [] },
  active: { type: Object, default: null },
  activeKey: { type: String, default: '' },
  cardOpen: { type: Boolean, default: false }
})
const emit = defineEmits(['toggle-card', 'zoom', 'zoom-leave', 'open-full', 'image-error', 'locate', 'next', 'open-amap', 'pick'])

const baseKey = (b) => String(b.id ?? b.name)
const others = computed(() => props.bases.filter((b) => baseKey(b) !== props.activeKey).slice(0, 6))
const indexOf = (b) => props.bases.findIndex((x) => baseKey(x) === baseKey(b))
const idxLabel = computed(() => {
  const i = props.bases.findIndex((b) => baseKey(b) === props.activeKey)
  return `SITE ${String(i + 1).padStart(2, '0')} / ${String(props.bases.length).padStart(2, '0')}`
})

const fmtCoord = (v, dir) => {
  const n = Number(v)
  if (!Number.isFinite(n)) return '—'
  const d = Math.floor(Math.abs(n))
  const m = Math.round((Math.abs(n) - d) * 60)
  return `${d}°${String(m).padStart(2, '0')}′${dir}`
}
</script>

<style scoped>
/* ---------- 右列：详情卡 ---------- */
.side {
  position: relative;
  z-index: 4;
  flex: 0 0 auto;
  width: 300px;
  /* 不给最小高度：详情卡内容再长也只在卡片里滚，不把整页主体撑破、签廊被挤出屏幕 */
  min-height: 0;
  display: flex;
  align-items: stretch;
  transition: width .42s var(--ease-out);
}
.side.is-closed { width: 42px; }

.side-rail {
  flex: none;
  width: 42px;
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 9px;
  border: 1px solid rgba(110,220,245, .28);
  border-radius: 3px;
  background: linear-gradient(180deg, rgba(8,26,38, .94), rgba(5,17,25, .96));
  color: rgba(190,240,255, .78);
  cursor: pointer;
  transition: border-color var(--dur-fast), color var(--dur-fast), background var(--dur-fast);
}
.side-rail:hover { border-color: rgba(158,248,255, .62); color: #eaf8ff; }
.side:not(.is-closed) .side-rail { border-right: 0; border-radius: 3px 0 0 3px; }
.rail-caret { font-size: 12px; line-height: 1; opacity: .8; }
.rail-text { writing-mode: vertical-rl; font-family: var(--serif); font-size: 11.5px; letter-spacing: .28em; text-indent: .28em; }

.side-card {
  position: relative;
  flex: 1 1 auto;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 16px 16px 14px;
  overflow-y: auto;
  overflow-x: hidden;
  border: 1px solid rgba(110,220,245, .3);
  border-left: 0;
  border-radius: 0 3px 3px 0;
  background: linear-gradient(168deg, rgba(8,26,38, .95), rgba(5,17,25, .97));
  box-shadow: inset 0 0 40px rgba(58,200,230, .06);
  transition: opacity .3s ease, transform .3s var(--ease-out);
  scrollbar-width: thin;
}
.side.is-closed .side-card {
  opacity: 0;
  transform: translateX(10px);
  pointer-events: none;
  border-width: 0;
  padding: 0;
  overflow: hidden;
}
.sc-glow {
  position: absolute; inset: 0;
  border-radius: inherit;
  pointer-events: none;
  box-shadow: inset 0 0 30px rgba(58,200,230, .12);
}

.sc-shot {
  position: relative;
  flex: 0 0 auto;
  aspect-ratio: 16 / 9;
  margin: 10px 0 0;
  overflow: hidden;
  border: 1px solid rgba(110,220,245, .2);
  border-radius: 2px;
  background: #050d14;
}
.sc-shot img {
  display: block; width: 100%; height: 100%;
  aspect-ratio: 16 / 9; object-fit: cover;
  filter: grayscale(.28) sepia(.12) saturate(.9) brightness(.86);
  animation: shot-in var(--dur-scene, 260ms) var(--ease-out) both;
}
@keyframes shot-in { from { opacity: 0; transform: scale(1.04); } to { opacity: 1; transform: none; } }
.sc-shot figcaption {
  position: absolute; left: 8px; bottom: 6px;
  color: rgba(210,245,255, .8);
  font-size: 8px; letter-spacing: .16em;
  text-shadow: 0 1px 6px rgba(0, 0, 0, .9);
}

.sc-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.sc-index { color: rgba(158,248,255, .68); font-size: 8.5px; letter-spacing: .18em; }
.sc-live { display: inline-flex; align-items: center; gap: 5px; color: #9fe8d8; font-size: 8.5px; letter-spacing: .14em; }
.sc-live i { width: 5px; height: 5px; border-radius: 50%; background: #6fe3b0; box-shadow: 0 0 7px #6fe3b0; animation: live-dot 2s ease-in-out infinite; }
@keyframes live-dot { 0%, 100% { opacity: .4; } 50% { opacity: 1; } }

.sc-name {
  margin: 10px 0 5px;
  font-weight: 400; font-size: 17px; line-height: 1.4; letter-spacing: .02em;
  color: #eaf8ff;
}
.sc-addr { margin: 0 0 8px; color: rgba(158,248,255, .78); font-size: 11px; line-height: 1.6; }
.sc-desc {
  margin: 0;
  color: rgba(223,246,255, .86);
  font-family: var(--serif); font-size: 12px; line-height: 1.85;
  display: -webkit-box; -webkit-line-clamp: 5; line-clamp: 5; -webkit-box-orient: vertical;
  overflow: hidden;
}
.sc-meta { margin: 12px 0 0; padding: 8px 0 0; border-top: 1px solid rgba(158,248,255, .14); }
.sc-meta div { display: flex; justify-content: space-between; gap: 10px; padding: 3px 0; }
.sc-meta dt { color: rgba(190,225,240, .72); font-size: 8.5px; letter-spacing: .14em; }
.sc-meta dd { margin: 0; color: #dff6ff; font-size: 9.5px; letter-spacing: .05em; }

.sc-tags { display: flex; flex-wrap: wrap; gap: 5px; margin-top: 10px; }
.sc-tags span {
  padding: 2px 8px;
  border: 1px solid rgba(110,220,245, .22);
  border-radius: 999px;
  color: rgba(190,240,255, .68);
  font-size: 9px; letter-spacing: .06em;
}

.sc-actions { display: flex; gap: 6px; margin-top: 12px; }
.sc-locate {
  flex: 1;
  display: flex; align-items: center; justify-content: center; gap: 6px;
  min-height: 36px;
  border: 1px solid rgba(110,220,245, .4);
  border-radius: 2px;
  background: linear-gradient(180deg, rgba(58,200,230, .14), rgba(58,200,230, .03));
  color: rgba(210,245,255, .92);
  font-family: var(--serif); font-size: 11.5px; letter-spacing: .08em;
  cursor: pointer;
  transition: background var(--dur-base), border-color var(--dur-base);
}
.sc-locate:hover { background: rgba(58,200,230, .22); border-color: rgba(158,248,255, .68); }
.sc-switch {
  flex: none; min-height: 36px; padding: 0 11px;
  border: 1px solid rgba(58,182,206, .4);
  border-radius: 2px;
  background: transparent;
  color: #dff6ff;
  font-size: 11px; letter-spacing: .04em;
  cursor: pointer;
  transition: border-color var(--dur-fast), color var(--dur-fast);
}
.sc-switch:hover { border-color: rgba(110,220,245, .7); color: #fffdf7; }
.sc-amap {
  margin-top: 6px;
  min-height: 26px;
  border: 0; background: transparent;
  color: #a9c6cf;
  font-size: 10px; letter-spacing: .04em;
  cursor: pointer;
  transition: color var(--dur-fast);
}
.sc-amap:hover { color: #dff6ff; }
.sc-more { margin-top: 14px; }
.sc-more > p {
  margin: 0 0 6px;
  color: rgba(110,220,245, .75);
  font-size: 8px; letter-spacing: .18em;
}
.sc-more ul { margin: 0; padding: 0; list-style: none; }
.sc-more li + li { border-top: 1px solid rgba(58,182,206, .14); }
.sc-more button {
  display: flex; align-items: baseline; gap: 8px;
  width: 100%; padding: 6px 2px;
  border: 0; background: transparent; text-align: left;
  color: rgba(223,246,255, .9);
  font-size: 11px; line-height: 1.5;
  cursor: pointer;
  transition: color var(--dur-fast), padding-left var(--dur-fast);
}
.sc-more button b { flex: none; width: 18px; color: rgba(110,220,245, .85); font-size: 8.5px; font-weight: 400; }
.sc-more button span { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sc-more button em { font-style: normal; color: rgba(110,220,245, .6); font-size: 10px; }
.sc-more button:hover { color: #eaf8ff; padding-left: 6px; }
.sc-more button:hover em { color: rgba(158,248,255, .8); }

.sc-foot {
  margin: auto 0 0;
  padding-top: 10px;
  border-top: 1px dashed rgba(58,182,206, .2);
  color: rgba(190,225,240, .72);
  font-size: 8.5px; letter-spacing: .1em; line-height: 1.7;
}

/* ---------- 悬停大图：卡片里的图看不清细节，指针一放就弹一张大的 ---------- */
.sc-zoom-hint {
  position: absolute; right: 8px; bottom: 6px;
  color: rgba(223,246,255, .72);
  font-size: 8px; letter-spacing: .12em;
  opacity: 0;
  transition: opacity var(--dur-fast);
}
.sc-shot:hover .sc-zoom-hint { opacity: 1; }

/* 图片可点：指针变成放大镜 */
.sc-shot { cursor: zoom-in; }
.sc-shot:focus-visible { outline: 1px solid rgba(158,248,255, .7); outline-offset: 2px; }

@media (max-width: 980px) {
  /* 卡片变成底部浮层，收起时不占位 */
  .side {
    position: fixed;
    left: 8px; right: 8px; bottom: 56px;
    width: auto;
    max-height: 62vh;
    z-index: 303;
    transform: none;
  }
  .side.is-closed { display: none; }
  .side-rail { display: none; }
  .side-card { border: 1px solid rgba(110,220,245, .3); border-radius: 4px; }
}

@media (prefers-reduced-motion: reduce) {
  .side, .side-card { transition: none; }
  .sc-live i { animation: none; }
}

/* ===== 重设计微调：舆图签 ===== */
.side.is-closed{width:44px}
.side-rail{width:44px;border-color:rgba(110,220,245,.45);background:linear-gradient(180deg,rgba(8,26,38,.95),rgba(5,17,25,.97));color:#6edcf5}
.side-card{border-color:rgba(110,220,245,.45);background:linear-gradient(168deg,rgba(8,26,38,.96),rgba(5,17,25,.98));box-shadow:inset 0 0 0 4px rgba(5,17,25,.55),inset 0 0 0 5px rgba(110,220,245,.18)}
.sc-index{color:#6edcf5;font-size:9.5px}
.sc-name{font-family:var(--display);color:#eaf8ff}
.sc-addr{color:#6edcf5}
.sc-desc{color:rgba(223,246,255,.86)}
.sc-shot{border:1px solid rgba(110,220,245,.5);box-shadow:inset 0 0 0 4px rgba(5,17,25,.6)}
.sc-meta{border-top:3px double rgba(110,220,245,.35)}
.sc-meta dt{color:rgba(223,246,255,.66)}
.sc-meta dd{color:#eaf8ff}
.sc-tags span{border-radius:2px;border-color:rgba(110,220,245,.45);color:#dff6ff;padding:4px 9px}
.sc-locate,.sc-switch{min-height:44px;border-radius:3px}
.sc-locate{background:var(--cinnabar);border-color:#8f2b19;color:#eaf8ff;box-shadow:inset 0 0 0 1.5px rgba(223,246,255,.5)}
.sc-locate:hover{background:#8f2b19;border-color:#8f2b19}
.sc-switch{color:#dff6ff;border-color:rgba(110,220,245,.45)}
.sc-amap{min-height:44px;color:#a9c6cf}
.sc-more button{min-height:44px;color:rgba(223,246,255,.9)}
.sc-more button b{color:#6edcf5}
.sc-foot{color:rgba(223,246,255,.74)}
@media(prefers-reduced-motion:reduce){.sc-shot img{animation:none}.sc-live i{animation:none}}


/* ===== 3D 升级：田块实景签 ===== */
/* 实景图可倾斜，图注浮出纸面；卡顶一道流溪河水纹 */
.sc-shot{box-shadow:0 14px 26px -16px rgba(0,0,0,.75),inset 0 0 0 4px rgba(5,17,25,.6)}
.sc-shot figcaption{background:rgba(5,13,20,.72);border:1px solid rgba(110,220,245,.45);border-radius:2px;padding:2px 7px}
.sc-glow{background:linear-gradient(90deg,transparent,rgba(127,163,173,.5),rgba(110,220,245,.65),rgba(127,163,173,.5),transparent) top/200% 2px no-repeat;animation:river-flow 5s linear infinite}
@keyframes river-flow{from{background-position:200% 0}to{background-position:-100% 0}}
.sc-name{text-shadow:0 1px 0 rgba(110,220,245,.4),0 4px 14px rgba(0,0,0,.5)}
/* 在产光点：青绿光点 + 水波涟漪 */
.sc-live i{animation:live-ripple 2.4s ease-out infinite}
@keyframes live-ripple{0%{box-shadow:0 0 0 0 rgba(80,220,190,.65),0 0 7px #6fe3b0}70%{box-shadow:0 0 0 8px rgba(80,220,190,0),0 0 7px #6fe3b0}100%{box-shadow:0 0 0 8px rgba(80,220,190,0),0 0 7px #6fe3b0}}
.sc-live i{background:#6fe3b0}
.sc-tags span{transition:transform var(--dur-fast),border-color var(--dur-fast),color var(--dur-fast)}
.sc-tags span:hover{transform:translateY(-2px) rotate(-1deg);border-color:rgba(110,220,245,.7);color:#eaf8ff}
@media(prefers-reduced-motion:reduce){.sc-glow,.sc-live i{animation:none}.sc-tags span{transition:none}.sc-tags span:hover{transform:none}}


/* ===== 空隙修正：卡加宽贴边、细暖金滚动条、间距收紧 ===== */
.side { width: 344px; }
.side-rail { width: 36px; }
.side.is-closed { width: 36px; }
.side-card {
  padding: 16px 18px 12px;
  scrollbar-width: thin;
  scrollbar-color: rgba(58,182,206, .55) rgba(5,13,20, .6);
}
.side-card::-webkit-scrollbar { width: 6px; }
.side-card::-webkit-scrollbar-track { background: rgba(5,13,20, .6); }
.side-card::-webkit-scrollbar-thumb {
  background: rgba(58,182,206, .55);
  border-radius: 3px;
}
.side-card::-webkit-scrollbar-thumb:hover { background: rgba(58,182,206, .85); }
.sc-desc { -webkit-line-clamp: 4; line-clamp: 4; }
.sc-meta { margin-top: 10px; }
.sc-tags { margin-top: 8px; }
.sc-actions { margin-top: 10px; }
.sc-amap { min-height: 36px; margin-top: 2px; }
.sc-more { margin-top: 10px; }
.sc-more button { min-height: 38px; padding: 4px 2px; }
.sc-foot { padding-top: 8px; }
@media (max-width: 980px) {
  .side { width: auto; }
}

/* ===== 回冷青 + 单层边框/单道柔影 ===== */
.side-rail {
  border: 1px solid rgba(110,220,245,.4);
  background: rgba(5,17,25,.94);
  color: #6edcf5;
  box-shadow: none;
}
.side:not(.is-closed) .side-rail { border-right: 0; }
.side-card {
  border: 1px solid rgba(110,220,245,.4);
  border-left: 0;
  background: rgba(5,17,25,.96);
  box-shadow: 0 18px 36px -24px rgba(0,0,0,.9);
}
.sc-glow { box-shadow: none; background: none; animation: none; }
.sc-shot { border: 1px solid rgba(110,220,245,.4); box-shadow: none; }
.sc-shot figcaption { background: rgba(5,13,20,.78); border: 1px solid rgba(110,220,245,.4); }
.sc-name { text-shadow: none; }
.sc-meta { border-top: 1px solid rgba(110,220,245,.28); }
.sc-locate { box-shadow: none; }
.sc-locate:hover { box-shadow: none; }
.sc-tags span:hover { transform: none; }
@media (max-width: 980px) {
  .side-card { border: 1px solid rgba(110,220,245,.4); }
}

/* 右侧栏图片尺寸修正：定高 16:9，不被 flex 压缩，去灰滤镜 */
.sc-shot {
  flex: none;
  width: 100%;
  height: 172px;
  aspect-ratio: auto;
}
.sc-shot img {
  width: 100%;
  height: 100%;
  aspect-ratio: auto;
  object-fit: cover;
  object-position: center;
  filter: none;
}
</style>
