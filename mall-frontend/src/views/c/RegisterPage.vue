<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '@/api/user'

const form = reactive({ username: '', phone: '', password: '' })
const loading = ref(false)
const router = useRouter()

async function submit() {
  loading.value = true
  try {
    await register(form)
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch {}
  loading.value = false
}
</script>

<template>
  <div class="min-h-screen flex items-center justify-center bg-gradient-to-br from-brand/10 via-white to-info/10">
    <div class="w-[400px] card">
      <h1 class="text-2xl font-display mb-1 text-zinc-900">注册小绿商城</h1>
      <p class="text-sm text-zinc-500 mb-6">注册即赠 1000 积分（Demo）</p>

      <el-form :model="form" @submit.prevent="submit" label-position="top">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="英文或数字" size="large" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" placeholder="选填，如 13800138000" size="large" maxlength="11" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password placeholder="至少 6 位" size="large" />
        </el-form-item>
        <el-button type="primary" :loading="loading" class="w-full" size="large" @click="submit">注 册</el-button>
      </el-form>

      <router-link to="/login" class="mt-4 inline-block text-sm text-brand">← 已有账号，去登录</router-link>
    </div>
  </div>
</template>
