<template>
  <el-card>
    <template #header>
      <div class="head">
        <div class="head-left">
          <span>投稿审核</span>
          <span class="head-hint">点击任意行可快速定位并预览投稿详情</span>
        </div>
        <div class="filters">
          <el-input v-model="keyword" placeholder="按标题搜索" clearable style="width:180px"
            @keyup.enter="load" @clear="load" />
          <el-select v-model="status" placeholder="审核状态" clearable style="width:140px" @change="load">
            <el-option label="待审核" :value="0" />
            <el-option label="已通过" :value="1" />
            <el-option label="已驳回" :value="2" />
            <el-option label="已撤回" :value="3" />
          </el-select>
        </div>
      </div>
    </template>

    <el-table :data="list" style="width:100%" class="row-click" highlight-current-row
      @row-click="onRowClick" @row-dblclick="onRowClick">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="投稿人" width="120" show-overflow-tooltip />
      <el-table-column prop="title" label="标题" show-overflow-tooltip />
      <el-table-column prop="categoryName" label="分类" width="110" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="投稿时间" width="160">
        <template #default="{ row }">{{ fmt(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button size="small" @click.stop="preview(row)">预览</el-button>
          <template v-if="row.status === 0">
            <el-button size="small" type="success" :loading="reviewing === row.id" @click.stop="approve(row)">通过</el-button>
            <el-button size="small" type="danger" @click.stop="reject(row)">驳回</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total"
      layout="prev, pager, next" @current-change="load" style="margin-top:12px; justify-content:center" />

    <!-- 正文预览 -->
    <el-dialog v-model="dialog" :title="current?.title" width="640px" top="6vh">
      <div class="pv-meta" v-if="current">
        <span>投稿人：{{ current.username }}</span>
        <span>分类：{{ current.categoryName || '-' }}</span>
        <span>{{ fmt(current.createTime) }}</span>
      </div>
      <p class="pv-summary" v-if="current?.summary">{{ current.summary }}</p>
      <div class="pv-content">{{ current?.content }}</div>
      <template #footer>
        <template v-if="current?.status === 0">
          <el-button type="danger" @click="reject(current)">驳 回</el-button>
          <el-button type="success" :loading="reviewing === current.id" @click="approve(current)">通 过</el-button>
        </template>
        <el-button v-else @click="dialog = false">关 闭</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus/es/components/message/index'
import { ElMessageBox } from 'element-plus/es/components/message-box/index'
import { adminSubmissionPage, adminSubmissionDetail, adminSubmissionReview } from '../../api'

const list = ref([])
const status = ref(0)
const keyword = ref('')
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const dialog = ref(false)
const current = ref(null)
const reviewing = ref(null)

const load = async () => {
  const res = await adminSubmissionPage({
    pageNum: pageNum.value, pageSize,
    status: status.value ?? undefined,
    keyword: keyword.value.trim() || undefined
  })
  list.value = res.records
  total.value = res.total
}

const preview = async (row) => {
  current.value = await adminSubmissionDetail(row.id)
  dialog.value = true
}

/** 行点击直接定位预览（与场地地图"点卡片即定位"同一交互），审核按钮行内保留 */
const onRowClick = (row) => preview(row)

const approve = async (row) => {
  await ElMessageBox.confirm(
    `通过后《${row.title}》将立即发布到田野档案，并切片向量化加入 AI 问答知识库。确定通过？`,
    '通过投稿', { type: 'success', confirmButtonText: '通过并入库' })
  reviewing.value = row.id
  try {
    await adminSubmissionReview({ id: row.id, approved: true })
    ElMessage.success('已通过：文章已发布，知识库已更新')
    dialog.value = false
    load()
  } finally {
    reviewing.value = null
  }
}

const reject = async (row) => {
  const { value } = await ElMessageBox.prompt('请填写驳回原因（会展示给投稿人）', '驳回投稿',
    { type: 'warning', inputPlaceholder: '例如：内容与稻米科普无关', inputValidator: (v) => !!(v && v.trim()) || '驳回原因不能为空' })
  reviewing.value = row.id
  try {
    await adminSubmissionReview({ id: row.id, approved: false, reason: value.trim() })
    ElMessage.success('已驳回')
    dialog.value = false
    load()
  } finally {
    reviewing.value = null
  }
}

const statusText = (s) => ({ 0: '待审核', 1: '已通过', 2: '已驳回', 3: '已撤回' }[s] || '未知')
const statusType = (s) => ({ 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }[s] || 'info')
const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.head-left { display: flex; align-items: baseline; gap: 12px; }
.head-hint { font-size: 12px; color: #909399; letter-spacing: .02em; }
.filters { display: flex; gap: 10px; }
/* 行可点击：指针 + 悬停淡金底 */
.row-click :deep(.el-table__row) { cursor: pointer; }
.row-click :deep(.el-table__row:hover > td) { background: #faf6ec !important; }
.row-click :deep(.el-table__row.current-row > td) { background: #f3ecdb !important; }
.pv-meta { display: flex; gap: 18px; font-size: 12.5px; color: #909399; margin-bottom: 10px; }
.pv-summary {
  font-size: 13.5px; color: #606266; background: #f5f7fa;
  border-radius: 6px; padding: 10px 12px; margin: 0 0 12px;
}
.pv-content {
  white-space: pre-wrap; line-height: 1.8; font-size: 14px; color: #303133;
  max-height: 55vh; overflow-y: auto;
}
</style>
