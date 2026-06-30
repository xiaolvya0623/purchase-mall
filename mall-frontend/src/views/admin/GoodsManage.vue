<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminListGoods, adminAddGoods, adminUpdateGoods, adminDelGoods } from '@/api/admin'
import { adminListCategory } from '@/api/admin'

const list = ref<any[]>([])
const categories = ref<any[]>([])
const dialog = ref(false)
const form = reactive<any>({})

async function load() {
  try {
    const res: any = await adminListGoods()
    list.value = res?.list || res?.records || res || []
  } catch {}
}

onMounted(async () => {
  await load()
  try { categories.value = (await adminListCategory()) as any } catch {}
})

function add() {
  Object.assign(form, { id: undefined, name: '', price: 0, originPrice: 0, cover: '', stock: 0, description: '', shopId: undefined, categoryId: undefined, status: 1 })
  dialog.value = true
}

function edit(row: any) {
  Object.assign(form, { ...row })
  dialog.value = true
}

async function save() {
  if (!form.name) return ElMessage.warning('请填写名称')
  try {
    if (form.id) await adminUpdateGoods(form)
    else await adminAddGoods(form)
    ElMessage.success('保存成功')
    dialog.value = false
    await load()
  } catch {}
}

async function del(row: any) {
  try { await ElMessageBox.confirm(`删除 ${row.name}?`, '提示', { type: 'warning' }) } catch { return }
  await adminDelGoods(row.id)
  ElMessage.success('已删除')
  load()
}
</script>

<template>
  <div class="p-8">
    <div class="flex items-center justify-between mb-5">
      <h1 class="text-2xl font-display">商品管理</h1>
      <button class="btn-primary" @click="add">➕ 新增商品</button>
    </div>

    <div class="card">
      <el-table :data="list" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="名称" show-overflow-tooltip />
        <el-table-column prop="price" label="价格" width="110">
          <template #default="{ row }">¥{{ Number(row.price).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="90" />
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button size="small" @click="edit(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="del(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑商品' : '新增商品'" width="680">
      <el-form label-position="top">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <div class="grid grid-cols-2 gap-3">
          <el-form-item label="价格"><el-input-number v-model="form.price" :precision="2" :min="0" :step="0.01" class="w-full" /></el-form-item>
          <el-form-item label="原价"><el-input-number v-model="form.originPrice" :precision="2" :min="0" class="w-full" /></el-form-item>
          <el-form-item label="库存"><el-input-number v-model="form.stock" :min="0" class="w-full" /></el-form-item>
          <el-form-item label="分类">
            <el-select v-model="form.categoryId" placeholder="选择分类" class="w-full">
              <el-option v-for="c in categories" :key="c.id" :value="c.id" :label="c.name" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="封面 URL"><el-input v-model="form.cover" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
