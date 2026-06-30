<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listSeckill } from '@/api/seckill'
import NavBar from '@/components/NavBar.vue'
import SeckillCountdown from '@/components/SeckillCountdown.vue'
import { Zap } from 'lucide-vue-next'

const router = useRouter()
const list = ref<any[]>([])

onMounted(async () => {
  try { list.value = (await listSeckill()) as any } catch {}
})
</script>

<template>
  <div class="min-h-screen">
    <NavBar />
    <div class="max-w-6xl mx-auto px-6 py-10">
      <div class="flex items-center gap-3 mb-6">
        <Zap class="w-7 h-7 text-brand" />
        <h1 class="text-2xl font-display">限时秒杀</h1>
      </div>
      <div class="grid grid-cols-1 md:grid-cols-2 gap-5">
        <div v-for="sk in list" :key="sk.id" class="card cursor-pointer hover:-translate-y-1 transition-all"
          @click="router.push(`/seckill/${sk.id}`)">
          <div class="flex items-center justify-between">
            <h2 class="text-lg font-semibold">{{ sk.name }}</h2>
            <SeckillCountdown :start-time="sk.startTime" :end-time="sk.endTime" />
          </div>
          <div class="mt-4 grid grid-cols-4 gap-2">
            <div v-for="g in (sk.goods || []).slice(0, 8)" :key="g.id"
              class="aspect-square rounded-lg bg-zinc-100 flex items-center justify-center overflow-hidden">
              <img v-if="g.cover" :src="g.cover" class="w-full h-full object-cover" />
              <span v-else class="text-xs text-zinc-400">{{ g.name }}</span>
            </div>
          </div>
          <div class="mt-4 flex items-center justify-between">
            <span class="text-brand font-semibold">{{ sk.goods?.length || 0 }} 件商品参与</span>
            <button class="btn-primary text-sm py-1.5 px-3">立即抢购 →</button>
          </div>
        </div>
      </div>
      <div v-if="!list.length" class="py-24 text-center text-zinc-400">暂无秒杀活动</div>
    </div>
  </div>
</template>
