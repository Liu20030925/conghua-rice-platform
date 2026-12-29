<template>
  <el-card>
    <template #header>
      <div class="head">
        <div class="head-left">
          <el-select v-model="status" placeholder="状态" clearable style="width:120px" @change="load">
            <el-option label="草稿" :value="0" />
            <el-option label="已发布" :value="1" />
            <el-option label="已下架" :value="2" />
          </el-select>
        </div>
        <div class="head-right">
          <el-button size="small" :loading="backfilling" @click="backfill">一键补齐封面</el-button>
          <el-button type="primary" size="small" @click="open()">新增文章</el-button>
        </div>
      </div>
    </template>
    <el-table :data="list" style="width:100%">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="封面" width="96">
        <template #default="{ row }">
          <el-image v-if="row.coverImage" :src="row.coverImage" alt="文章封面" fit="cover" lazy
            style="width:80px; height:45px; border-radius:3px" :preview-src-list="[row.coverImage]"
            preview-teleported hide-on-click-modal />
          <span v-else class="no-cover">无</span>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" show-overflow-tooltip />
      <el-table-column prop="viewCount" label="阅读" width="80" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : row.status === 2 ? 'info' : 'warning'">
            {{ ['草稿', '已发布', '已下架'][row.status] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button size="small" @click="open(row)">编辑</el-button>
          <el-button v-if="row.status !== 1" size="small" type="success" @click="setStatus(row, 1)">发布</el-button>
          <el-button v-if="row.status === 1" size="small" type="warning" @click="setStatus(row, 2)">下架</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="prev, pager, next"
      @current-change="load" style="margin-top:12px; justify-content:center" />

    <el-dialog append-to-body v-model="dialog" :title="form.id ? '编辑文章' : '新增文章'" width="700px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.categoryId">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="摘要"><el-input v-model="form.summary" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="封面">
          <div class="cover-tools">
            <el-upload :show-file-list="false" :http-request="uploadCover" accept="image/png,image/jpeg,image/webp">
              <el-button size="small">上传封面</el-button>
            </el-upload>
            <el-button size="small" :disabled="!form.id" :loading="genSmart" @click="genCover('smart')"
              :title="form.id ? '本地程序化生成水墨封面，不消耗额度' : '文章保存后可用'">智能封面</el-button>
            <el-popconfirm title="AI 生图约消耗 0.14 元额度，确定生成？" confirm-button-text="生成" cancel-button-text="取消"
              @confirm="genCover('ai')">
              <template #reference>
                <el-button size="small" type="warning" plain :disabled="!form.id" :loading="genAi"
                  :title="form.id ? '调用通义万相按文章主题生成封面' : '文章保存后可用'">AI 生图</el-button>
              </template>
            </el-popconfirm>
          </div>
          <el-image v-if="form.coverImage" :src="form.coverImage" alt="封面预览" style="width:160px; margin-top:8px"
            fit="cover" />
        </el-form-item>
        <el-form-item label="正文"><el-input v-model="form.content" type="textarea" :rows="8" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus/es/components/message/index'
import { adminArticlePage, adminArticleCreate, adminArticleUpdate, adminArticleStatus, adminCoverSmart, adminCoverAi, adminCoverBackfill, categoryList, fileUpload } from '../../api'

const list = ref([])
const categories = ref([])
const status = ref(null)
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const dialog = ref(false)
const backfilling = ref(false)
const genSmart = ref(false)
const genAi = ref(false)
const form = reactive({ id: null, title: '', summary: '', content: '', coverImage: '', categoryId: null })

const load = async () => {
  const res = await adminArticlePage({ pageNum: pageNum.value, pageSize, status: status.value ?? undefined })
  list.value = res.records
  total.value = res.total
}

const open = (row) => {
  form.id = row?.id ?? null
  form.title = row?.title ?? ''
  form.summary = row?.summary ?? ''
  form.content = row?.content ?? ''
  form.coverImage = row?.coverImage ?? ''
  form.categoryId = row?.categoryId ?? null
  dialog.value = true
}

const save = async () => {
  if (form.id) await adminArticleUpdate(form)
  else await adminArticleCreate(form)
  dialog.value = false
  load()
}

const setStatus = async (row, s) => {
  await adminArticleStatus({ id: row.id, status: s })
  ElMessage.success('操作成功')
  load()
}

const uploadCover = async ({ file }) => {
  const res = await fileUpload(file, 'article')
  form.coverImage = res.url
  ElMessage.success('封面上传成功')
}

/** 生成封面：smart=本地智能封面（零消耗）；ai=通义万相文生图 */
const genCover = async (mode) => {
  if (!form.id) {
    ElMessage.warning('请先保存文章，再生成封面')
    return
  }
  try {
    if (mode === 'smart') {
      genSmart.value = true
      const res = await adminCoverSmart(form.id)
      form.coverImage = res.url
      ElMessage.success('智能封面已生成')
    } else {
      genAi.value = true
      const res = await adminCoverAi(form.id)
      form.coverImage = res.url
      ElMessage.success('AI 封面已生成')
    }
  } finally {
    genSmart.value = false
    genAi.value = false
  }
}

/** 为所有缺封面的文章一键补齐智能封面（零消耗） */
const backfill = async () => {
  backfilling.value = true
  try {
    const res = await adminCoverBackfill()
    ElMessage.success(res.count > 0 ? `已为 ${res.count} 篇文章补齐封面` : '所有文章都已有封面')
    load()
  } finally {
    backfilling.value = false
  }
}

onMounted(async () => {
  categories.value = await categoryList()
  load()
})
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.head-right { display: flex; gap: 8px; }
.no-cover { font-size: 12px; color: #999; }
.cover-tools { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
</style>
