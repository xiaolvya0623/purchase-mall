import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router'

const cRoutes: RouteRecordRaw[] = [
  { path: '/', component: () => import('@/views/c/HomePage.vue') },
  { path: '/login', component: () => import('@/views/c/LoginPage.vue') },
  { path: '/register', component: () => import('@/views/c/RegisterPage.vue') },
  { path: '/goods', component: () => import('@/views/c/GoodsList.vue') },
  { path: '/goods/:id', component: () => import('@/views/c/GoodsDetail.vue') },
  { path: '/shop/:id', component: () => import('@/views/c/ShopDetail.vue') },
  { path: '/seckill', component: () => import('@/views/c/SeckillList.vue') },
  { path: '/seckill/:id', component: () => import('@/views/c/SeckillDetail.vue') },
  { path: '/cart', component: () => import('@/views/c/CartPage.vue'), meta: { requiresAuth: true } },
  { path: '/order/confirm', component: () => import('@/views/c/OrderConfirm.vue'), meta: { requiresAuth: true } },
  { path: '/order/my', component: () => import('@/views/c/OrderMy.vue'), meta: { requiresAuth: true } },
  { path: '/user/profile', component: () => import('@/views/c/UserProfile.vue'), meta: { requiresAuth: true } },
]

const aRoutes: RouteRecordRaw[] = [
  { path: '/admin/login', component: () => import('@/views/admin/AdminLogin.vue') },
  { path: '/admin', component: () => import('@/views/admin/AdminLayout.vue'), meta: { requiresAdmin: true }, children: [
    { path: '', redirect: '/admin/dashboard' },
    { path: 'dashboard', component: () => import('@/views/admin/Dashboard.vue') },
    { path: 'goods', component: () => import('@/views/admin/GoodsManage.vue') },
    { path: 'shop', component: () => import('@/views/admin/ShopManage.vue') },
    { path: 'category', component: () => import('@/views/admin/CategoryManage.vue') },
    { path: 'seckill', component: () => import('@/views/admin/SeckillManage.vue') },
    { path: 'order', component: () => import('@/views/admin/OrderManage.vue') },
    { path: 'refund', component: () => import('@/views/admin/RefundManage.vue') },
    { path: 'admin-user', component: () => import('@/views/admin/AdminUser.vue') },
    { path: 'role', component: () => import('@/views/admin/RoleManage.vue') },
    { path: 'perm', component: () => import('@/views/admin/PermManage.vue') },
  ] },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes: [...cRoutes, ...aRoutes],
})

router.beforeEach((to) => {
  if (to.meta.requiresAuth) {
    const tok = localStorage.getItem('mall_token')
    if (!tok) return { path: '/login', query: { r: to.fullPath } }
  }
  if (to.meta.requiresAdmin) {
    const tok = localStorage.getItem('admin_token')
    if (!tok) return { path: '/admin/login', query: { r: to.fullPath } }
  }
})

export default router
