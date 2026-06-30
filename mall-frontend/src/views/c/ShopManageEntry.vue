<script setup lang="ts">
import { listShops } from '@/api/goods'
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import NavBar from '@/components/NavBar.vue'

const router = useRouter()
const list = ref<any[]>([])

onMounted(async () => {
  try { list.value = (await listShops()) as any } catch {}
})
</script>

<template>
  <div class="min-h-screen">
    <NavBar />
    <div class="max-w-6xl mx-auto px-6 py-10">
      <h1 class="text-2xl font-display mb-5">🏬 店铺列表</h1>
      <div class="grid grid-cols-1 md:grid-cols-3 gap-5">
        <div v-for="s in list" :key="s.id" class="card cursor-pointer hover:-translate-y-1 transition-all"
          @click="router.push(`/shop/${s.id}`)">
          <div class="flex items-center gap-4">
            <div class="w-14 h-14 rounded-xl bg-brand text-white font-display flex items-center justify-center text-xl">
              {{ (s.name || '店').slice(0, 1) }}
            </div>
            <div>
              <div class="font-semibold">{{ s.name }}</div>
              <div class="text-xs text-zinc-500 mt-1">{{ s.desc || s.bio || '—' }}</div>
            </div>
          </div>
        </div>
      </div>
      <div v-if="!list.length" class="py-24 text-center text-zinc-400">暂无店铺</div>
    </div>
  </div>
</template>
