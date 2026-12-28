<template>
  <el-card>
    <template #header>分享卡片统计</template>
    <el-table :data="list" style="width:100%">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">{{ row.cardType === 1 ? '科普文章' : 'RAG问答' }}</template>
      </el-table-column>
      <el-table-column prop="title" label="标题" show-overflow-tooltip />
      <el-table-column prop="shareToken" label="分享令牌" width="180" show-overflow-tooltip />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.expireStatus === 1 ? 'warning' : 'success'">
            {{ row.expireStatus === 1 ? '原资料已更新' : '正常' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="生成时间" width="160">
        <template #default="{ row }">{{ row.createTime?.replace('T', ' ').slice(0, 16) }}</template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="prev, pager, next"
      @current-change="load" style="margin-top:12px; justify-content:center" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { adminSharePage } from '../../api'

const list = ref([])
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)

const load = async () => {
  const res = await adminSharePage({ pageNum: pageNum.value, pageSize })
  list.value = res.records
  total.value = res.total
}

onMounted(load)
</script>
