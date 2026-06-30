<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminListShop, adminAddShop, adminUpdateShop, adminDelShop } from '@/api/admin'

const list = ref<any[]>([])
const dialog = ref(false)
const form = reactive<any>({})

async function load() {
  try { list.value = (await adminListShop()) as any } catch {}
}
onMounted(load)

function add() {
  Object.assign(form, { id: undefined, name: '', desc: '', phone: '' })
  dialog.value = true
}
function edit(r: any) { Object.assign(form, { ...r }); dialog.value = true }

async function save() {
  if (!form.name) return ElMessage.warning('请填写名称')
  try {
    if (form.id) await adminUpdateShop(form)
    else await adminAddShop(form)
    ElMessage.success('保存成功')
    dialog.value = false
    await load()
  } catch {}
}
async function del(r: any) {
  try { await ElMessageBox.confirm(`删除店铺 ${r.name}?`, '提示', { type: 'warning' }) } catch { return }
  await adminDelShop(r.id)
  ElMessage.success('已删除')
  load()
}
</script>

<template>
  <div class="p-8">
    <div class="flex items-center justify-between mb-5">
      <h1 class="text-2xl font-display">店铺管理</h1>
      <button class="btn-primary" @click="add">➕ 新增店铺</button>
    </div>
    <div class="card">
      <el-table :data="list" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="desc" label="简介" show-overflow-tooltip />
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button size="small" @click="edit(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="del(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑店铺' : '新增店铺'" width="500">
      <el-form label-position="top">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="简介"><el-input v-model="form.desc" type="textarea" rows="3" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="form.phone" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
