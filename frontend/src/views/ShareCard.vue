<template>
  <div class="page">
    <div class="card-wrap" v-reveal>
      <el-card class="card" v-if="card">
        <div class="ai-tag">AI 生成</div>
        <div class="orn" aria-hidden="true">— ◆ —</div>
        <h2 class="font-display">{{ card.title }}</h2>
        <p class="summary">{{ card.summary }}</p>
        <div class="card-image" v-if="card.imageUrl && !imageFailed">
          <img :src="card.imageUrl" alt="分享卡片图片" loading="lazy" @error="imageFailed = true" />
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
</style>
