<template>
  <el-card style="margin-bottom:16px">
    <template #header>敏感词管理</template>
    <div class="kw-row">
      <el-tag v-for="(k, i) in keywords" :key="i" closable @close="removeKw(i)">{{ k }}</el-tag>
      <el-input v-model="newKw" placeholder="新增敏感词" style="width:160px" @keyup.enter="addKw" />
      <el-button type="primary" size="small" @click="addKw">添加</el-button>
      <el-button type="success" size="small" @click="saveKw">保存</el-button>
    </div>
  </el-card>

  <el-card>
    <template #header>安全审核记录（待复核）</template>
    <el-table :data="logs" style="width:100%">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">{{ row.type === 1 ? '文稿' : '出题' }}</template>
      </el-table-column>
      <el-table-column prop="filterHitWords" label="命中敏感词" width="160" />
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button size="small" type="success" @click="review(row, 1)">通过</el-button>
          <el-button size="small" type="danger" @click="review(row, 2)">驳回</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="pageNum" :page-size="10" :total="total" layout="prev, pager, next"
      @current-change="loadLogs" style="margin-top:12px; justify-content:center" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus/es/components/message/index'
import { adminSafetyKeywords, adminSafetyUpdateKeywords, adminSafetyLogPage, adminSafetyReview } from '../../api'

const keywords = ref([])
const newKw = ref('')
const logs = ref([])
const pageNum = ref(1)
const total = ref(0)

const loadKw = async () => { keywords.value = [...(await adminSafetyKeywords())] }
const addKw = () => {
  if (newKw.value && !keywords.value.includes(newKw.value)) keywords.value.push(newKw.value)
  newKw.value = ''
}
const removeKw = (i) => keywords.value.splice(i, 1)
const saveKw = async () => {
  await adminSafetyUpdateKeywords(keywords.value)
  ElMessage.success('敏感词已保存')
}

const loadLogs = async () => {
  const res = await adminSafetyLogPage({ pageNum: pageNum.value, pageSize: 10, safetyStatus: 2 })
  logs.value = res.records
  total.value = res.total
}

const review = async (row, s) => {
  await adminSafetyReview(row.id, s)
  ElMessage.success('已复核')
  loadLogs()
}

onMounted(() => { loadKw(); loadLogs() })
</script>

<style scoped>
.kw-row { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
</style>
