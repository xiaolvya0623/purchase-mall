<script setup lang="ts">
import { useRouter, useRoute } from 'vue-router'
import { ShoppingCart, User, Store, Zap, LayoutDashboard, LogOut } from 'lucide-vue-next'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const user = useUserStore()
</script>

<template>
  <header class="sticky top-0 z-40 bg-white/90 backdrop-blur border-b border-zinc-100">
    <div class="max-w-7xl mx-auto px-6 h-16 flex items-center gap-8">
      <button @click="router.push('/')" class="flex items-center gap-2">
        <div class="w-9 h-9 rounded-xl bg-brand flex items-center justify-center">
          <span class="text-white font-display text-lg">买</span>
        </div>
        <span class="text-xl font-display text-zinc-800">小绿商城</span>
      </button>

      <nav class="hidden md:flex items-center gap-1">
        <button @click="router.push('/goods')"
          :class="['px-3 py-2 rounded-lg text-sm', route.path==='/goods' ? 'text-brand font-semibold' : 'text-zinc-600 hover:text-zinc-900']">
          商品
        </button>
        <button @click="router.push('/seckill')"
          :class="['px-3 py-2 rounded-lg text-sm', route.path==='/seckill' ? 'text-brand font-semibold' : 'text-zinc-600 hover:text-zinc-900']">
          <span class="inline-flex items-center gap-1"><Zap class="w-3.5 h-3.5 text-brand" />秒杀</span>
        </button>
        <button @click="router.push('/shop')"
          class="px-3 py-2 rounded-lg text-sm text-zinc-600 hover:text-zinc-900">
          <span class="inline-flex items-center gap-1"><Store class="w-3.5 h-3.5" />商铺</span>
        </button>
      </nav>

      <div class="flex-1" />

      <div class="flex items-center gap-2">
        <button @click="router.push('/cart')" class="p-2 rounded-lg hover:bg-zinc-100 text-zinc-700">
          <ShoppingCart class="w-5 h-5" />
        </button>
        <template v-if="user.isLogin">
          <button @click="router.push('/user/profile')" class="p-2 rounded-lg hover:bg-zinc-100 text-zinc-700">
            <User class="w-5 h-5" />
          </button>
        </template>
        <template v-else>
          <button @click="router.push('/login')" class="btn-ghost text-sm">登录</button>
          <button @click="router.push('/register')" class="btn-primary text-sm">注册</button>
        </template>
        <button @click="router.push('/admin/login')" class="p-2 rounded-lg hover:bg-zinc-100 text-zinc-400" title="商家后台">
          <LayoutDashboard class="w-4 h-4" />
        </button>
        <button v-if="user.isLogin" @click="user.logout(); router.push('/')" class="p-2 rounded-lg hover:bg-zinc-100 text-zinc-400" title="退出">
          <LogOut class="w-4 h-4" />
        </button>
      </div>
    </div>
  </header>
</template>
