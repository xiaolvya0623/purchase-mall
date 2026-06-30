<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { adminListUser } from '@/api/admin'

const list = ref<any[]>([])
onMounted(async () => {
  try { list.value = (await adminListUser()) as any } catch {}
})
</script>

<template>
  <div class="p-8">
    <h1 class="text-2xl font-display mb-5">管理员</h1>
    <div class="card">
      <el-table :data="list" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="账号" />
        <el-table-column prop="nickname" label="昵称" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.status===1" type="success">启用</el-tag>
            <el-tag v-else type="info">禁用</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div class="mt-3 text-sm text-zinc-400">角色权限通过后端接口维护</div>
  </div>
</template>
