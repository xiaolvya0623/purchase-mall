<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { Lock, UserRound } from 'lucide-vue-next'

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const user = useUserStore()
const router = useRouter()
const route = useRoute()

async function submit() {
  loading.value = true
  try {
    await user.login(form)
    ElMessage.success('登录成功')
    const r = (route.query.r as string) || '/'
    router.replace(r)
  } catch {}
  loading.value = false
}
</script>

<template>
  <div class="min-h-screen flex items-center justify-center bg-gradient-to-br from-brand/10 via-white to-info/10">
    <div class="w-[400px] card">
      <h1 class="text-2xl font-display mb-1 text-zinc-900">登录小绿商城</h1>
      <p class="text-sm text-zinc-500 mb-6">首次使用请先注册</p>

      <el-form :model="form" @submit.prevent="submit" label-position="top">
        <el-form-item label="账号">
          <el-input v-model="form.username" placeholder="用户名 / 手机号" :prefix-icon="UserRound" size="large" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password placeholder="密码" :prefix-icon="Lock" size="large" />
        </el-form-item>
        <el-button type="primary" :loading="loading" class="w-full" size="large" @click="submit">登 录</el-button>
      </el-form>

      <div class="mt-5 flex items-center justify-between text-sm">
        <router-link to="/register" class="text-brand">没有账号？去注册</router-link>
        <router-link to="/admin/login" class="text-zinc-400">商家后台</router-link>
      </div>
    </div>
  </div>
</template>
