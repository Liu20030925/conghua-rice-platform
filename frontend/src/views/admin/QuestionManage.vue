<template>
  <el-card>
    <template #header>
      <div class="head">
        <span>题库管理</span>
        <el-button type="primary" size="small" @click="open()">新增题目</el-button>
      </div>
    </template>
    <el-table :data="list" style="width:100%">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="stem" label="题干" show-overflow-tooltip />
      <el-table-column prop="answer" label="答案" width="70" />
      <el-table-column prop="knowledgeTag" label="知识点" width="120" />
      <el-table-column label="来源" width="100">
        <template #default="{ row }">{{ row.sourceType === 1 ? 'AI 生成' : row.sourceType === 2 ? 'AI 自适应' : '人工录入' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150">
        <template #default="{ row }">
          <el-button size="small" @click="open(row)">编辑</el-button>
          <el-button v-if="row.status === 1" size="small" type="warning" @click="toggle(row)">停用</el-button>
          <el-button v-else size="small" type="success" @click="toggle(row)">启用</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="prev, pager, next"
      @current-change="load" style="margin-top:12px; justify-content:center" />

    <el-dialog append-to-body v-model="dialog" :title="form.id ? '编辑题目' : '新增题目'" width="600px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="题干"><el-input v-model="form.stem" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="选项A"><el-input v-model="form.options[0]" /></el-form-item>
        <el-form-item label="选项B"><el-input v-model="form.options[1]" /></el-form-item>
        <el-form-item label="选项C"><el-input v-model="form.options[2]" /></el-form-item>
        <el-form-item label="选项D"><el-input v-model="form.options[3]" /></el-form-item>
        <el-form-item label="答案">
          <el-select v-model="form.answer">
            <el-option v-for="l in ['A', 'B', 'C', 'D']" :key="l" :label="l" :value="l" />
          </el-select>
        </el-form-item>
        <el-form-item label="知识点"><el-input v-model="form.knowledgeTag" /></el-form-item>
        <el-form-item label="解析"><el-input v-model="form.analysis" type="textarea" :rows="2" /></el-form-item>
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
import { adminQuestionPage, adminQuestionCreate, adminQuestionUpdate, adminQuestionStatus } from '../../api'

const list = ref([])
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const dialog = ref(false)
const form = reactive({ id: null, stem: '', options: ['', '', '', ''], answer: 'A', analysis: '', knowledgeTag: '' })

const load = async () => {
  const res = await adminQuestionPage({ pageNum: pageNum.value, pageSize })
  list.value = res.records
  total.value = res.total
}

const open = (row) => {
  Object.assign(form, { id: null, stem: '', options: ['', '', '', ''], answer: 'A', analysis: '', knowledgeTag: '' })
  if (row) {
    form.id = row.id
    form.stem = row.stem
    form.options = row.options ? row.options.map((o) => o.replace(/^[A-D]\./, '')) : ['', '', '', '']
    form.answer = row.answer
    form.analysis = row.analysis
    form.knowledgeTag = row.knowledgeTag
  }
  dialog.value = true
}

const save = async () => {
  const data = { ...form, options: form.options.map((o, i) => `${['A', 'B', 'C', 'D'][i]}.${o}`) }
  if (data.id) await adminQuestionUpdate(data)
  else await adminQuestionCreate(data)
  dialog.value = false
  load()
}

const toggle = async (row) => {
  try {
    await adminQuestionStatus(row.id, row.status === 1 ? 0 : 1)
    ElMessage.success(row.status === 1 ? '已停用，该题不再进入抽题' : '已启用')
    load()
  } catch { /* 拦截器已提示 */ }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
</style>
