<script setup lang="ts">
import { useCountdown } from '@/composables/useCountdown'

const props = defineProps<{ startTime: string; endTime: string }>()
const { phase, fmtBefore, fmtAfter } = useCountdown(props.startTime, props.endTime)
</script>

<template>
  <div class="flex items-center gap-2 text-sm">
    <template v-if="phase === 'not-started'">
      <span class="tag-gray">未开始</span>
      <span class="font-mono text-zinc-600">距开始 {{ fmtBefore.text }}</span>
    </template>
    <template v-else-if="phase === 'ongoing'">
      <span class="tag-orange">进行中</span>
      <span class="font-mono text-brand font-semibold">剩 {{ fmtAfter.text }}</span>
    </template>
    <template v-else>
      <span class="tag-red">已结束</span>
    </template>
  </div>
</template>
