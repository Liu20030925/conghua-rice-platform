<template>
  <el-row :gutter="16">
    <el-col :span="12">
      <el-card>
        <template #header>AI 辅助文稿生成</template>
        <el-form label-width="80px">
          <el-form-item label="主题"><el-input v-model="articleForm.topic" placeholder="如：从化香米品种特征" /></el-form-item>
          <el-form-item label="要点"><el-input v-model="articleForm.points" type="textarea" :rows="2" /></el-form-item>
          <el-form-item label="篇幅"><el-input v-model="articleForm.length" placeholder="如：800字左右" /></el-form-item>
          <el-button type="primary" :loading="articleLoading" @click="genArticle">生成初稿</el-button>
        </el-form>
        <div v-if="articleLoading" class="ink-loading" role="status">
          <span></span><span></span><span></span>
          <em>墨点研磨中…</em>
        </div>
        <div v-if="articleResult" style="margin-top:12px" class="result-block">
          <el-input v-model="articleResult.outputContent" type="textarea" :rows="8" />
          <div class="publish-row">
            <el-input v-model="articlePublish.title" placeholder="文章标题" style="width:200px" />
            <el-select v-model="articlePublish.categoryId" placeholder="分类" style="width:130px">
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
            <el-button type="success" size="small" @click="publishArticle">发布为文章</el-button>
          </div>
        </div>
      </el-card>
    </el-col>
    <el-col :span="12">
      <el-card>
        <template #header>AI 半自动出题</template>
        <el-form label-width="80px">
          <el-form-item label="知识点"><el-input v-model="quizForm.knowledgeTag" placeholder="如：品种特征" /></el-form-item>
          <el-form-item label="数量"><el-input-number v-model="quizForm.count" :min="1" :max="20" /></el-form-item>
          <el-button type="primary" :loading="quizLoading" @click="genQuiz">生成题目</el-button>
        </el-form>
        <div v-if="quizLoading" class="ink-loading" role="status">
          <span></span><span></span><span></span>
          <em>墨点研磨中…</em>
        </div>
        <div v-if="quizResult" style="margin-top:12px" class="result-block">
          <el-input v-model="quizResult.outputContent" type="textarea" :rows="8" />
          <el-button type="success" size="small" style="margin-top:8px" @click="importQuiz">审核通过并入库</el-button>
        </div>
      </el-card>
    </el-col>
  </el-row>

  <el-card style="margin-top:16px">
    <template #header>AI 生成记录</template>
    <el-table :data="logs" style="width:100%">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">{{ row.type === 1 ? '文稿' : '出题' }}</template>
      </el-table-column>
      <el-table-column label="安全状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.safetyStatus === 1 ? 'success' : row.safetyStatus === 2 ? 'danger' : 'warning'">
            {{ ['待检查', '通过', '待复核'][row.safetyStatus] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="采纳状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.adoptStatus === 1 ? 'success' : row.adoptStatus === 2 ? 'danger' : 'warning'">
            {{ ['待审核', '已采纳', '已驳回'][row.adoptStatus] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="时间" width="160">
        <template #default="{ row }">{{ row.createTime?.replace('T', ' ').slice(0, 16) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button v-if="row.adoptStatus === 0" size="small" type="danger" @click="reject(row)">驳回</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="logPageNum" :page-size="10" :total="logTotal" layout="prev, pager, next"
      @current-change="loadLogs" style="margin-top:12px; justify-content:center" />
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus/es/components/message/index'
import {
  adminAiArticleGenerate, adminAiQuizGenerate, adminAiArticlePublish, adminAiQuizImport,
  adminAiAdopt, adminAiLogPage, categoryList
} from '../../api'

const categories = ref([])
const articleForm = reactive({ topic: '', points: '', length: '' })
const quizForm = reactive({ knowledgeTag: '', count: 5 })
const articleResult = ref(null)
const quizResult = ref(null)
const articleLoading = ref(false)
const quizLoading = ref(false)
const articlePublish = reactive({ title: '', categoryId: null })
const logs = ref([])
const logPageNum = ref(1)
const logTotal = ref(0)

const genArticle = async () => {
  if (!articleForm.topic) return ElMessage.warning('请输入主题')
  articleLoading.value = true
  try {
    articleResult.value = await adminAiArticleGenerate(articleForm)
    ElMessage.success('初稿生成完成')
  } finally {
    articleLoading.value = false
  }
}

const publishArticle = async () => {
  if (!articlePublish.title || !articlePublish.categoryId) return ElMessage.warning('请填写标题和分类')
  await adminAiArticlePublish(articleResult.value.id, articlePublish)
  ElMessage.success('已发布为文章')
  loadLogs()
}

const genQuiz = async () => {
  quizLoading.value = true
  try {
    quizResult.value = await adminAiQuizGenerate(quizForm)
    ElMessage.success('题目生成完成')
  } finally {
    quizLoading.value = false
  }
}

const importQuiz = async () => {
  await adminAiQuizImport(quizResult.value.id)
  ElMessage.success('题目已入库')
  loadLogs()
}

const reject = async (row) => {
  await adminAiAdopt(row.id, 2)
  loadLogs()
}

const loadLogs = async () => {
  const res = await adminAiLogPage({ pageNum: logPageNum.value, pageSize: 10 })
  logs.value = res.records
  logTotal.value = res.total
}

onMounted(async () => {
  categories.value = await categoryList()
  loadLogs()
})
</script>

<style scoped>
.publish-row { display: flex; gap: 8px; margin-top: 8px; align-items: center; }

/* AI 生成中：墨点扩散三点 loading（非入场表演，循环呼吸） */
.ink-loading { display: flex; align-items: center; gap: 7px; margin-top: 10px; }
.ink-loading span {
  width: 7px; height: 7px; border-radius: 50%;
  background: radial-gradient(circle at 38% 34%, #55534a 0%, #2b2924 58%, transparent 88%);
  filter: blur(.4px);
  animation: ink-breathe 1.2s ease-in-out infinite;
}
.ink-loading span:nth-child(2) { animation-delay: .18s; }
.ink-loading span:nth-child(3) { animation-delay: .36s; }
.ink-loading em { font-style: normal; font-size: 12px; color: var(--muted); margin-left: 6px; letter-spacing: .08em; }
@keyframes ink-breathe { 0%, 100% { opacity: .25; transform: translateY(0); } 50% { opacity: 1; transform: translateY(-3px); } }

/* 生成结果预览：一枚朱砂角印 + 局部底纹（≤2 件装饰） */
.result-block { position: relative; border: 1px solid var(--line); border-radius: var(--radius-md); padding: 10px; background: var(--paper); }
.result-block::before {
  content: ""; position: absolute; right: 8px; top: 8px; width: 64px; height: 44px;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='150' height='100' viewBox='0 0 150 100'%3E%3Cg fill='none' stroke='rgba(43,41,36,0.4)' stroke-width='1.3'%3E%3Cpath d='M-4 18 C 30 10, 60 26, 92 18 S 140 8, 156 16'/%3E%3Cpath d='M-4 38 C 30 30, 62 46, 94 38 S 142 28, 156 36'/%3E%3Cpath d='M-4 58 C 32 50, 64 66, 96 58 S 144 48, 156 56'/%3E%3C/g%3E%3C/g%3E%3C/svg%3E");
  background-size: 75px 50px; opacity: .08; pointer-events: none;
}
</style>
