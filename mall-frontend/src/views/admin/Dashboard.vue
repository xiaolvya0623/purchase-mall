<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { adminListGoods, adminListOrder, adminListShop, adminListSeckill } from '@/api/admin'
import { Package, Store, ClipboardList, Zap } from 'lucide-vue-next'

const stats = ref({ goods: 0, shops: 0, orders: 0, seckill: 0 })

onMounted(async () => {
  try { stats.value.goods = (await adminListGoods() as any)?.total || 0 } catch {}
  try { stats.value.orders = (await adminListOrder() as any)?.total || 0 } catch {}
  try { stats.value.shops = ((await adminListShop()) as any[]).length } catch {}
  try { stats.value.seckill = ((await adminListSeckill()) as any[]).length } catch {}
})

const cards = [
  { label: '商品', key: 'goods', icon: Package, color: 'from-brand to-brand-light' },
  { label: '店铺', key: 'shops', icon: Store, color: 'from-info to-brand' },
  { label: '订单', key: 'orders', icon: ClipboardList, color: 'from-ok to-info' },
  { label: '秒杀活动', key: 'seckill', icon: Zap, color: 'from-warn to-danger' },
]
</script>

<template>
  <div class="p-8">
    <h1 class="text-2xl font-display mb-6">仪表盘</h1>
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
      <div v-for="c in cards" :key="c.key" class="relative overflow-hidden rounded-2xl p-5 text-white bg-gradient-to-br"
        :class="c.color">
        <component :is="c.icon" class="w-10 h-10 mb-3" />
        <div class="text-3xl font-display">{{ stats[c.key as keyof typeof stats] }}</div>
        <div class="text-sm opacity-90 mt-1">{{ c.label }}</div>
      </div>
    </div>
    <div class="mt-8 card">
      <h3 class="font-semibold mb-2">欢迎</h3>
      <p class="text-sm text-zinc-500">小绿商城 Demo 管理后台，左侧菜单进入各业务模块。</p>
    </div>
  </div>
</template>
