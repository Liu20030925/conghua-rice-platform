<template>
  <el-card>
    <template #header>
      <div class="head">
        <span>文章分类管理</span>
        <el-button type="primary" size="small" @click="open()">新增分类</el-button>
      </div>
    </template>
    <el-table :data="list" style="width:100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="sort" label="排序" width="90" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button size="small" @click="open(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog append-to-body v-model="dialog" :title="form.id ? '编辑分类' : '新增分类'" width="400px">
      <el-form :model="form" label-width="70px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="0" /></el-form-item>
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
import { adminCategoryPage, adminCategoryCreate, adminCategoryUpdate } from '../../api'

const list = ref([])
const dialog = ref(false)
const form = reactive({ id: null, name: '', sort: 0 })

const load = async () => {
  const res = await adminCategoryPage({ pageNum: 1, pageSize: 100 })
  list.value = res.records
}

const open = (row) => {
  form.id = row?.id ?? null
  form.name = row?.name ?? ''
  form.sort = row?.sort ?? 0
  dialog.value = true
}

const save = async () => {
  if (form.id) await adminCategoryUpdate(form)
  else await adminCategoryCreate(form)
  dialog.value = false
  load()
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
</style>
