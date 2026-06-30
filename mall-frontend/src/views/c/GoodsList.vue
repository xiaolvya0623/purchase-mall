<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listGoods, listCategories } from '@/api/goods'
import NavBar from '@/components/NavBar.vue'
import GoodsCard from '@/components/GoodsCard.vue'
import { Search } from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const keyword = ref((route.query.q as string) || '')
const categoryId = ref<number | undefined>(Number(route.query.categoryId) || undefined)
const categories = ref<any[]>([])
const list = ref<any[]>([])
const page = ref(1)
const total = ref(0)
const size = 12

onMounted(async () => {
  categories.value = []
  try { categories.value = (await listCategories()) as any } catch {}
  await refresh()
})

async function refresh() {
  const res: any = await listGoods({ page: page.value, size, keyword: keyword.value || undefined, categoryId: categoryId.value })
  list.value = res?.list ?? res?.data?.list ?? []
  total.value = res?.total ?? 0
}

function onSearch() { page.value = 1; refresh() }
function setCategory(id?: number) { categoryId.value = id; page.value = 1; refresh() }
</script>

<template>
  <div class="min-h-screen">
    <NavBar />
    <div class="max-w-7xl mx-auto px-6 py-6 flex gap-6">
      <aside class="hidden md:block w-56 shrink-0">
        <div class="card sticky top-20">
          <h3 class="text-sm font-semibold mb-3">分类</h3>
          <button @click="setCategory(undefined)"
            :class="['w-full text-left px-3 py-2 rounded-lg text-sm', !categoryId ? 'bg-brand/10 text-brand font-semibold' : 'hover:bg-zinc-50']">
            全部
          </button>
          <template v-for="c in categories" :key="c.id">
            <button @click="setCategory(c.id)"
              :class="['w-full text-left px-3 py-2 rounded-lg text-sm', categoryId===c.id ? 'bg-brand/10 text-brand font-semibold' : 'hover:bg-zinc-50']">
              {{ c.name }}
            </button>
          </template>
          <div v-if="!categories.length" class="text-xs text-zinc-400 py-2">加载中…</div>
        </div>
      </aside>

      <div class="flex-1">
        <div class="bg-white rounded-xl shadow-card p-4 flex items-center gap-3 mb-5">
          <input v-model="keyword" @keyup.enter="onSearch" placeholder="搜索商品"
            class="flex-1 px-4 py-2 rounded-lg border border-zinc-200 focus:outline-brand text-sm" />
          <button @click="onSearch" class="btn-primary"><Search class="w-4 h-4" />搜索</button>
        </div>

        <div class="grid grid-cols-2 md:grid-cols-4 gap-4">
          <GoodsCard v-for="g in list" :key="g.id" v-bind="g" />
        </div>
        <div v-if="!list.length" class="py-24 text-center text-zinc-400">没有找到相关商品</div>

        <div v-if="total > size" class="mt-6 flex items-center justify-center gap-2">
          <button :disabled="page<=1" @click="page--; refresh()" class="btn-ghost text-sm">上一页</button>
          <span class="text-sm text-zinc-500">第 {{ page }} / {{ Math.ceil(total/size) }} 页</span>
          <button :disabled="page>=Math.ceil(total/size)" @click="page++; refresh()" class="btn-ghost text-sm">下一页</button>
        </div>
      </div>
    </div>
  </div>
</template>
