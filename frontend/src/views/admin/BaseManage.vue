<template>
  <el-card>
    <template #header>
      <div class="head">
        <span>基地管理</span>
        <el-button type="primary" size="small" @click="open()">新增基地</el-button>
      </div>
    </template>
    <el-table :data="list" style="width:100%">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="name" label="名称" />
      <el-table-column label="经纬度" width="160">
        <template #default="{ row }">{{ row.longitude }}, {{ row.latitude }}</template>
      </el-table-column>
      <el-table-column prop="address" label="地址" show-overflow-tooltip />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '上架' : '下架' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button size="small" @click="open(row)">编辑</el-button>
          <el-button size="small" :type="row.status === 1 ? 'danger' : 'success'"
            @click="toggle(row)">
{{ row.status === 1 ? '下架' : '上架' }}
</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="prev, pager, next"
      @current-change="load" style="margin-top:12px; justify-content:center" />

    <el-dialog append-to-body v-model="dialog" :title="form.id ? '编辑基地' : '新增基地'" width="520px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="经度"><el-input v-model="form.longitude" /></el-form-item>
        <el-form-item label="纬度"><el-input v-model="form.latitude" /></el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" /></el-form-item>
        <el-form-item label="简介"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="图片">
          <el-upload :show-file-list="false" :http-request="uploadImage" accept="image/png,image/jpeg,image/webp">
            <el-button size="small">上传图片</el-button>
          </el-upload>
          <el-image v-if="form.image" :src="form.image" alt="基地图片预览" style="width:120px; margin-top:8px" fit="cover" />
        </el-form-item>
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
import { adminBasePage, adminBaseCreate, adminBaseUpdate, adminBaseStatus, fileUpload } from '../../api'

const list = ref([])
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const dialog = ref(false)
const form = reactive({ id: null, name: '', longitude: '', latitude: '', address: '', description: '', image: '' })

const load = async () => {
  const res = await adminBasePage({ pageNum: pageNum.value, pageSize })
  list.value = res.records
  total.value = res.total
}

const open = (row) => {
  Object.assign(form, { id: null, name: '', longitude: '', latitude: '', address: '', description: '', image: '' }, row || {})
  if (row) form.id = row.id
  dialog.value = true
}

const save = async () => {
  if (form.id) await adminBaseUpdate(form)
  else await adminBaseCreate(form)
  dialog.value = false
  load()
}

const toggle = async (row) => {
  await adminBaseStatus({ id: row.id, status: row.status === 1 ? 0 : 1 })
  load()
}

const uploadImage = async ({ file }) => {
  const res = await fileUpload(file, 'base')
  form.image = res.url
  ElMessage.success('图片上传成功')
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
</style>
