<template>
  <el-card>
    <template #header>
      <div class="head">
        <span>用户管理</span>
        <el-input v-model="keyword" placeholder="搜索用户名/昵称" clearable style="width:220px"
          @keyup.enter="search" @clear="search">
          <template #append>
            <el-button @click="search">搜索</el-button>
          </template>
        </el-input>
      </div>
    </template>
    <el-table :data="list" style="width:100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column label="头像" width="70">
        <template #default="{ row }">
          <el-avatar :size="32" :src="row.avatar || undefined">{{ (row.nickname || row.username || '?').slice(0, 1) }}</el-avatar>
        </template>
      </el-table-column>
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="nickname" label="昵称" />
      <el-table-column label="角色" width="100">
        <template #default="{ row }">{{ row.userType === 1 ? '管理员' : '消费者' }}</template>
      </el-table-column>
      <el-table-column prop="points" label="积分" width="90" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button size="small" :type="row.status === 1 ? 'danger' : 'success'"
            :disabled="row.userType === 1" @click="toggle(row)">
            {{ row.userType === 1 ? '管理员' : (row.status === 1 ? '禁用' : '启用') }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="prev, pager, next"
      @current-change="load" style="margin-top:12px; justify-content:center" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus/es/components/message/index'
import { adminUserPage, adminUserStatus } from '../../api'
import { useUserStore } from '../../store/user'

const store = useUserStore()
const list = ref([])
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const keyword = ref('')

const load = async () => {
  const res = await adminUserPage({ pageNum: pageNum.value, pageSize, keyword: keyword.value || undefined })
  list.value = res.records
  total.value = res.total
}

const search = () => { pageNum.value = 1; load() }

const toggle = async (row) => {
  if (row.id === store.user?.id) return ElMessage.warning('不能禁用自己的账号')
  await adminUserStatus({ userId: row.id, status: row.status === 1 ? 0 : 1 })
  ElMessage.success(row.status === 1 ? '已禁用' : '已启用')
  load()
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
</style>
