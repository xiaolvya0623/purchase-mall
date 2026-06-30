<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getShop } from '@/api/goods'
import NavBar from '@/components/NavBar.vue'

const route = useRoute()
const router = useRouter()
const shop = ref<any>(null)

onMounted(async () => {
  try {
    shop.value = (await getShop(Number(route.params.id))) as any
  } catch {}
})
</script>

<template>
  <div class="min-h-screen">
    <NavBar />
    <div class="max-w-5xl mx-auto px-6 py-10">
      <div v-if="shop" class="card">
        <div class="flex items-center gap-5">
          <div class="w-20 h-20 rounded-xl bg-brand text-white font-display flex items-center justify-center text-3xl">
            {{ (shop.name || '店').slice(0, 1) }}
          </div>
          <div>
            <h1 class="text-2xl font-semibold">{{ shop.name }}</h1>
            <p class="text-sm text-zinc-500 mt-1">{{ shop.desc || '暂无简介' }}</p>
          </div>
        </div>
        <div class="mt-8 text-zinc-500">商品信息由商家后台管理</div>
      </div>
      <button @click="router.back()" class="mt-4 text-sm text-zinc-500">← 返回</button>
    </div>
  </div>
</template>
