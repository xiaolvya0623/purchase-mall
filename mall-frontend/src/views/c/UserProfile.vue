<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const user = useUserStore()
const router = useRouter()

const initials = computed(() => (user.user?.username || 'U').slice(0, 1).toUpperCase())
</script>

<template>
  <div class="min-h-screen">
    <NavBar />
    <div class="max-w-4xl mx-auto px-6 py-10">
      <div class="card flex items-center gap-5">
        <div class="w-20 h-20 rounded-full bg-brand text-white font-display flex items-center justify-center text-3xl">{{ initials }}</div>
        <div>
          <div class="text-xl font-semibold">{{ user.user?.nickname || user.user?.username || '未登录' }}</div>
          <div class="text-sm text-zinc-500 mt-1">UID: {{ user.user?.id || '-' }}</div>
        </div>
      </div>

      <div class="mt-6 card grid grid-cols-2 md:grid-cols-3 gap-4">
        <button @click="router.push('/order/my')" class="text-left p-4 rounded-xl hover:bg-zinc-50">📦 我的订单</button>
        <button @click="router.push('/cart')" class="text-left p-4 rounded-xl hover:bg-zinc-50">🛒 购物车</button>
        <button class="text-left p-4 rounded-xl hover:bg-zinc-50">⭐ 我的收藏</button>
        <button class="text-left p-4 rounded-xl hover:bg-zinc-50">🏠 收货地址</button>
        <button class="text-left p-4 rounded-xl hover:bg-zinc-50">💳 优惠券</button>
        <button class="text-left p-4 rounded-xl hover:bg-zinc-50">📞 客服</button>
      </div>
    </div>
  </div>
</template>
