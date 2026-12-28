<template>
  <el-card>
    <template #header>
      <div class="head">
        <span>评论审核</span>
        <el-select v-model="auditStatus" placeholder="审核状态" clearable style="width:140px" @change="load">
          <el-option label="待审核" :value="0" />
          <el-option label="通过" :value="1" />
          <el-option label="驳回" :value="2" />
        </el-select>
      </div>
    </template>
    <el-table :data="list" style="width:100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="nickname" label="用户" width="120" />
      <el-table-column prop="content" label="内容" show-overflow-tooltip />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.auditStatus === 1 ? 'success' : row.auditStatus === 2 ? 'danger' : 'warning'">
            {{ ['待审核', '通过', '驳回'][row.auditStatus] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150">
        <template #default="{ row }">
          <template v-if="row.auditStatus === 0">
            <el-button size="small" type="success" @click="audit(row, 1)">通过</el-button>
            <el-button size="small" type="danger" @click="audit(row, 2)">驳回</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="prev, pager, next"
      @current-change="load" style="margin-top:12px; justify-content:center" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { adminCommentPage, adminCommentAudit } from '../../api'

const list = ref([])
const auditStatus = ref(0)
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)

const load = async () => {
  const res = await adminCommentPage({ pageNum: pageNum.value, pageSize, auditStatus: auditStatus.value ?? undefined })
  list.value = res.records
  total.value = res.total
}

const audit = async (row, s) => {
  await adminCommentAudit({ id: row.id, auditStatus: s })
  load()
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
</style>
