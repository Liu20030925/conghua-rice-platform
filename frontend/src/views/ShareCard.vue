<template>
  <div class="page">
    <div class="card-wrap" v-reveal>
      <el-card class="card" v-if="card">
        <span class="tag-hole" aria-hidden="true"></span>
        <div class="ai-tag">AI 生成</div>
        <div class="orn" aria-hidden="true">— ◆ —</div>
        <h2 class="font-display">{{ card.title }}</h2>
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

</style>
