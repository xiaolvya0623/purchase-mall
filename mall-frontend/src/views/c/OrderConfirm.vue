<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listCart, createOrder } from '@/api/order'
import NavBar from '@/components/NavBar.vue'

const router = useRouter()
const list = ref<any[]>([])
const form = reactive({ address: '', receiver: '', phone: '' })

onMounted(load)
async function load() {
  try { list.value = ((await listCart()) as any) || [] } catch {}
}
const checked = () => list.value.filter((i: any) => i.checked)
const total = () => checked().reduce((s: number, i: any) => s + Number(i.price || 0) * Number(i.quantity), 0)

async function submit() {
  if (!form.address || !form.receiver || !form.phone) {
    return ElMessage.warning('请填写完整地址')
  }
  const res: any = await createOrder({
    address: form.address,
    receiver: form.receiver,
    phone: form.phone,
  })
  ElMessage.success('下单成功')
  router.push('/order/my')
}
</script>

<template>
  <div class="min-h-screen">
    <NavBar />
    <div class="max-w-5xl mx-auto px-6 py-10">
      <h1 class="text-2xl font-display mb-5">确认订单</h1>
      <div class="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div class="md:col-span-2 space-y-5">
          <div class="card">
            <h3 class="font-semibold mb-3">收货地址</h3>
            <el-form label-position="top">
              <el-form-item label="收件人">
                <el-input v-model="form.receiver" placeholder="姓名" />
              </el-form-item>
              <el-form-item label="手机号">
                <el-input v-model="form.phone" placeholder="11 位手机号" maxlength="11" />
              </el-form-item>
              <el-form-item label="详细地址">
                <el-input v-model="form.address" type="textarea" rows="3" placeholder="省市区 + 详细门牌号" />
              </el-form-item>
            </el-form>
          </div>

          <div class="card">
            <h3 class="font-semibold mb-3">商品清单</h3>
            <div v-for="it in checked()" :key="it.goodsId" class="flex items-center gap-4 py-3 border-b border-zinc-100 last:border-0">
              <div class="w-16 h-16 rounded-lg bg-zinc-100 overflow-hidden">
                <img v-if="it.cover" :src="it.cover" class="w-full h-full object-cover" />
              </div>
              <div class="flex-1 text-sm">{{ it.name }}</div>
              <div class="text-zinc-500 text-sm">x {{ it.quantity }}</div>
              <div class="text-brand font-semibold w-24 text-right">¥{{ (Number(it.price)*Number(it.quantity)).toFixed(2) }}</div>
            </div>
          </div>
        </div>

        <aside class="card h-fit sticky top-20">
          <div class="text-sm text-zinc-500">订单合计</div>
          <div class="text-brand text-4xl font-display mt-1">¥{{ total().toFixed(2) }}</div>
          <div class="mt-4 text-xs text-zinc-400">包含运费 ¥0 · 会员抵扣 ¥0</div>
          <button class="btn-primary w-full mt-5" @click="submit">提交订单</button>
        </aside>
      </div>
    </div>
  </div>
</template>
