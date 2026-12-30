<template>
  <!-- 档案首页：只保留一次核心信息，积分与问答不再在多张卡里重复。 -->
  <section class="identity-hero" aria-labelledby="identity-name" v-gather="{ dir: 'left', fx: 'fly', delay: 60 }">
    <svg class="identity-ear" viewBox="0 0 60 150" aria-hidden="true">
      <path d="M30 0v30" class="string" />
      <path d="M30 30C32 66 34 100 38 136" class="stem" />
      <g class="grains">
        <ellipse cx="40" cy="48" rx="5" ry="11" transform="rotate(22 40 48)" />
        <ellipse cx="26" cy="40" rx="5" ry="11" transform="rotate(-14 26 40)" />
        <ellipse cx="42" cy="72" rx="5" ry="11" transform="rotate(26 42 72)" />
        <ellipse cx="28" cy="64" rx="5" ry="11" transform="rotate(-12 28 64)" />
        <ellipse cx="43" cy="96" rx="5" ry="11" transform="rotate(24 43 96)" />
      </g>
    </svg>
    <div class="identity-avatar" data-depth style="--depth:26px">
      <el-upload :show-file-list="false" accept="image/jpeg,image/png,image/webp"
        :before-upload="beforeAvatar" :http-request="uploadAvatar" class="avatar-uploader">
        <div class="avatar-wrap">
          <el-avatar :size="104" :src="user?.avatar || undefined" class="avatar">{{ (user?.nickname || user?.username || '用').slice(0, 1) }}</el-avatar>
          <span class="avatar-mask" aria-hidden="true">更换头像</span>
        </div>
        <span class="avatar-hint mono">点击更换 / JPG · PNG · WEBP</span>
      </el-upload>
    </div>

    <div class="identity-main">
      <p class="paper-kicker">OBSERVER PROFILE / 观测员资料</p>
      <div class="identity-name-row">
        <h2 id="identity-name" class="font-callig">{{ user?.nickname || user?.username }}</h2>
        <span class="role-chip">{{ user?.userType === 1 ? '管理员' : '消费者' }}</span>
      </div>
      <p class="identity-account">@{{ user?.username }} · 从化香米知识科普平台</p>
      <div class="identity-actions">
        <button type="button" @click="emit('edit-nickname')">编辑昵称 <span aria-hidden="true">↗</span></button>
        <button type="button" @click="emit('change-password')">修改密码 <span aria-hidden="true">↗</span></button>
      </div>
    </div>

    <div class="identity-ledger">
      <div class="ink-tile" v-tilt="{ max: 8, lift: 7 }"><i class="ear-ico" data-depth style="--depth:30px" aria-hidden="true"><svg viewBox="0 0 14 20"><path class="s" d="M7 1C6.4 7 6 13 5 19"/><ellipse class="g" cx="4.6" cy="4" rx="1.8" ry="3.4" transform="rotate(-22 4.6 4)"/><ellipse class="g" cx="8.6" cy="3" rx="1.8" ry="3.4" transform="rotate(16 8.6 3)"/><ellipse class="g" cx="4.2" cy="9" rx="1.8" ry="3.4" transform="rotate(-20 4.2 9)"/><ellipse class="g" cx="8.2" cy="8" rx="1.8" ry="3.4" transform="rotate(14 8.2 8)"/></svg></i><b ref="statPoints" class="font-display">{{ isAdmin ? '—' : (user?.points ?? 0) }}</b><span>{{ isAdmin ? '积分（不计）' : '当前积分' }}</span></div>
      <i aria-hidden="true"></i>
      <div class="ink-tile" v-tilt="{ max: 8, lift: 7 }"><i class="ear-ico" data-depth style="--depth:30px" aria-hidden="true"><svg viewBox="0 0 14 20"><path class="s" d="M7 1C6.4 7 6 13 5 19"/><ellipse class="g" cx="4.6" cy="4" rx="1.8" ry="3.4" transform="rotate(-22 4.6 4)"/><ellipse class="g" cx="8.6" cy="3" rx="1.8" ry="3.4" transform="rotate(16 8.6 3)"/><ellipse class="g" cx="4.2" cy="9" rx="1.8" ry="3.4" transform="rotate(-20 4.2 9)"/><ellipse class="g" cx="8.2" cy="8" rx="1.8" ry="3.4" transform="rotate(14 8.2 8)"/></svg></i><b ref="statQa" class="font-display">{{ total }}</b><span>问答记录</span></div>
      <i aria-hidden="true"></i>
      <div class="ink-tile" v-tilt="{ max: 8, lift: 7 }"><i class="ear-ico" data-depth style="--depth:30px" aria-hidden="true"><svg viewBox="0 0 14 20"><path class="s" d="M7 1C6.4 7 6 13 5 19"/><ellipse class="g" cx="4.6" cy="4" rx="1.8" ry="3.4" transform="rotate(-22 4.6 4)"/><ellipse class="g" cx="8.6" cy="3" rx="1.8" ry="3.4" transform="rotate(16 8.6 3)"/><ellipse class="g" cx="4.2" cy="9" rx="1.8" ry="3.4" transform="rotate(-20 4.2 9)"/><ellipse class="g" cx="8.2" cy="8" rx="1.8" ry="3.4" transform="rotate(14 8.2 8)"/></svg></i><b ref="statAnswered" class="font-display">{{ totalAnswered }}</b><span>累计答题</span></div>
      <span class="ledger-seal font-callig" aria-hidden="true">档</span>
    </div>
  </section>

  <!-- 学习动线：像首页「六条小径」的编号清单，不再是五张相同卡片。 -->
  <nav class="learning-index" aria-label="学习与功能入口" v-gather="{ dir: 'up', fx: 'fly', delay: 120 }">
    <router-link to="/quiz" class="learning-link">
      <span class="mono">01</span><div><b>答题闯关</b><small>{{ isAdmin ? '巡检入口 · 不计积分' : '十题一册 · 累计积分' }}</small></div><i aria-hidden="true">↗</i>
    </router-link>
    <router-link to="/adaptive" class="learning-link">
      <span class="mono">02</span><div><b>AI 出题官</b><small>按薄弱点自适应出题</small></div><i aria-hidden="true">↗</i>
    </router-link>
    <router-link to="/mistakes" class="learning-link">
      <span class="mono">03</span><div><b>错题本</b><small>查看错因与 AI 讲解</small></div><i aria-hidden="true">↗</i>
    </router-link>
    <router-link to="/qa" class="learning-link">
      <span class="mono">04</span><div><b>稻香 AI 问答</b><small>知识库溯源解答</small></div><i aria-hidden="true">↗</i>
    </router-link>
    <button type="button" class="learning-link" @click="emit('open-flashcards')">
      <span class="mono">05</span><div><b>记忆闪卡</b><small>翻转复习薄弱知识</small></div><i aria-hidden="true">↗</i>
    </button>
  </nav>
</template>

<script setup>
import { ref } from 'vue'

defineProps({
  user: { type: Object, default: null },
  isAdmin: { type: Boolean, default: false },
  total: { type: Number, default: 0 },
  totalAnswered: { type: Number, default: 0 },
  beforeAvatar: { type: Function, default: null },
  uploadAvatar: { type: Function, default: null }
})
const emit = defineEmits(['edit-nickname', 'change-password', 'open-flashcards'])

/* 三处统计数字的 DOM 引用：滚动动画仍由父级 Personal 驱动 */
const statPoints = ref(null)
const statQa = ref(null)
const statAnswered = ref(null)
defineExpose({ statPoints, statQa, statAnswered })
</script>

<style scoped>
/* ---------- 个人档案卷首 ---------- */
.identity-hero { position: relative; display: grid; grid-template-columns: 150px minmax(0, 1fr) auto; gap: clamp(20px, 3vw, 42px); align-items: center; padding: 28px 0 30px; border-block: 1px solid var(--line-strong); }
/* 主题元素：卷首押角干稻穗 + 账尾朱砂档印 */
.identity-ear { position: absolute; right: 4px; top: -10px; width: 40px; height: 100px; opacity: .75; pointer-events: none; transform: rotate(-6deg); }
.identity-ear .string { stroke: var(--line-strong); stroke-width: 1.4; fill: none; }
.identity-ear .stem { stroke: var(--green-deep); stroke-width: 1.6; fill: none; }
.identity-ear .grains ellipse { fill: rgba(143, 106, 44, .32); stroke: rgba(85, 64, 26, .5); stroke-width: .8; }
.ledger-seal {
  align-self: center; margin-left: 14px; width: 40px; height: 40px;
  display: grid; place-items: center; flex: none;
  border: 2px solid var(--cinnabar); color: var(--cinnabar);
  font-size: 22px; transform: rotate(-4deg);
  box-shadow: 0 0 0 1px rgba(166, 51, 31, .25) inset;
  animation: seal-drop .24s var(--ease-out) both;
}
@keyframes seal-drop { from { opacity: 0; transform: scale(1.6) rotate(-14deg); } to { opacity: 1; transform: scale(1) rotate(-4deg); } }
.identity-avatar { display: flex; justify-content: center; }
.avatar-uploader { cursor: pointer; }
.avatar-uploader :deep(.el-upload) { display: flex; flex-direction: column; align-items: center; gap: 10px; }
.avatar-wrap { position: relative; display: inline-block; border-radius: 50%; }
.avatar-wrap::before { content: ""; position: absolute; inset: -7px; border: 1px solid var(--gold); border-radius: 50%; opacity: .62; }
.avatar { background: var(--green-deep); border: 3px solid var(--paper-warm); color: var(--paper-warm); font-family: var(--display); font-size: 34px; box-shadow: 0 0 0 1px var(--line-strong), var(--shadow-soft); transition: transform .18s var(--ease-out); }
.avatar-mask { position: absolute; inset: 3px; display: grid; place-items: center; border-radius: 50%; background: rgba(33, 31, 25, .68); color: var(--paper-warm); font-size: 11px; opacity: 0; transition: opacity .2s ease; }
.avatar-wrap:hover .avatar { transform: rotate(2deg) scale(1.025); }
.avatar-wrap:hover .avatar-mask { opacity: 1; }
.avatar-hint { color: var(--muted); font-size: 8px; letter-spacing: .06em; text-align: center; }
.identity-name-row { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; margin-top: 9px; }
.identity-name-row h2 { margin: 0; color: var(--ink); font-size: clamp(34px, 4vw, 50px); font-weight: 400; line-height: 1.2; }
.role-chip { padding: 3px 10px; border: 1px solid var(--cinnabar); color: var(--cinnabar-deep); font-size: 10px; letter-spacing: .1em; transform: rotate(-2deg); }
.identity-account { margin: 7px 0 0; color: var(--muted); font-size: 12px; }
.identity-actions { display: flex; gap: 20px; margin-top: 15px; }
.identity-actions button { min-height: 38px; padding: 0; border: 0; border-bottom: 1px solid var(--line-strong); background: transparent; color: var(--ink-2); font-size: 12px; cursor: pointer; }
.identity-actions button:hover { border-color: var(--cinnabar); color: var(--cinnabar-deep); }
.identity-ledger { display: flex; align-items: stretch; border-block: 1px solid var(--line); }
.identity-ledger > div { min-width: 92px; padding: 15px 18px; text-align: center; }
.identity-ledger > i { width: 1px; margin-block: 12px; background: var(--line); }
.identity-ledger b { display: block; color: var(--cinnabar-deep); font-size: 28px; font-weight: 500; line-height: 1.2; }
.identity-ledger span { color: var(--muted); font-size: 10px; white-space: nowrap; }

/* ---------- 学习入口：编号清单，不是重复卡片 ---------- */
.learning-index { display: grid; grid-template-columns: repeat(5, 1fr); margin: 22px 0 30px; border-block: 1px solid var(--line); }
.learning-link { position: relative; display: grid; grid-template-columns: 24px 1fr 14px; align-items: center; gap: 8px; min-height: 88px; padding: 14px 14px; border: 0; background: rgba(250, 246, 234, .32); color: var(--ink); text-align: left; cursor: pointer; }
.learning-link + .learning-link { border-left: 1px solid var(--line); }
.learning-link > span { align-self: start; padding-top: 4px; color: var(--cinnabar); font-size: 9px; }
.learning-link b { display: block; font-family: var(--display); font-size: 14px; font-weight: 600; }
.learning-link small { display: block; margin-top: 4px; color: var(--muted); font-size: 9.5px; line-height: 1.5; }
.learning-link > i { color: var(--green-deep); font-style: normal; transition: transform .2s ease; }
.learning-link:hover { background: var(--green-soft); }
.learning-link:hover > i { transform: translate(2px, -2px); }

/* ---------- 一屏：尺寸只有这一套，矮屏由 v-fit 整体等比缩小，不按视口高度逐项去挤 ---------- */
/* 卷首、入口条保持设计尺寸；下方两张档案纸吃掉剩余高度，问答轨迹在纸内滚动 */
.identity-hero { padding: 14px 0 16px; }
.identity-hero :deep(.avatar) { width: 84px !important; height: 84px !important; font-size: 28px !important; }
.identity-name-row h2 { font-size: clamp(30px, 3.2vw, 42px); }
.identity-actions { margin-top: 10px; }
.identity-ledger > div { padding: 10px 16px 9px; display: grid; justify-items: center; gap: 2px; }
.identity-ledger .ear-ico { color: #e3c894; opacity: .85; width: 12px; height: 17px; }
.identity-ledger b { color: #e3c894; font-size: 24px; }
.identity-ledger span { color: rgba(230, 213, 168, .8); font-size: 10.5px; }
.learning-index { margin: 14px 0 16px; }
.learning-link { min-height: 62px; padding: 10px 14px; }
.learning-link b { font-size: 15px; }

@media (max-width: 1080px) {
  .identity-hero { grid-template-columns: 130px 1fr; }
  .identity-ledger { grid-column: 1 / -1; justify-content: center; }
  .learning-index { grid-template-columns: repeat(3, 1fr); }
  .learning-link:nth-child(4) { border-left: 0; border-top: 1px solid var(--line); }
  .learning-link:nth-child(5) { border-top: 1px solid var(--line); }
}
@media (max-width: 680px) {
  .identity-hero { grid-template-columns: 1fr; text-align: center; }
  .identity-name-row, .identity-actions { justify-content: center; }
  .paper-kicker { justify-content: center; }
  .identity-ledger > div { min-width: 0; flex: 1; padding-inline: 8px; }
  .learning-index { grid-template-columns: 1fr; }
  .learning-link + .learning-link, .learning-link:nth-child(4), .learning-link:nth-child(5) { border-top: 1px solid var(--line); border-left: 0; }
  .learning-link { min-height: 72px; }
}
@media (prefers-reduced-motion: reduce) {
  .avatar, .avatar-mask, .learning-link > i { transition: none; }
  .role-chip { transform: none; }
}

/* ===== 归仓档案卷首（重设计追加）：档案卡 · 仓储账册 · 卷宗标签页 ===== */
.identity-hero{background:linear-gradient(100deg,rgba(235,226,205,.5),transparent 34%),rgba(253,250,241,.72);border:1px solid var(--line-strong);box-shadow:var(--shadow-soft);padding-inline:clamp(16px,2.6vw,34px)}
.avatar-hint{color:var(--ink-3);font-size:10px}
.identity-account{color:var(--ink-3);font-size:12.5px}
.role-chip{background:var(--cinnabar-soft);font-size:11px;font-weight:600}
.identity-actions button{min-height:44px;color:var(--ink);font-size:13px;font-weight:600}
.identity-actions button:focus-visible,.learning-link:focus-visible{outline:2px solid var(--cinnabar);outline-offset:2px}
/* 账册：深绿仓板承托稻金数字，保证对比度 */
.identity-ledger{background:linear-gradient(160deg,#2c3f2d,#1e2d20);border:1px solid #141f16;outline:1px solid rgba(143,106,44,.5);outline-offset:3px;padding:4px 8px}
.identity-ledger>i{background:rgba(227,200,148,.35)}
.identity-ledger b{color:#f0dcb0}
.identity-ledger span{color:rgba(253,250,241,.94);font-size:11px}
.identity-ledger .ear-ico{color:#f0dcb0;opacity:1}
.ledger-seal{background:rgba(253,250,241,.94);color:var(--cinnabar-deep);border-color:var(--cinnabar-deep)}
.learning-link{min-height:68px;background:rgba(253,250,241,.8);transition:transform var(--dur-hover) var(--ease-out),opacity var(--dur-hover)}
.learning-link::before{content:"";position:absolute;top:0;left:14px;width:26px;height:5px;background:var(--gold)}
.learning-link:nth-child(2)::before{background:var(--green-deep)}
.learning-link:nth-child(3)::before{background:var(--cinnabar)}
.learning-link:nth-child(4)::before{background:var(--qing-deep)}
.learning-link:nth-child(5)::before{background:var(--gold-ink)}
.learning-link:hover{transform:translateY(-2px)}
.learning-link>span{color:var(--cinnabar-deep);font-size:11px;font-weight:700}
.learning-link small{color:var(--ink-3);font-size:11px}
@media (max-width:680px){.identity-ledger{flex-wrap:wrap}.ledger-seal{margin:8px auto}}
@media (prefers-reduced-motion:reduce){.ledger-seal{animation:none}.learning-link:hover,.avatar-wrap:hover .avatar{transform:none}}


/* ===== 归仓 3D：身份卡如仓牌粮票，账册格如稻穗徽章 ===== */
.identity-hero{
  background-image:
    radial-gradient(circle at 12% 18%,rgba(208,165,95,.20),transparent 34%),
    radial-gradient(rgba(143,106,44,.13) 1px,transparent 1.6px),
    linear-gradient(100deg,rgba(235,226,205,.55),transparent 36%);
  background-size:auto,18px 18px,auto;
  box-shadow:0 22px 38px -26px rgba(33,31,25,.55),inset 0 0 0 5px rgba(253,250,241,.65),inset 0 0 0 6px rgba(143,106,44,.35);
}
/* 仓牌顶沿：稻金压条 + 两端铆钉 */
.identity-hero::before{content:"";position:absolute;top:0;left:0;right:0;height:7px;pointer-events:none;
  background:
    radial-gradient(circle at 18px 50%,#8f6a2c 2.2px,transparent 2.8px),
    radial-gradient(circle at calc(100% - 18px) 50%,#8f6a2c 2.2px,transparent 2.8px),
    linear-gradient(90deg,var(--green-deep),#d0a55f 55%,var(--green-deep));}
.identity-avatar{transform-style:preserve-3d}
.avatar-wrap::after{content:"";position:absolute;inset:-13px;border:1px dashed rgba(143,106,44,.55);border-radius:50%;pointer-events:none;animation:bin-ring 26s linear infinite}
@keyframes bin-ring{to{transform:rotate(360deg)}}
.identity-name-row h2{text-shadow:0 2px 0 rgba(208,165,95,.35)}
/* 账册格：深绿仓板上的稻穗徽章，悬停浮起发金光 */
.identity-ledger{perspective:900px;background-image:repeating-linear-gradient(90deg,rgba(253,250,241,.045) 0 2px,transparent 2px 26px),linear-gradient(160deg,#2c3f2d,#1e2d20)}
.identity-ledger .ink-tile{position:relative;border-radius:3px;transition:background .3s var(--ease-out)}
.identity-ledger .ink-tile::before{content:"";position:absolute;inset:5px;border:1px solid rgba(227,200,148,.28);border-radius:2px;pointer-events:none;transition:border-color .3s}
.identity-ledger .ink-tile:hover{background:rgba(208,165,95,.12)}
.identity-ledger .ink-tile:hover::before{border-color:rgba(240,220,176,.75)}
.identity-ledger .ear-ico{filter:drop-shadow(0 0 5px rgba(240,220,176,.0));transition:filter .3s}
.identity-ledger .ink-tile:hover .ear-ico{filter:drop-shadow(0 0 6px rgba(240,220,176,.85))}
.identity-ledger b{text-shadow:0 0 14px rgba(240,220,176,.28)}
.ledger-seal{box-shadow:0 8px 16px -8px rgba(166,51,31,.65),inset 0 0 0 1px rgba(166,51,31,.25)}
/* 学习入口：仓门木牌，悬停掀起 */
.learning-index{perspective:1100px}
.learning-link{transform-origin:50% 100%}
.learning-link:hover{transform:translateY(-3px) rotateX(4deg);box-shadow:0 16px 24px -18px rgba(33,31,25,.6)}
@media (prefers-reduced-motion:reduce){
  .avatar-wrap::after{animation:none}
  .learning-link:hover{transform:none}
  .identity-ledger .ink-tile,.identity-ledger .ear-ico{transition:none}
}

</style>
