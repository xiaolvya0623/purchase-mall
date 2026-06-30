<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getSeckill, seckillBuy } from '@/api/seckill'
import { useUserStore } from '@/stores/user'
import NavBar from '@/components/NavBar.vue'
import SeckillCountdown from '@/components/SeckillCountdown.vue'
import { Zap } from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const user = useUserStore()
const detail = ref<any>(null)

onMounted(async () => {
  try { detail.value = (await getSeckill(Number(route.params.id))) as any } catch {}
})

async function buy(goodsId: number) {
  if (!user.isLogin) return router.push('/login')
  const userId = user.user?.id || Number(localStorage.getItem('mall_user_id')) || 1
  try {
    const res: any = await seckillBuy(goodsId, userId)
    ElMessage.success('秒杀成功，订单生成中')
    router.push('/order/my')
  } catch {}
}
</script>

<template>
  <div class="min-h-screen">
    <NavBar />
    <div v-if="detail" class="max-w-6xl mx-auto px-6 py-10">
      <div class="flex items-center gap-3 mb-6">
        <Zap class="w-6 h-6 text-brand" />
        <h1 class="text-2xl font-display">{{ detail.name }}</h1>
        <SeckillCountdown :start-time="detail.startTime" :end-time="detail.endTime" />
      </div>
      <div class="grid grid-cols-1 md:grid-cols-4 gap-4">
        <div v-for="g in (detail.goods || [])" :key="g.id" class="card">
          <div class="aspect-square rounded-lg overflow-hidden bg-zinc-100 mb-3">
            <img v-if="g.cover" :src="g.cover" class="w-full h-full object-cover" />
          </div>
          <h3 class="text-sm font-medium line-clamp-2 h-10">{{ g.name }}</h3>
          <div class="mt-1 flex items-baseline gap-2">
            <span class="text-brand text-lg font-semibold">秒杀价 ¥{{ Number(g.price).toFixed(2) }}</span>
            <span v-if="g.originPrice" class="text-xs text-zinc-400 line-through">¥{{ Number(g.originPrice).toFixed(2) }}</span>
          </div>
          <div class="mt-3 flex gap-2">
            <button class="btn-ghost text-sm flex-1" @click="router.push(`/goods/${g.id}`)">详情</button>
            <button class="btn-primary text-sm flex-1" @click="buy(g.id)"><Zap class="w-3.5 h-3.5" />秒杀</button>
          </div>
        </div>
      </div>
    </div>
    <div v-else class="py-24 text-center text-zinc-400">活动加载中…</div>
  </div>
</template>
