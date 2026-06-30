<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listGoods, listCategories } from '@/api/goods'
import { listSeckill } from '@/api/seckill'
import NavBar from '@/components/NavBar.vue'
import GoodsCard from '@/components/GoodsCard.vue'
import SeckillCountdown from '@/components/SeckillCountdown.vue'
import { Search, Sparkles } from 'lucide-vue-next'

const router = useRouter()
const keyword = ref('')
const categories = ref<any[]>([])
const hotGoods = ref<any[]>([])
const seckillList = ref<any[]>([])

onMounted(async () => {
  try { categories.value = (await listCategories()) as any } catch {}
  try { hotGoods.value = ((await listGoods({ page: 1, size: 8 })) as any)?.list ?? [] } catch {}
  try { seckillList.value = (await listSeckill()) as any } catch {}
})

function search() {
  router.push({ path: '/goods', query: { q: keyword.value } })
}
</script>

<template>
  <div class="min-h-screen flex flex-col">
    <NavBar />

    <section class="relative overflow-hidden">
      <div class="absolute inset-0 bg-gradient-to-br from-brand/10 via-white to-info/10" />
      <div class="relative max-w-7xl mx-auto px-6 py-14">
        <div class="max-w-2xl">
          <div class="inline-flex items-center gap-2 tag-orange mb-4">
            <Sparkles class="w-3.5 h-3.5" />
            6·18 限时秒杀进行中
          </div>
          <h1 class="text-5xl font-display text-zinc-900 leading-tight">小绿商城<br />买到想逛的生活。</h1>
          <p class="text-zinc-600 mt-4">正品直供 · 包邮到家 · 7 天无忧退换</p>

          <div class="mt-8 flex items-center gap-0 max-w-xl bg-white rounded-full shadow-card">
            <input v-model="keyword" @keyup.enter="search" placeholder="搜索商品名称 / 店铺"
              class="flex-1 px-5 py-3 rounded-full outline-none text-sm" />
            <button @click="search" class="m-1 w-12 h-12 rounded-full bg-brand text-white flex items-center justify-center">
              <Search class="w-5 h-5" />
            </button>
          </div>
        </div>
      </div>
    </section>

    <section class="max-w-7xl mx-auto px-6 py-10">
      <div class="flex items-center justify-between mb-6">
        <h2 class="text-xl font-semibold">🔥 热门秒杀</h2>
        <button @click="router.push('/seckill')" class="text-sm text-brand">查看全部 →</button>
      </div>
      <div class="grid grid-cols-1 md:grid-cols-3 gap-5">
        <div v-for="sk in seckillList" :key="sk.id" class="card">
          <div class="flex items-center justify-between mb-2">
            <h3 class="font-semibold">{{ sk.name }}</h3>
            <SeckillCountdown :start-time="sk.startTime" :end-time="sk.endTime" />
          </div>
          <div class="flex flex-wrap gap-2">
            <div v-for="g in (sk.goods || []).slice(0,4)" :key="g.id"
              class="w-24 h-24 rounded-lg bg-zinc-100 flex items-center justify-center overflow-hidden">
              <img v-if="g.cover" :src="g.cover" class="w-full h-full object-cover" />
              <span v-else class="text-xs text-zinc-400">{{ g.name }}</span>
            </div>
          </div>
          <div class="mt-3 flex items-center justify-between">
            <span class="text-brand font-semibold">
              {{ sk.goods?.length || 0 }} 件商品
            </span>
            <button @click="router.push(`/seckill/${sk.id}`)" class="btn-primary text-sm py-1.5 px-3">
              去抢购
            </button>
          </div>
        </div>
      </div>
    </section>

    <section class="max-w-7xl mx-auto px-6 py-10 flex-1">
      <div class="flex items-center justify-between mb-6">
        <h2 class="text-xl font-semibold">🛍️ 精选商品</h2>
        <button @click="router.push('/goods')" class="text-sm text-brand">更多 →</button>
      </div>
      <div class="grid grid-cols-2 md:grid-cols-4 gap-4">
        <GoodsCard v-for="g in hotGoods" :key="g.id" v-bind="g" />
      </div>
      <div v-if="!hotGoods.length" class="py-20 text-center text-zinc-400">
        暂无商品，请先启动后端服务
      </div>
    </section>

    <footer class="mt-10 border-t border-zinc-100 py-6 text-center text-zinc-400 text-sm">
      © 小绿商城 · 毕业设计 Demo
    </footer>
  </div>
</template>
