<script setup lang="ts">
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAdminStore } from '@/stores/admin'
import {
  LayoutDashboard, Package, Store, Tags, Zap,
  ClipboardList, RotateCcw, Users, UserCog, KeyRound, LogOut, ArrowLeft,
} from 'lucide-vue-next'

const router = useRouter()
const route = useRoute()
const admin = useAdminStore()

const menus = [
  { path: '/admin/dashboard', label: '仪表盘', icon: LayoutDashboard },
  { path: '/admin/goods', label: '商品', icon: Package },
  { path: '/admin/shop', label: '店铺', icon: Store },
  { path: '/admin/category', label: '分类', icon: Tags },
  { path: '/admin/seckill', label: '秒杀活动', icon: Zap },
  { path: '/admin/order', label: '订单', icon: ClipboardList },
  { path: '/admin/refund', label: '退款审核', icon: RotateCcw },
  { path: '/admin/admin-user', label: '管理员', icon: Users },
  { path: '/admin/role', label: '角色', icon: UserCog },
  { path: '/admin/perm', label: '权限', icon: KeyRound },
]

function isActive(p: string) {
  return route.path === p || (p !== '/admin/dashboard' && route.path.startsWith(p))
}

const name = computed(() => admin.user?.username || admin.user?.name || 'Admin')
</script>

<template>
  <div class="flex min-h-screen">
    <aside class="w-64 shrink-0 bg-zinc-900 text-zinc-300 flex flex-col">
      <div class="p-5 border-b border-zinc-800">
        <div class="flex items-center gap-2">
          <div class="w-9 h-9 rounded-lg bg-brand text-white flex items-center justify-center font-display">小</div>
          <div>
            <div class="font-display text-white">小绿商家</div>
            <div class="text-xs text-zinc-500">Admin Console</div>
          </div>
        </div>
      </div>

      <nav class="flex-1 p-3 space-y-1">
        <button v-for="m in menus" :key="m.path" @click="router.push(m.path)"
          :class="['w-full flex items-center gap-3 px-3 py-2 rounded-lg text-sm transition-all',
            isActive(m.path) ? 'bg-brand text-white font-semibold' : 'hover:bg-zinc-800']">
          <component :is="m.icon" class="w-4 h-4" />
          {{ m.label }}
        </button>
      </nav>

      <div class="p-3 border-t border-zinc-800">
        <div class="flex items-center gap-3 px-3 py-2 rounded-lg mb-2">
          <div class="w-8 h-8 rounded-full bg-zinc-700 flex items-center justify-center font-display">{{ name.slice(0,1).toUpperCase() }}</div>
          <div class="text-sm">{{ name }}</div>
        </div>
        <button @click="admin.logout(); router.push('/admin/login')"
          class="w-full flex items-center gap-3 px-3 py-2 rounded-lg text-sm hover:bg-zinc-800">
          <LogOut class="w-4 h-4" /> 退出登录
        </button>
        <button @click="router.push('/')"
          class="w-full flex items-center gap-3 px-3 py-2 rounded-lg text-sm hover:bg-zinc-800 mt-1">
          <ArrowLeft class="w-4 h-4" /> 返回 C 端
        </button>
      </div>
    </aside>

    <main class="flex-1 bg-zinc-50">
      <RouterView />
    </main>
  </div>
</template>
