<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listCart, updateCart, deleteCart } from '@/api/order'
import NavBar from '@/components/NavBar.vue'
import { Trash2 } from 'lucide-vue-next'

const router = useRouter()
const list = ref<any[]>([])

onMounted(load)
async function load() {
  try { list.value = ((await listCart()) as any) || [] } catch {}
}

async function setQty(item: any, qty: number) {
  const n = Math.max(1, qty)
  await updateCart({ goodsId: item.goodsId, quantity: n, checked: item.checked })
  item.quantity = n
}

async function toggle(item: any) {
  await updateCart({ goodsId: item.goodsId, quantity: item.quantity, checked: !item.checked })
  item.checked = !item.checked
}

async function remove(item: any) {
  try { await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' }) } catch { return }
  await deleteCart(item.goodsId)
  load()
}

const total = () => list.value.filter((i: any) => i.checked).reduce((s: number, i: any) => s + Number(i.price || 0) * Number(i.quantity), 0)
const count = () => list.value.filter((i: any) => i.checked).reduce((s: number, i: any) => s + Number(i.quantity), 0)

function goCheckout() {
  if (!count()) return ElMessage.warning('请先选择商品')
  router.push('/order/confirm')
}
</script>

<template>
  <div class="min-h-screen">
    <NavBar />
    <div class="max-w-6xl mx-auto px-6 py-10">
      <h1 class="text-2xl font-display mb-5">🛒 购物车</h1>
      <div class="card">
        <div v-if="list.length">
          <div v-for="it in list" :key="it.goodsId" class="flex items-center gap-4 py-4 border-b border-zinc-100 last:border-0">
            <input type="checkbox" :checked="it.checked" @change="toggle(it)" class="w-4 h-4" />
            <div class="w-20 h-20 rounded-lg bg-zinc-100 overflow-hidden">
              <img v-if="it.cover" :src="it.cover" class="w-full h-full object-cover" />
            </div>
            <div class="flex-1">
              <div class="font-medium">{{ it.name }}</div>
              <div class="text-sm text-zinc-500 mt-1">¥{{ Number(it.price).toFixed(2) }}</div>
            </div>
            <div class="flex items-center gap-2">
              <button class="btn-ghost !py-1 !px-3" @click="setQty(it, it.quantity - 1)">-</button>
              <span class="w-8 text-center">{{ it.quantity }}</span>
              <button class="btn-ghost !py-1 !px-3" @click="setQty(it, it.quantity + 1)">+</button>
            </div>
            <div class="w-24 text-right text-brand font-semibold">¥{{ (Number(it.price) * Number(it.quantity)).toFixed(2) }}</div>
            <button class="p-2 text-zinc-400 hover:text-danger" @click="remove(it)"><Trash2 class="w-4 h-4" /></button>
          </div>
        </div>
        <div v-else class="py-12 text-center text-zinc-400">购物车是空的</div>
      </div>

      <div class="mt-6 card flex items-center justify-between">
        <div class="text-sm text-zinc-500">已选 <span class="text-zinc-800 font-semibold">{{ count() }}</span> 件</div>
        <div class="flex items-center gap-4">
          <div>
            <span class="text-sm text-zinc-500">合计：</span>
            <span class="text-brand text-2xl font-display">¥{{ total().toFixed(2) }}</span>
          </div>
          <button class="btn-primary" @click="goCheckout">去结算</button>
        </div>
      </div>
    </div>
  </div>
</template>
