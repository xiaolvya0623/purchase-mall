<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listMyOrder, refundOrder } from '@/api/order'
import NavBar from '@/components/NavBar.vue'
import { ArrowRightLeft, Truck, Wallet, Package, XCircle, HelpCircle } from 'lucide-vue-next'

const list = ref<any[]>([])
const tab = ref<number | undefined>(undefined)
const tabs = [
  { label: '全部', key: undefined },
  { label: '待付款', key: 0, icon: Wallet },
  { label: '待发货', key: 1, icon: Package },
  { label: '待收货', key: 2, icon: Truck },
  { label: '已完成', key: 3, icon: ArrowRightLeft },
  { label: '已取消', key: 4, icon: XCircle },
  { label: '退款中', key: 5, icon: HelpCircle },
]

onMounted(load)
async function load() {
  try { list.value = ((await listMyOrder({ status: tab.value as any })) as any) || [] } catch {}
}
function switchTab(k?: number) { tab.value = k; load() }

const statusText = [
  '待付款', '待发货', '待收货', '已完成', '已取消', '退款中', '已退款', '退款失败',
]

async function refund(it: any) {
  try {
    const { value: reason } = await ElMessageBox.prompt('请填写退款原因', '申请退款', {
      inputPattern: /\S+/, inputErrorMessage: '原因不能为空',
    })
    await refundOrder(it.id, reason)
    ElMessage.success('已提交退款申请')
    load()
  } catch {}
}
</script>

<template>
  <div class="min-h-screen">
    <NavBar />
    <div class="max-w-5xl mx-auto px-6 py-10">
      <h1 class="text-2xl font-display mb-5">📦 我的订单</h1>

      <div class="flex gap-2 mb-5 overflow-x-auto pb-2">
        <button v-for="t in tabs" :key="t.label" @click="switchTab(t.key)"
          :class="['btn-ghost shrink-0', tab===t.key ? '!bg-brand !text-white !border-brand' : '']">
          <component v-if="t.icon" :is="t.icon" class="w-4 h-4" />
          {{ t.label }}
        </button>
      </div>

      <div v-for="o in list" :key="o.id" class="card mb-4">
        <div class="flex items-center justify-between border-b border-zinc-100 pb-3">
          <div class="text-sm text-zinc-500">
            订单号 <span class="font-mono text-zinc-800">{{ o.orderNo || o.id }}</span>
            · {{ o.createTime || o.createTime }}
          </div>
          <span class="tag-orange">{{ statusText[o.status] || '未知' }}</span>
        </div>
        <div class="py-3">
          <div v-for="it in (o.items || o.orderItems || [])" :key="it.id" class="flex items-center gap-4 py-2">
            <div class="w-16 h-16 rounded-lg bg-zinc-100 overflow-hidden">
              <img v-if="it.cover" :src="it.cover" class="w-full h-full object-cover" />
            </div>
            <div class="flex-1 text-sm">{{ it.goodsName || it.name }}</div>
            <div class="text-zinc-500 text-sm">x {{ it.quantity }}</div>
            <div class="w-24 text-right font-semibold">¥{{ (it.price*it.quantity).toFixed(2) }}</div>
          </div>
        </div>
        <div class="flex items-center justify-between pt-3 border-t border-zinc-100">
          <div class="text-sm text-zinc-500">
            实付 <span class="text-brand font-display text-xl">¥{{ Number(o.payAmount || o.totalAmount || 0).toFixed(2) }}</span>
          </div>
          <div class="flex gap-2">
            <button v-if="[1,2].includes(o.status)" class="btn-ghost text-sm" @click="refund(o)">申请退款</button>
          </div>
        </div>
      </div>

      <div v-if="!list.length" class="py-24 text-center text-zinc-400">暂无订单</div>
    </div>
  </div>
</template>
