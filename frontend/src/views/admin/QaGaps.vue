<template>
  <div class="gaps-page">
    <el-row :gutter="16">
      <el-col :span="8">
        <el-card class="stat"><div class="num">{{ data.gapCount ?? 0 }}</div><div class="label">缺口条目</div></el-card>
      </el-col>
      <el-col :span="8">
        <el-card class="stat warn"><div class="num">{{ data.emptyHitCount ?? 0 }}</div><div class="label">检索未命中</div></el-card>
      </el-col>
      <el-col :span="8">
        <el-card class="stat bad"><div class="num">{{ data.negativeCount ?? 0 }}</div><div class="label">用户负反馈</div></el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top:16px">
      <template #header>
        <div class="head">
          <span>
            知识缺口清单
            <span class="sub">· 从最近 {{ data.sampleSize ?? 0 }} 条问答里聚出来的<template v-if="(data.gapCount ?? 0) > (data.shownCount ?? 0)">，清单只列前 {{ data.shownCount }} 条</template></span>
          </span>
          <el-button size="small" :loading="loading" @click="load">刷新</el-button>
        </div>
      </template>
      <div class="tip">
        “检索未命中”说明知识库里没有相关内容，优先补文档；“差评”说明有资料但答偏了，优先补片段或重写答案。
      </div>
      <el-table :data="data.gaps || []" v-loading="loading" empty-text="暂无缺口 —— 最近的问答都答得上">
        <el-table-column prop="question" label="问题" min-width="220" show-overflow-tooltip />
        <el-table-column prop="count" label="次数" width="72" align="center" />
        <el-table-column label="构成" width="150">
          <template #default="{ row }">
            <span class="mix"><i class="dot-empty"></i>{{ row.emptyHit }} 未命中 · <i class="dot-neg"></i>{{ row.negative }} 差评</span>
          </template>
        </el-table-column>
        <el-table-column prop="advice" label="建议动作" width="220" />
        <el-table-column prop="sample" label="最近一次回答" min-width="220" show-overflow-tooltip />
        <el-table-column label="最近时间" width="160">
          <template #default="{ row }">{{ fmt(row.lastTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="goKb(row)">去补文档</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus/es/components/message/index'
import { adminQaGaps } from '../../api'

const router = useRouter()
const data = ref({})
const loading = ref(false)

const load = async () => {
  loading.value = true
  try {
    data.value = await adminQaGaps()
  } catch { /* request 已提示 */ }
  loading.value = false
}

const fmt = (t) => {
  if (!t) return '—'
  return String(t).replace('T', ' ').slice(0, 16)
}

const goKb = (row) => {
  ElMessage.info(`带着这个问题去建文档：${row.question}`)
  router.push('/admin/kb')
}

onMounted(load)
</script>

<style scoped>
.stat .num { font-size: 26px; font-weight: 700; color: #1b1a15; }
.stat .label { font-size: 12px; color: #6b6350; margin-top: 2px; }
.stat.warn .num { color: #8a5b12; }
.stat.bad .num { color: #a6331f; }
.head { display: flex; align-items: center; justify-content: space-between; }
.sub { font-size: 12px; color: #6b6350; font-weight: 400; }
.tip {
  margin-bottom: 12px; padding: 10px 12px; font-size: 12.5px; line-height: 1.8;
  color: #4a4433; background: #faf6ea; border-left: 2px solid #8f6a2c;
}
.mix { font-size: 12px; color: #4a4433; white-space: nowrap; }
.dot-empty, .dot-neg {
  display: inline-block; width: 8px; height: 8px; margin-right: 4px; border-radius: 50%;
}
.dot-empty { background: #8a5b12; }
.dot-neg { background: #a6331f; margin-left: 8px; }
</style>
