<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminListSeckill, adminSaveSeckill, adminToggleSeckill } from '@/api/admin'
import { adminListGoods } from '@/api/admin'

const list = ref<any[]>([])
const goodsList = ref<any[]>([])
const dialog = ref(false)
const form = reactive<any>({})

async function load() {
  try { list.value = (await adminListSeckill()) as any } catch {}
}
onMounted(async () => {
  await load()
  try {
    const g: any = await adminListGoods()
    goodsList.value = g?.list || g || []
  } catch {}
})

function add() {
  const now = new Date()
  form.id = undefined
  form.name = '双11限时秒杀'
  form.startTime = new Date(now.getTime() + 60_000).toISOString().slice(0, 16)
  form.endTime = new Date(now.getTime() + 3600_000).toISOString().slice(0, 16)
  form.goodsIds = []
  dialog.value = true
}
function edit(r: any) {
  Object.assign(form, {
    ...r,
    startTime: r.startTime?.toString?.().slice(0, 16) || String(r.startTime).slice(0, 16),
    endTime: r.endTime?.toString?.().slice(0, 16) || String(r.endTime).slice(0, 16),
    goodsIds: (r.goods || []).map((g: any) => g.id),
  })
  dialog.value = true
}

async function save() {
  if (!form.name) return ElMessage.warning('请填写活动名称')
  try {
    const dto = {
      id: form.id,
      name: form.name,
      startTime: new Date(form.startTime).toISOString(),
      endTime: new Date(form.endTime).toISOString(),
      goodsIds: form.goodsIds,
    }
    await adminSaveSeckill(dto)
    ElMessage.success('保存成功')
    dialog.value = false
    await load()
  } catch {}
}

async function toggle(r: any, next: number) {
  try { await adminToggleSeckill(r.id, next) } catch { return }
  ElMessage.success('已更新')
  load()
}
</script>

<template>
  <div class="p-8">
    <div class="flex items-center justify-between mb-5">
      <h1 class="text-2xl font-display">秒杀活动</h1>
      <button class="btn-primary" @click="add">➕ 新建活动</button>
    </div>
    <div class="card">
      <el-table :data="list" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="名称" />
        <el-table-column label="时间">
          <template #default="{ row }">
            {{ String(row.startTime).slice(0,16) }} → {{ String(row.endTime).slice(0,16) }}
          </template>
        </el-table-column>
        <el-table-column label="商品数" width="100">
          <template #default="{ row }">{{ (row.goodsIds || row.goods || []).length }}</template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.status===1" type="warning">开启</el-tag>
            <el-tag v-else type="info">关闭</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220">
          <template #default="{ row }">
            <el-button size="small" @click="edit(row)">编辑</el-button>
            <el-button v-if="row.status===1" size="small" type="danger" @click="toggle(row,0)">关闭</el-button>
            <el-button v-else size="small" type="success" @click="toggle(row,1)">开启</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑活动' : '新建活动'" width="640">
      <el-form label-position="top">
        <el-form-item label="活动名称"><el-input v-model="form.name" /></el-form-item>
        <div class="grid grid-cols-2 gap-3">
          <el-form-item label="开始时间"><el-input v-model="form.startTime" /></el-form-item>
          <el-form-item label="结束时间"><el-input v-model="form.endTime" /></el-form-item>
        </div>
        <el-form-item label="参与商品">
          <el-select v-model="form.goodsIds" multiple collapse-tags placeholder="选择商品" class="w-full">
            <el-option v-for="g in goodsList" :key="g.id" :value="g.id" :label="`${g.name} · ¥${g.price}`" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
