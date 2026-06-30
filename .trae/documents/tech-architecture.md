## 1. 架构概览

```mermaid
flowchart TB
  subgraph Frontend["mall-frontend (Vue3 + Vite)"]
    C["C 端应用 /"]
    B["B 端后台 /admin"]
  end
  Frontend -->|Vite dev 代理| G["Gateway :8080"]
  G --> U["xl-user :8082"]
  G --> O["xl-order :8083"]
  G --> SG["xl-shop-goods :8084"]
  G --> AG["xl-admin-goods :8087"]
  G --> AO["xl-admin-order :8088"]
  G --> AU["xl-admin-user :8086"]
  SG --> R1["Redis :6379 秒杀库存"]
  O --> MQ["RabbitMQ :5672 秒杀下单"]
  U--> DB
  O--> DB
  SG--> DB
  AG--> DB
  AO--> DB
  AU--> DB
  subgraph Data
    DB[MySQL 8.x]
    R1
    MQ
    N[Nacos :8848]
  end
```

## 2. 技术选型

| 层 | 技术 |
|----|------|
| 前端框架 | Vue 3 + `<script setup lang="ts">` + TypeScript |
| 构建 | Vite 5 |
| 路由 | vue-router 4 |
| 状态 | Pinia（用户信息、购物车） |
| UI 组件库 | Element Plus |
| 样式 | Tailwind CSS 3（与 Element Plus 并存） |
| 图标 | lucide-vue-next |
| HTTP | axios（统一封装） |
| Mock | vite-plugin-mock（后端可达时不启用，默认直连真实网关） |

## 3. 项目目录

```
mall-frontend/
├── index.html
├── package.json
├── vite.config.ts          # dev server + proxy 到 gateway :8080
├── tsconfig.json
├── tailwind.config.js
├── postcss.config.js
├── .env.development        # VITE_API_BASE=http://localhost:8080
├── src/
│   ├── main.ts
│   ├── App.vue
│   ├── style.css           # tailwind 入口
│   ├── api/                # axios 封装 + 各模块
│   │   ├── request.ts
│   │   ├── user.ts
│   │   ├── goods.ts
│   │   ├── shop.ts
│   │   ├── seckill.ts
│   │   ├── order.ts
│   │   ├── cart.ts
│   │   ├── admin-user.ts
│   │   ├── admin-goods.ts
│   │   ├── admin-order.ts
│   │   └── admin-seckill.ts
│   ├── composables/        # 可复用逻辑
│   │   ├── useUser.ts
│   │   └── useCountdown.ts
│   ├── stores/             # Pinia
│   │   ├── user.ts
│   │   └── cart.ts
│   ├── components/         # 共享组件
│   │   ├── NavBar.vue
│   │   ├── GoodsCard.vue
│   │   ├── SeckillCountdown.vue
│   │   ├── ShopCard.vue
│   │   └── EmptyState.vue
│   ├── views/c/            # C 端页面
│   │   ├── Login.vue
│   │   ├── Register.vue
│   │   ├── Home.vue
│   │   ├── GoodsList.vue
│   │   ├── GoodsDetail.vue
│   │   ├── ShopDetail.vue
│   │   ├── SeckillList.vue
│   │   ├── SeckillDetail.vue
│   │   ├── Cart.vue
│   │   ├── OrderConfirm.vue
│   │   ├── OrderMy.vue
│   │   └── UserProfile.vue
│   ├── views/admin/        # B 端页面
│   │   ├── AdminLogin.vue
│   │   ├── Dashboard.vue
│   │   ├── GoodsManage.vue
│   │   ├── ShopManage.vue
│   │   ├── CategoryManage.vue
│   │   ├── SeckillManage.vue
│   │   ├── OrderManage.vue
│   │   ├── RefundManage.vue
│   │   ├── AdminUser.vue
│   │   ├── RoleManage.vue
│   │   └── PermManage.vue
│   └── router/
│       └── index.ts        # C 端 + B 端路由（meta.requiresAuth）
```

## 4. API 定义（基于网关当前路由）

网关 `http://localhost:8080`：

### C 端 `/api/**`

| 方法 | URL | 说明 |
|------|-----|------|
| POST | `/api/user/login` | 用户登录 |
| POST | `/api/user/register` | 注册 |
| GET  | `/api/user/info` | 当前用户 |
| GET  | `/api/goods/list?categoryId=&keyword=&page=&size=` | 商品分页 |
| GET  | `/api/goods/{id}` | 商品详情 |
| GET  | `/api/shop/list` | 商铺列表 |
| GET  | `/api/shop/{id}` | 商铺详情 + 商品 |
| GET  | `/api/seckill/list` | 秒杀场次 |
| GET  | `/api/seckill/{id}` | 秒杀详情 |
| POST | `/api/seckill/buy?goodsId=&userId=` | 秒杀下单（需 userId） |
| GET  | `/api/cart/list` | 购物车 |
| POST | `/api/cart/add` | 加购 |
| POST | `/api/cart/update` | 更新数量 |
| POST | `/api/cart/delete` | 删 |
| POST | `/api/order/create` | 创建订单 |
| GET  | `/api/order/my` | 我的订单 |
| GET  | `/api/order/{id}` | 订单详情 |
| POST | `/api/order/refund` | 申请退款 |

### B 端 `/admin/**`

| 方法 | URL | 说明 |
|------|-----|------|
| POST | `/admin/user/login` | 后台登录 |
| GET  | `/admin/user/info` | 当前管理员 |
| GET  | `/admin/user/list` | 管理员列表 |
| POST | `/admin/user/add` / `/admin/user/update` / `/admin/user/delete` | 管理员 CRUD |
| GET  | `/admin/role/list` / POST add/update/delete | 角色 |
| GET  | `/admin/perm/list` / POST add/update/delete | 权限 |
| GET  | `/admin/goods/list` | 商品管理列表 |
| POST | `/admin/goods/add` | 新增商品 |
| POST | `/admin/goods/update` | 更新商品 |
| POST | `/admin/goods/updateStatus` | 上下架 |
| GET  | `/admin/shop/list` / POST add/update/delete | 商铺 |
| GET  | `/admin/goods-category/tree` / POST add/update/delete | 分类 |
| GET  | `/admin/order/list` / GET `/{id}` / POST `/ship` | 订单管理 |
| GET  | `/admin/order/refunds` / POST `/refund/audit` | 退款审核 |

> 备注：后端实际 Controller 路径可能略有差异，前端 API 层允许微调。`request.ts` 里把路径都集中管理，便于调整。

## 5. Vite 开发代理

```ts
// vite.config.ts
server: {
  port: 5173,
  proxy: {
    '/api':   { target: 'http://localhost:8080', changeOrigin: true },
    '/admin': { target: 'http://localhost:8080', changeOrigin: true },
  }
}
```

## 6. 状态与鉴权

- 登录成功后把 token 存 `localStorage`，axios request 拦截器把 token 放到 `Authorization` header
- C 端需要登录的页面（购物车、订单、个人中心）用路由 `meta.requiresAuth` + 全局前置守卫
- B 端所有 `/admin` 路由（除 `/admin/login`）都需要 admin token
- 秒杀页倒计时：`useCountdown(startTime, endTime)` composable，阶段：`not-started` / `ongoing` / `ended`

## 7. 设计 Token（Tailwind 自定义）

```js
// tailwind.config.js
colors: {
  brand: {
    DEFAULT: '#F97316',
    light: '#FDA4AF',
    dark: '#C2410C',
  },
  ok: '#10B981',
  warn: '#F59E0B',
  danger: '#EF4444',
  info: '#0EA5E9',
}
```
