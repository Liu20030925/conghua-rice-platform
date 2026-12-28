<template>
  <el-card>
    <template #header>
      <div class="head">
        <span>知识库管理</span>
        <el-button type="primary" size="small" @click="dialog = true">上传文档</el-button>
      </div>
    </template>
    <el-table :data="list" style="width:100%">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="title" label="标题" show-overflow-tooltip />
      <el-table-column prop="sourceUnit" label="来源单位" width="140" />
      <el-table-column prop="chunkCount" label="切片数" width="80" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : row.status === 3 ? 'danger' : 'warning'">
            {{ ['处理中', '可用', '已下架', '处理失败'][row.status] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="250">
        <template #default="{ row }">
          <el-button size="small" @click="showChunks(row)">切片预览</el-button>
          <el-button v-if="row.status === 1" size="small" @click="rebuild(row)">重建索引</el-button>
          <el-button v-if="row.status === 2" size="small" type="success" @click="restore(row)">恢复上架</el-button>
          <el-button v-if="row.status === 3" size="small" type="warning" @click="restore(row)">重试处理</el-button>
          <el-button v-if="row.status !== 2" size="small" type="danger" @click="del(row)">下架</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="prev, pager, next"
      @current-change="load" style="margin-top:12px; justify-content:center" />

    <!-- 上传对话框 -->
    <el-dialog append-to-body v-model="dialog" title="上传知识库文档" width="500px">
      <el-form label-width="80px">
        <el-form-item label="文档">
          <el-upload :show-file-list="true" :auto-upload="false" :limit="1" accept=".txt,.md,.pdf,.docx" :on-change="(f) => (file = f.raw)">
            <el-button size="small">选择文件（txt/md/pdf/docx）</el-button>
          </el-upload>
        </el-form-item>
        <el-form-item label="标题"><el-input v-model="title" placeholder="可选，默认取文件名" /></el-form-item>
        <el-form-item label="来源单位"><el-input v-model="sourceUnit" /></el-form-item>
        <el-form-item label="来源链接"><el-input v-model="sourceUrl" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="upload">上传并处理</el-button>
      </template>
    </el-dialog>

    <!-- 切片预览对话框 -->
    <el-dialog append-to-body v-model="chunkDialog" :title="`切片预览：${chunkDocTitle}`" width="640px">
      <div v-loading="chunkLoading" class="chunk-list">
        <div v-for="c in chunks" :key="c.id" class="chunk-item">
          <div class="chunk-head">
            <el-tag size="small">第 {{ c.chunkIndex + 1 }} 块</el-tag>
            <span class="chunk-len">{{ c.charCount }} 字</span>
            <el-tag size="small" :type="c.isValid ? 'success' : 'info'">{{ c.isValid ? '已入索引' : '未入索引' }}</el-tag>
          </div>
          <p class="chunk-body">{{ c.content }}</p>
        </div>
        <el-empty v-if="!chunkLoading && chunks.length === 0" description="该文档没有切片内容" />
      </div>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus/es/components/message/index'
import { adminKbPage, adminKbUpload, adminKbDelete, adminKbRebuild, adminKbRestore, adminKbChunks } from '../../api'

const list = ref([])
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const dialog = ref(false)
const file = ref(null)
const title = ref('')
const sourceUnit = ref('')
const sourceUrl = ref('')
const uploading = ref(false)
const chunkDialog = ref(false)
const chunkLoading = ref(false)
const chunkDocTitle = ref('')
const chunks = ref([])

const load = async () => {
  const res = await adminKbPage({ pageNum: pageNum.value, pageSize })
  list.value = res.records
  total.value = res.total
}

const upload = async () => {
  if (!file.value) return ElMessage.warning('请选择文件')
  uploading.value = true
  try {
    await adminKbUpload(file.value, title.value, sourceUnit.value, sourceUrl.value)
    ElMessage.success('上传成功，文档已切片并写入索引')
    dialog.value = false
    title.value = sourceUnit.value = sourceUrl.value = ''
    file.value = null
    load()
  } catch {
    /* 拦截器已提示错误原因 */
  } finally {
    uploading.value = false
  }
}

const del = async (row) => {
  try {
    await adminKbDelete(row.id)
    ElMessage.success('已下架并清理向量（可随时恢复上架）')
    load()
  } catch { /* 拦截器已提示 */ }
}

const rebuild = async (row) => {
  try {
    await adminKbRebuild(row.id)
    ElMessage.success('重建完成')
    load()
  } catch { /* 拦截器已提示 */ }
}

const restore = async (row) => {
  try {
    await adminKbRestore(row.id)
    ElMessage.success(row.status === 2 ? '已恢复上架并重新写入索引' : '重试成功，文档已可用')
    load()
  } catch { /* 拦截器已提示 */ }
}

const showChunks = async (row) => {
  chunkDocTitle.value = row.title
  chunkDialog.value = true
  chunkLoading.value = true
  try {
    chunks.value = await adminKbChunks(row.id)
  } catch {
    chunks.value = []
  } finally {
    chunkLoading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.chunk-list { max-height: 55vh; overflow-y: auto; }
.chunk-item { border: 1px solid #ebeef5; border-radius: 8px; padding: 10px 12px; margin-bottom: 10px; }
.chunk-head { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.chunk-len { font-size: 12px; color: #909399; }
.chunk-body { margin: 0; font-size: 13px; line-height: 1.7; color: #444; white-space: pre-wrap; }
</style>
