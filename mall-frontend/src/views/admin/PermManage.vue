<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { adminListPerm } from '@/api/admin'

const list = ref<any[]>([])
onMounted(async () => {
  try { list.value = (await adminListPerm()) as any } catch {}
})
</script>

<template>
  <div class="p-8">
    <h1 class="text-2xl font-display mb-5">权限管理</h1>
    <div class="card">
      <el-table :data="list" row-key="id" default-expand-all stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="code" label="权限标识" />
        <el-table-column prop="url" label="接口" />
      </el-table>
    </div>
  </div>
</template>
