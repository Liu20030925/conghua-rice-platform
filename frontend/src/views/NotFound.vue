<template>
  <div class="notfound">
    <svg class="ridge-scene" viewBox="0 0 560 190" aria-hidden="true" focusable="false">
      <path class="ridge-far" d="M0 62C90 40 170 78 270 58S450 34 560 56V190H0Z" />
      <path class="ridge-near" d="M0 118C110 92 210 132 330 108S480 92 560 110V190H0Z" />
      <path class="ridge-path" d="M268 190C282 158 246 146 266 124C282 106 258 96 272 78" />
      <g class="ridge-stalks"><path d="M96 150c-2-26-6-44-14-60M96 150c2-24 8-40 18-54M462 146c-2-24-6-40-14-56M462 146c3-22 9-36 18-48" /></g>
      <circle class="ridge-sun" cx="452" cy="42" r="17" />
    </svg>
    <div class="ink-mark" aria-hidden="true">404</div>
    <h1 class="font-display">这一页还没有长出稻子</h1>
    <p>链接可能已失效，或地址输入有误。</p>
    <div class="actions">
      <router-link to="/" class="ink-btn">回到首页</router-link>
      <router-link to="/articles" class="ghost-btn">浏览科普文章</router-link>
    </div>
  </div>
</template>

<script setup>
</script>

<style scoped>
.notfound {
  min-height: 70vh; display: flex; flex-direction: column;
  align-items: center; justify-content: center; gap: 12px;
  padding: 48px 20px; text-align: center;
}
.ink-mark {
  font-family: var(--mono); font-size: 92px; line-height: 1;
  color: transparent; -webkit-text-stroke: 1px var(--gold-ink);
  opacity: .55; letter-spacing: .08em;
  /* 本页签名动效：240ms 轻落印，结束后保持静止。 */
  animation: nf-ink 240ms var(--ease-out) both;
}
@keyframes nf-ink {
  0% { opacity: 0; transform: translateY(4px) scale(.98); }
  100% { opacity: .55; transform: none; }
}
h1 { font-size: 24px; color: var(--ink-strong); font-weight: 400; }
p { color: var(--muted); font-family: var(--serif); }
.actions { display: flex; gap: 14px; margin-top: 12px; flex-wrap: wrap; justify-content: center; }
.ink-btn {
  padding: 10px 22px; border: 1px solid var(--ink); color: var(--ink);
  border-radius: 2px; font-size: 14px; transition: background-color var(--dur-hover), border-color var(--dur-hover), color var(--dur-hover);
}
.ink-btn:hover { background: var(--ink); color: var(--paper); }
.ghost-btn {
  padding: 10px 22px; border: 1px solid var(--line-strong); color: var(--muted);
  border-radius: 2px; font-size: 14px; transition: background-color var(--dur-hover), border-color var(--dur-hover), color var(--dur-hover);
}
.ghost-btn:hover { border-color: var(--ink); color: var(--ink); }

/* ===== 迷途田埂（重设计追加） ===== */
.notfound{position:relative;isolation:isolate;overflow:hidden;background:linear-gradient(180deg,var(--paper) 0%,#eef0df 55%,var(--green-soft) 100%)}
.ridge-scene{position:absolute;left:50%;bottom:0;z-index:-1;width:min(920px,160vw);transform:translateX(-50%);pointer-events:none}
.ridge-far{fill:rgba(52,71,79,.16)}
.ridge-near{fill:rgba(61,81,56,.2)}
.ridge-path{fill:none;stroke:var(--paper-warm);stroke-width:15;stroke-linecap:round;opacity:.85}
.ridge-stalks path{fill:none;stroke:var(--green-deep);stroke-width:3;stroke-linecap:round;opacity:.55}
.ridge-sun{fill:rgba(166,51,31,.72)}
.ink-mark{opacity:.85;-webkit-text-stroke:2px var(--gold-ink);text-shadow:0 2px 0 rgba(253,250,241,.9)}
@keyframes nf-ink{0%{opacity:0;transform:translateY(4px) scale(.98)}100%{opacity:.85;transform:none}}
h1{font-size:clamp(24px,4vw,34px);text-shadow:0 1px 0 rgba(253,250,241,.95)}
p{color:var(--ink-3);font-size:15px;background:rgba(250,246,234,.72);padding:2px 12px}
.ink-btn,.ghost-btn{display:inline-flex;align-items:center;min-height:48px;padding:10px 26px;font-weight:600;background:rgba(253,250,241,.92)}
.ghost-btn{color:var(--ink-2);border-color:var(--ink-3)}
.ink-btn:focus-visible,.ghost-btn:focus-visible{outline:2px solid var(--cinnabar);outline-offset:3px}
@media (prefers-reduced-motion:reduce){.ink-mark{animation:none}}


/* ===== 3D 升级：远山梯田迷途（分层视差 + 等高线 + 稻穗剪影） ===== */
/* 梯田等高线：底部一圈圈同心弧线，像田埂俯瞰 */
.notfound::before{content:"";position:absolute;left:50%;bottom:-46%;z-index:-1;width:min(1100px,170vw);aspect-ratio:2/1;transform:translateX(-50%);border-radius:50%;pointer-events:none;background:repeating-radial-gradient(ellipse at 50% 50%,transparent 0 30px,rgba(61,81,56,.16) 30px 31.5px,transparent 31.5px 62px);-webkit-mask-image:linear-gradient(180deg,transparent,#000 38%);mask-image:linear-gradient(180deg,transparent,#000 38%)}
/* 远山/近山/落日三层以不同速度横漂，拉开纵深 */
.ridge-far{animation:ridge-drift 26s ease-in-out infinite alternate}
.ridge-near{animation:ridge-drift 17s ease-in-out infinite alternate-reverse}
@keyframes ridge-drift{from{transform:translateX(-9px)}to{transform:translateX(9px)}}
.ridge-sun{transform-box:fill-box;transform-origin:center;animation:sun-glow 5s ease-in-out infinite}
@keyframes sun-glow{0%,100%{opacity:.72;filter:drop-shadow(0 0 4px rgba(208,112,79,.5))}50%{opacity:.95;filter:drop-shadow(0 0 14px rgba(208,112,79,.85))}}
/* 稻穗剪影随河风轻摆 */
.ridge-stalks{transform-box:fill-box;transform-origin:50% 100%;animation:stalk-sway 4.6s ease-in-out infinite alternate}
@keyframes stalk-sway{from{transform:rotate(-1.6deg)}to{transform:rotate(1.6deg)}}
.ridge-path{filter:drop-shadow(0 2px 3px rgba(61,81,56,.25))}
/* 404 印字浮起：金边 + 暖光晕，缓慢呼吸 */
.ink-mark{animation:nf-ink 240ms var(--ease-out) both,nf-float 6s ease-in-out .4s infinite alternate;text-shadow:0 2px 0 rgba(253,250,241,.9),0 14px 34px rgba(208,165,95,.45)}
@keyframes nf-float{from{transform:translateY(0)}to{transform:translateY(-7px)}}
/* 按钮立体按压 */
.ink-btn{box-shadow:0 3px 0 rgba(33,31,25,.75),0 12px 22px -14px rgba(33,31,25,.7);transition:background-color var(--dur-hover),color var(--dur-hover),transform var(--dur-fast),box-shadow var(--dur-fast)}
.ink-btn:hover{transform:translateY(-2px);box-shadow:0 5px 0 rgba(33,31,25,.75),0 18px 28px -16px rgba(33,31,25,.7)}
.ink-btn:active{transform:translateY(2px);box-shadow:0 1px 0 rgba(33,31,25,.75)}
.ghost-btn{box-shadow:0 3px 0 rgba(85,64,26,.4),0 12px 22px -16px rgba(85,64,26,.6);transition:background-color var(--dur-hover),border-color var(--dur-hover),color var(--dur-hover),transform var(--dur-fast),box-shadow var(--dur-fast)}
.ghost-btn:hover{transform:translateY(-2px);box-shadow:0 5px 0 rgba(85,64,26,.4),0 18px 28px -18px rgba(85,64,26,.6)}
.ghost-btn:active{transform:translateY(2px);box-shadow:0 1px 0 rgba(85,64,26,.4)}
@media(prefers-reduced-motion:reduce){.ridge-far,.ridge-near,.ridge-sun,.ridge-stalks,.ink-mark{animation:none}.ink-btn,.ghost-btn{transition:none}.ink-btn:hover,.ink-btn:active,.ghost-btn:hover,.ghost-btn:active{transform:none}}

</style>
