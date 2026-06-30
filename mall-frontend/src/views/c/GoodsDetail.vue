<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getGoods } from '@/api/goods'
import { listCart, addCart } from '@/api/order'
import { useUserStore } from '@/stores/user'
import NavBar from '@/components/NavBar.vue'
import { Minus, Plus, ShoppingCart, Zap } from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const user = useUserStore()
const id = Number(route.params.id)
const goods = ref<any>(null)
const qty = ref(1)

onMounted(async () => {
  try {
    goods.value = (await getGoods(id)) as any
  } catch {}
})

async function toCart() {
  if (!user.isLogin) return router.push('/login')
  await addCart({ goodsId: id, quantity: qty.value, checked: true })
  ElMessage.success('已加入购物车')
}

async function toOrder() {
  if (!user.isLogin) return router.push('/login')
  await addCart({ goodsId: id, quantity: qty.value, checked: true }).catch(() => {})
  router.push('/order/confirm')
}
</script>

<template>
  <div class="min-h-screen">
    <NavBar />
    <div v-if="goods" class="max-w-6xl mx-auto px-6 py-8 grid grid-cols-1 md:grid-cols-2 gap-10">
      <div class="aspect-square rounded-2xl overflow-hidden bg-white shadow-card">
        <img v-if="goods.cover" :src="goods.cover" class="w-full h-full object-cover" />
        <div v-else class="w-full h-full flex items-center justify-center text-zinc-300 text-sm">无图片</div>
      </div>

      <div>
        <h1 class="text-2xl font-semibold text-zinc-900">{{ goods.name }}</h1>
        <div class="mt-2 text-sm text-zinc-500">
          <button @click="router.push(`/shop/${goods.shopId}`)">{{ goods.shopName || '—' }}</button>
          · 销量 {{ goods.sales || 0 }} · 库存 {{ goods.stock || 0 }}
        </div>
        <div class="mt-5 flex items-baseline gap-4">
          <span class="text-brand text-4xl font-display">¥{{ Number(goods.price).toFixed(2) }}</span>
          <span v-if="goods.originPrice" class="text-zinc-400 text-lg line-through">¥{{ Number(goods.originPrice).toFixed(2) }}</span>
        </div>
        <p class="mt-6 text-zinc-600 leading-relaxed whitespace-pre-line">{{ goods.description || '商品描述加载中…' }}</p>

        <div class="mt-8 flex items-center gap-3">
          <div class="flex items-center border border-zinc-200 rounded-lg">
            <button @click="qty=Math.max(1,qty-1)" class="p-3 hover:bg-zinc-50"><Minus class="w-4 h-4" /></button>
            <span class="px-4 min-w-[40px] text-center">{{ qty }}</span>
            <button @click="qty++" class="p-3 hover:bg-zinc-50"><Plus class="w-4 h-4" /></button>
          </div>
        </div>

        <div class="mt-6 flex flex-wrap gap-3">
          <button @click="toCart" class="btn-ghost"><ShoppingCart class="w-4 h-4" />加入购物车</button>
          <button @click="toOrder" class="btn-primary"><Zap class="w-4 h-4" />立即购买</button>
        </div>
      </div>
    </div>
    <div v-else class="py-24 text-center text-zinc-400">加载中…</div>
  </div>
</template>
