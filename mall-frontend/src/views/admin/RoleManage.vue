<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { adminListRole } from '@/api/admin'

const list = ref<any[]>([])
onMounted(async () => {
  try { list.value = (await adminListRole()) as any } catch {}
})
</script>

<template>
  <div class="p-8">
    <h1 class="text-2xl font-display mb-5">角色管理</h1>
    <div class="card">
      <el-table :data="list" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="角色" />
        <el-table-column prop="code" label="编码" />
        <el-table-column prop="remark" label="备注" />
      </el-table>
    </div>
    <div class="mt-3 text-sm text-zinc-400">前端展示，修改请通过后端接口。</div>
  </div>
</template>
