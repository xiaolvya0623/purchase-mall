<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminListRefund, adminAuditRefund } from '@/api/admin'

const list = ref<any[]>([])

async function load() {
  try { list.value = (await adminListRefund()) as any } catch {}
}
onMounted(load)

async function audit(row: any, pass: boolean) {
  try {
    const reason = pass ? '同意退款' : await ElMessageBox.prompt('请输入驳回原因', '驳回', { inputPattern: /\S+/ }).then((r: any) => r.value).catch(() => null)
    if (pass === false && !reason) return
    await adminAuditRefund(row.id, pass, reason || '')
    ElMessage.success('审核完成')
    load()
  } catch {}
}
</script>

<template>
  <div class="p-8">
    <h1 class="text-2xl font-display mb-5">退款审核</h1>
    <div class="card">
      <el-table :data="list" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="订单号">
          <template #default="{ row }">{{ row.orderNo || row.orderId || '—' }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" show-overflow-tooltip />
        <el-table-column label="金额">
          <template #default="{ row }">¥{{ Number(row.amount || 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="220">
          <template #default="{ row }">
            <el-button size="small" type="success" @click="audit(row,true)">通过</el-button>
            <el-button size="small" type="danger" @click="audit(row,false)">驳回</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div v-if="!list.length" class="mt-4 text-sm text-zinc-400">暂无退款申请</div>
  </div>
</template>
