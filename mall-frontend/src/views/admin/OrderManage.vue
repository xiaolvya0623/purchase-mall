<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminListOrder, adminShipOrder } from '@/api/admin'

const list = ref<any[]>([])
const filter = reactive({ status: undefined as number | undefined })

async function load() {
  try {
    const res: any = await adminListOrder({ status: filter.status })
    list.value = res?.list || res?.records || res || []
  } catch {}
}
onMounted(load)

async function ship(row: any) {
  try {
    const { value: tracking } = await ElMessageBox.prompt('请输入物流单号', '发货', { inputPattern: /\S+/ })
    await adminShipOrder(row.id, tracking)
    ElMessage.success('发货成功')
    load()
  } catch {}
}
</script>

<template>
  <div class="p-8">
    <div class="flex items-center justify-between mb-5">
      <h1 class="text-2xl font-display">订单管理</h1>
      <div class="flex items-center gap-2">
        <el-select v-model="filter.status" clearable placeholder="订单状态" class="w-32" @change="load">
          <el-option :value="0" label="待付款" />
          <el-option :value="1" label="待发货" />
          <el-option :value="2" label="待收货" />
          <el-option :value="3" label="已完成" />
          <el-option :value="4" label="已取消" />
          <el-option :value="5" label="退款中" />
        </el-select>
      </div>
    </div>
    <div class="card">
      <el-table :data="list" stripe>
        <el-table-column label="订单号">
          <template #default="{ row }">{{ row.orderNo || row.id }}</template>
        </el-table-column>
        <el-table-column label="收件人">
          <template #default="{ row }">{{ row.receiver || '—' }}</template>
        </el-table-column>
        <el-table-column label="实付">
          <template #default="{ row }">¥{{ Number(row.payAmount || row.totalAmount || 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.status===0" type="info">待付款</el-tag>
            <el-tag v-else-if="row.status===1" type="warning">待发货</el-tag>
            <el-tag v-else-if="row.status===2">待收货</el-tag>
            <el-tag v-else-if="row.status===3" type="success">已完成</el-tag>
            <el-tag v-else type="danger">{{ row.status===4?'已取消':'退款中' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button v-if="row.status===1" size="small" type="success" @click="ship(row)">发货</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>
