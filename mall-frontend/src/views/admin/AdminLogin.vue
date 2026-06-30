<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAdminStore } from '@/stores/admin'

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const admin = useAdminStore()
const router = useRouter()
const route = useRoute()

async function submit() {
  loading.value = true
  try {
    await admin.login(form.username, form.password)
    ElMessage.success('登录成功')
    router.replace((route.query.r as string) || '/admin/dashboard')
  } catch {}
  loading.value = false
}
</script>

<template>
  <div class="min-h-screen flex items-center justify-center bg-gradient-to-br from-zinc-900 via-zinc-800 to-zinc-900">
    <div class="w-[400px] card">
      <h1 class="text-2xl font-display mb-1">小绿 · 商家后台</h1>
      <p class="text-sm text-zinc-500 mb-6">需要管理员账号</p>
      <el-form label-position="top">
        <el-form-item label="账号">
          <el-input v-model="form.username" size="large" placeholder="管理员账号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password size="large" placeholder="密码" />
        </el-form-item>
        <el-button type="primary" :loading="loading" class="w-full" size="large" @click="submit">登 录</el-button>
      </el-form>
      <router-link to="/login" class="mt-4 inline-block text-sm text-zinc-500">← C 端登录</router-link>
    </div>
  </div>
</template>
