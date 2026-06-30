<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminListCategory, adminAddCategory, adminUpdateCategory, adminDelCategory } from '@/api/admin'

const list = ref<any[]>([])
const dialog = ref(false)
const form = reactive<any>({})

async function load() {
  try { list.value = (await adminListCategory()) as any } catch {}
}
onMounted(load)

function add() {
  Object.assign(form, { id: undefined, name: '', parentId: 0, sort: 0 })
  dialog.value = true
}
function edit(r: any) { Object.assign(form, { ...r, parentId: r.parentId ?? 0 }); dialog.value = true }

async function save() {
  if (!form.name) return ElMessage.warning('请填写名称')
  try {
    if (form.id) await adminUpdateCategory(form)
    else await adminAddCategory(form)
    ElMessage.success('保存成功')
    dialog.value = false
    await load()
  } catch {}
}
async function del(r: any) {
  try { await ElMessageBox.confirm(`删除分类 ${r.name}?`, '提示', { type: 'warning' }) } catch { return }
  await adminDelCategory(r.id)
  ElMessage.success('已删除')
  load()
}
</script>

<template>
  <div class="p-8">
    <div class="flex items-center justify-between mb-5">
      <h1 class="text-2xl font-display">分类管理</h1>
      <button class="btn-primary" @click="add">➕ 新增分类</button>
    </div>
    <div class="card">
      <el-table :data="list" row-key="id" default-expand-all stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button size="small" @click="edit(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="del(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑分类' : '新增分类'" width="500">
      <el-form label-position="top">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="父分类 ID（0 为顶级）"><el-input-number v-model="form.parentId" :min="0" class="w-full" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="0" class="w-full" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
