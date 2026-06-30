<script setup lang="ts">
import { useRouter } from 'vue-router'

const props = defineProps<{
  id: number
  name: string
  price: number
  originPrice?: number
  cover?: string
  shopName?: string
  stock?: number
  seckill?: boolean
}>()

const router = useRouter()

function coverUrl() {
  if (!props.cover) return `https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=modern%20minimal%20product%20photography%20of%20${encodeURIComponent(props.name)}%20on%20warm%20background&image_size=square_hd`
  if (props.cover.startsWith('http')) return props.cover
  return props.cover
}
</script>

<template>
  <div @click="router.push(`/goods/${id}`)"
    class="card group cursor-pointer transition-all hover:-translate-y-1">
    <div class="aspect-square rounded-lg overflow-hidden bg-zinc-100 mb-3">
      <img :src="coverUrl()" :alt="name" class="w-full h-full object-cover group-hover:scale-[1.03] transition-transform" />
    </div>
    <h3 class="text-sm font-medium text-zinc-800 line-clamp-2 h-10">{{ name }}</h3>
    <div class="mt-2 flex items-baseline gap-2">
      <span class="text-brand text-lg font-semibold">¥{{ price.toFixed(2) }}</span>
      <span v-if="originPrice" class="text-zinc-400 text-xs line-through">¥{{ originPrice.toFixed(2) }}</span>
    </div>
    <div class="mt-1 flex items-center justify-between text-xs">
      <span class="text-zinc-500">{{ shopName || '—' }}</span>
      <span v-if="seckill" class="tag-orange">秒杀中</span>
      <span v-else class="tag-gray">库存 {{ stock ?? '—' }}</span>
    </div>
  </div>
</template>
