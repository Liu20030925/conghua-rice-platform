<template>
  <div class="page">
    <div class="card-wrap" v-reveal>
      <el-card class="card" v-if="card" v-tilt="{ max: 9, lift: 8 }">
        <span class="tag-hole" aria-hidden="true" data-depth style="--depth:36px"></span>
        <div class="ai-tag" data-depth style="--depth:24px">AI 生成</div>
        <div class="orn" aria-hidden="true" data-depth style="--depth:18px">— ◆ —</div>
        <h2 class="font-display" data-depth style="--depth:20px">{{ card.title }}</h2>
        <p class="summary">{{ card.summary }}</p>
        <div class="card-image" v-if="card.imageUrl && !imageFailed">
          <img :src="card.imageUrl" alt="分享卡片图片" loading="lazy" @error="imageFailed = true" decoding="async" />
        </div>
        <div class="meta" v-if="card.sourceMeta">
          <template v-if="card.sourceMeta.type === 'qa'">
            <div v-for="(c, i) in card.sourceMeta.citations || []" :key="i" class="cite">
              [{{ c.index }}] 《{{ c.title }}》（{{ c.sourceUnit }}）
            </div>
          </template>
          <template v-else>
            <div>作者：{{ card.sourceMeta.author }}</div>
            <div>发布时间：{{ card.sourceMeta.publishTime }}</div>
          </template>
        </div>
        <el-alert v-if="card.expireStatus === 1" title="原始资料已更新" type="warning" :closable="false" style="margin:12px 0" />
        <p class="disclaimer">{{ card.disclaimer }}</p>
        <p class="time">生成时间：{{ card.createTime }}</p>
        <span class="rice-seal" aria-hidden="true" data-depth style="--depth:30px">稻</span>
      </el-card>
      <el-empty v-else description="分享卡片不存在" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { shareGet } from '../api'

const route = useRoute()
const card = ref(null)
const imageFailed = ref(false)

onMounted(async () => {
  try {
    card.value = await shareGet(route.params.token)
  } catch {
    card.value = null
  }
})
</script>

<style scoped>
.page { max-width: 620px; margin: 40px auto; padding: 0 16px; }
.card-wrap { position: relative; }

.card { position: relative; border-radius: var(--radius-md); border: 1px solid var(--line); box-shadow: var(--shadow-hover); background: var(--paper); }
.ai-tag {
  position: absolute; top: 16px; right: 16px;
  background: var(--qing-soft); color: var(--qing-deep);
  padding: 3px 10px; border-radius: 2px; font-size: 12px;
  border: 1px solid var(--qing);
}
.orn { text-align: center; color: var(--gold-ink); font-size: 12px; margin-bottom: 8px; letter-spacing: .3em; }
h2 { font-size: 21px; color: var(--ink-strong); font-family: var(--display); font-weight: 400; }
.summary { color: var(--muted); font-family: var(--serif); margin: 12px 0; line-height: 1.9; }
.card-image { margin: 10px 0 14px; }
.card-image img {
  display: block; width: 100%; height: auto;
  border: 1px solid var(--line); border-radius: var(--radius-md);
}
.cite { color: var(--gold-ink); font-size: 13px; padding: 5px 0 5px 2px; }
.meta { color: var(--muted); font-size: 13px; border-top: 1px dashed var(--line-strong); padding-top: 10px; }
.disclaimer { color: var(--muted); font-size: 12px; margin-top: 16px; }
.time { color: var(--paper-muted); font-size: 12px; margin-top: 8px; }

/* ===== 签牌（重设计追加）：竹签质感 · 挂孔红绳 · 脚注签 ===== */
.page{padding-block:8px 32px}
.card{border:1px solid rgba(85,64,26,.55);border-radius:4px 4px 14px 14px;background:
 repeating-linear-gradient(90deg,rgba(143,106,44,.07) 0 2px,transparent 2px 34px),
 linear-gradient(180deg,#f3e7c8,var(--paper) 22%,var(--paper-warm));
 box-shadow:0 3px 0 rgba(85,64,26,.35),var(--shadow-hover)}
.card :deep(.el-card__body){padding:34px clamp(20px,5vw,38px) 28px}
.tag-hole{position:absolute;top:14px;left:50%;width:16px;height:16px;margin-left:-8px;border:2px solid var(--gold-ink);border-radius:50%;background:var(--bg);box-shadow:inset 0 2px 3px rgba(33,31,25,.45)}
.tag-hole::before{content:"";position:absolute;left:50%;bottom:12px;width:2px;height:34px;background:var(--cinnabar);transform:translateX(-50%) rotate(4deg);transform-origin:bottom}
.ai-tag{top:16px;right:16px;background:var(--cinnabar-deep);border-color:var(--cinnabar-deep);color:var(--paper-warm);font-weight:700;transform:rotate(2deg)}
.orn{color:var(--gold-ink);font-weight:700;margin-top:14px}
h2{text-align:center;font-size:clamp(21px,4.5vw,27px);line-height:1.45}
.summary{color:var(--ink-2);font-size:15px}
.card-image{padding:6px;border:1px solid var(--line-strong);outline:1px solid rgba(143,106,44,.4);outline-offset:-6px;background:var(--paper-warm)}
.meta{color:var(--ink-3);font-size:13.5px}
.cite{color:var(--ink-2);padding:7px 10px;margin-top:6px;border-left:3px solid var(--cinnabar-deep);background:rgba(241,230,203,.75);font-size:13px}
.disclaimer{color:var(--ink-3);font-size:12.5px;line-height:1.8}
.time{color:var(--ink-3);font-size:12.5px}
@media (max-width:560px){.ai-tag{top:12px;right:12px}}


/* ===== 3D 升级：稻香签牌悬空 ===== */
.page{perspective:1200px}
/* 入场翻转 + 挂绳轻摆：以吊孔为轴，像真签牌挂在空中 */
.card-wrap{transform-origin:50% 22px;animation:tag-in .95s cubic-bezier(.22,1,.36,1) both,tag-sway 7s ease-in-out 1.1s infinite alternate}
@keyframes tag-in{from{opacity:0;transform:rotateY(-18deg) rotateZ(-2.5deg) translateY(26px)}to{opacity:1;transform:rotateY(0) rotateZ(0) translateY(0)}}
@keyframes tag-sway{from{transform:rotateZ(-.65deg) translateY(0)}to{transform:rotateZ(.65deg) translateY(-5px)}}
/* 签牌本体：深投影离地，金色光泽周期扫过竹纹 */
.card{box-shadow:0 3px 0 rgba(85,64,26,.35),0 42px 64px -34px rgba(85,64,26,.65),0 12px 24px -14px rgba(85,64,26,.45)}
.card::after{content:"";position:absolute;inset:0;z-index:3;border-radius:inherit;pointer-events:none;background:linear-gradient(115deg,transparent 38%,rgba(232,201,138,.22) 50%,transparent 62%);background-size:260% 100%;background-position:130% 0;animation:gold-sheen 5.5s ease-in-out infinite}
@keyframes gold-sheen{0%,55%{background-position:130% 0}85%,100%{background-position:-60% 0}}
/* 吊孔红绳随摆动微颤 */
.tag-hole{box-shadow:inset 0 2px 3px rgba(33,31,25,.45),0 2px 5px rgba(85,64,26,.4)}
.tag-hole::before{animation:rope-sway 7s ease-in-out 1.1s infinite alternate}
@keyframes rope-sway{from{transform:translateX(-50%) rotate(1deg)}to{transform:translateX(-50%) rotate(7deg)}}
.ai-tag{box-shadow:0 4px 10px -4px rgba(143,43,25,.65)}
h2{text-shadow:0 1px 0 rgba(255,250,230,.85),0 3px 10px rgba(85,64,26,.22)}
.card-image{box-shadow:0 16px 30px -20px rgba(85,64,26,.6)}
/* 朱砂「稻」印落在签脚 */
.rice-seal{position:absolute;right:20px;bottom:18px;display:grid;place-items:center;width:38px;height:38px;border-radius:5px;background:linear-gradient(150deg,#b8402a,var(--cinnabar) 55%,#8f2b19);color:#fdf6df;font-family:var(--callig);font-size:22px;line-height:1;transform:rotate(-6deg);box-shadow:0 5px 12px -5px rgba(143,43,25,.7),inset 0 0 0 1.5px rgba(253,246,223,.55);pointer-events:none}
@media(prefers-reduced-motion:reduce){.card-wrap,.card::after,.tag-hole::before{animation:none}}

</style>
