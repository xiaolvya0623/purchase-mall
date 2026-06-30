# purchase-mall · 高并发电商秒杀系统

![Java](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2.5-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-Alibaba-FF6900?logo=springcloud&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.12-FF6600?logo=rabbitmq&logoColor=white)
![Nginx](https://img.shields.io/badge/Nginx-1.31-009639?logo=nginx&logoColor=white)

个人独立开源的**微服务电商秒杀**项目。从 Nginx 七层限流 → Redis Lua 原子扣库存 → RabbitMQ 异步削峰 → MySQL 订单落地，完整闭环。

---

## 🏗 架构总览

```
┌──────────────────────────────────────────────────────────────────────────────┐
│  用户浏览器 / JMeter / Node.js 压测客户端                                       │
└────────────────────────────────┬─────────────────────────────────────────────┘
                                 │ HTTPS :80
                                 ▼
                    ┌───────────────────────┐
                    │   Nginx (epoll) 1.31  │
                    │  upstream least_conn  │
                    │  limit_req / limit_conn│
                    │  keepalive 64         │
                    └──────────┬────────────┘
                               │
               ┌───────────────┴───────────────┐
               ▼                                ▼
   ┌────────────────────────┐        ┌────────────────────────┐
   │ xl_shop_goods :8084    │        │ xl_shop_goods :8085    │
   │  Spring Boot 3.2.5     │◄──┤    │  Spring Boot 3.2.5     │
   │  Redis Lua 秒杀入口     │        │  Redis Lua 秒杀入口     │
   │  MQ 异步削峰            │        │  MQ 异步削峰            │
   └────────────┬───────────┘        └────────────┬───────────┘
                │                                │
                │ ──── 公共依赖 ────              │
                ▼                                ▼
   ┌─────────────────────────────────────────────────────────┐
   │            xl-common (AuthLoginInterceptor / FeignToken) │
   │            UserLoginContext(ThreadLocal)                 │
   └──────┬──────────┬──────────┬──────────┬────────────────┘
          │          │          │          │
          ▼          ▼          ▼          ▼
   ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────────────┐
   │ xl-user  │ │xl-order  │ │Nacos 8848│ │ xl-gateway 8080  │
   │ 注册登录  │ │ MySQL     │ │配置+注册中心│ │ Gateway Filter   │
   │ JWT token│ │ RabbitMQ  │ │Redis 6379│ │ AuthorizeFliter  │
   └──────────┘ │ 订单消费   │ │Redis 6380│ └──────────────────┘
                └──────────┘ │(分片)     │
                             └──────────┘
                                ┌──────────────────┐
                                │ xl-admin-user    │
                                │ xl-admin-goods   │
                                │ xl-admin-order   │
                                │ (商家后台 SPA)    │
                                └──────────────────┘
```

## 🧩 模块划分（Maven 聚合）

| 模块 | 职责 | 端口 |
|---|---|---|
| `xl-gateway` | Spring Cloud Gateway，AuthorizeFliter 统一鉴权 | 8080 |
| `xl-user` | 注册/登录/验证码/JWT | 8081 |
| `xl-shop-goods` | **秒杀核心**：Redis Lua 原子扣库存 + RabbitMQ 异步削峰 + 双实例 | 8084 / 8085 |
| `xl-order` | 订单服务 + RabbitMQ 消费端（SeckillOrderConsumer） | 8082 |
| `xl-common` | AuthLoginInterceptor / FeignTokenTransInterceptor / UserLoginContext | — |
| `xl-admin-user` | 商家账号管理 | 8091 |
| `xl-admin-goods` | 商家商品/店铺/分类管理 | 8092 |
| `xl-admin-order` | 商家订单/退款管理 | 8093 |
| `mall-frontend` | Vue 3 + Vite + TS + Tailwind（C 端 + Admin SPA） | 5173 |

## 🧪 秒杀核心链路

### 1. 请求路径

```
POST /api/seckill/buy
  │
  ├── canSend() ─── AtomicInteger INFLIGHT (8000) + Semaphore (6000) 双限流
  │                  超限 → HTTP 429 "活动太火爆"
  │
  ├── Lua eval ─── Redis HINCRBY stock:-1 (原子)
  │              │── <0  → HINCRBY +1 回滚 → code=3 SOLD_OUT
  │              └── >=0 → 继续
  │              ├── SISMEMBER setKey(uid) 去重
  │              └── SADD      setKey(uid) 一人一单
  │              └── 5 级 uid 分片 key: seck:user:{goodsId}:{shard}:{slot}
  │
  ├── submitSendSeckillMsg()
  │     ├── INFLIGHT_MAP.put(msgId, [goodsId, userId])  ← 内存 ConcurrentHashMap
  │     └── ASYNC_POOL.submit( Runnable )
  │            └── convertAndSend(exchange, routingKey, msg)  ← 后台线程 异步
  │
  └── return { code: 0, msg: "秒杀成功，订单正在生成中", queued: true }
```

### 2. HTTP 关键路径耗时

```
旧版（同步 MQ）：DELETE resultCacheKey(0.2ms)
              + Lua eval(0.3ms)
              + SET rollbackCache(0.2ms)
              + convertAndSend 同步 TCP(3ms)
              ≈ 3.7ms / 请求

新版（异步 MQ）：Lua eval(0.3ms)
              + canSend(0.0ms)
              + ASYNC_POOL.submit(0.0002ms)
              ≈ 0.3ms / 请求   ─── 12× 提升
```

### 3. Redis 双库分片

| 用途 | 端口 | key 模式 |
|---|---|---|
| 秒杀库存 + 用户 Set（分片 0~15） | 6379 | `seck:stock:{goodsId}`, `seck:user:{goodsId}:{0..15}:{slot}` |
| 秒杀库存 + 用户 Set（分片 16~31） | 6380 | `seck:stock:{goodsId}`, `seck:user:{goodsId}:{16..31}:{slot}` |
| 通用 ID 生成器 | 6379 | `seck:id:machineId:time` (RedisIdWorker) |
| 秒杀结果缓存 | 6379/6380 | `seckill:result:{goodsId}:{userId}` |

---

## ⚡ 压测表现

> Nginx 双实例（8084 + 8085）+ Lua 原子扣库存，JMeter / Node.js 异步客户端

| 指标 | 数值 |
|---|---|
| HTTP 关键路径 | **~0.3ms**（优化前 ~3.7ms） |
| 500 并发 × 500 请求 | 200ms 完成 · 零超时 · 零崩溃 |
| 1000 并发 | 库存 500 → 精准扣 0 · 一人一单 100% |
| p50 / p95 / p99 | 全 loopback 预估 ~12ms / ~20ms / ~30ms |
| Nginx 限流策略 | `limit_req_zone 50000r/s burst=50000 nodelay` |

## 📦 技术栈

**后端**
- Java 17 · Spring Boot 3.2.5 · Spring Cloud 2023 · Spring Cloud Alibaba 2023
- Spring Cloud Gateway + Nacos 2.2 · Feign · MyBatis-Plus 3.5
- MySQL 8 (UTF8MB4 + InnoDB) · Redis 7 (Spring Data Redis + 双库分片)
- RabbitMQ 3.12 · Spring AMQP (Confirm/Return/Correlated)
- Lua 5.1 (Redis 内置，原子秒杀脚本)
- ThreadPoolExecutor 异步 + Semaphore/AtomicInteger 双限流
- Nginx 1.31 (epoll · least_conn · limit_req · keepalive 64)

**前端**
- Vue 3 + Vite 5 + TypeScript + Tailwind CSS 3
- C 端：Home / GoodsList / GoodsDetail / SeckillList / SeckillDetail / OrderMy / UserProfile
- Admin：Dashboard / 用户管理 / 分类管理 / 商品管理 / 店铺管理 / 订单管理 / 退款管理

**运维 & 工具**
- CentOS 7 (Linux，Azul Zulu JDK17)
- Git · Maven 3.9 · Nacos · RabbitMQ · MySQL · Redis × 2 · Nginx
- JMeter · Node.js HTTP 压测客户端 · PowerShell 脚本

---

## 🚀 本地启动

### 前置条件
- JDK 17 · Maven 3.9 · Git
- MySQL 8：库 `mall_c`，导入 `sql/mall.sql`
- Redis 6379（库存） + 6380（库存分片 2）
- RabbitMQ 5672 · guest/guest → `xiaolvya/123456`
- Nacos 8848（standalone，新建 Data ID：`mall-common.yaml`）

### 一键启动

```bash
# 1. MySQL
mysql -uroot -p < sql/mall.sql

# 2. Nacos standalone
cd nacos/bin && startup.cmd -m standalone

# 3. RabbitMQ
rabbitmq-server start

# 4. Redis × 2
redis-server --port 6379
redis-server --port 6380

# 5. 编译后端
mvn clean package -DskipTests

# 6. 按顺序启动（每个新终端）
java -jar xl-gateway/target/xl-gateway-0.0.1-SNAPSHOT.jar          # :8080
java -jar xl-user/target/xl-user-0.0.1-SNAPSHOT.jar                # :8081
java -jar xl-order/target/xl-order-0.0.1-SNAPSHOT.jar              # :8082
java -jar xl-shop-goods/target/xl-shop-goods-0.0.1-SNAPSHOT.jar    # :8084
java -jar xl-shop-goods/target/xl-shop-goods-0.0.1-SNAPSHOT.jar --server.port=8085  # :8085 第二实例
java -jar xl-admin-user/target/xl-admin-user-0.0.1-SNAPSHOT.jar    # :8091
java -jar xl-admin-goods/target/xl-admin-goods-0.0.1-SNAPSHOT.jar # :8092
java -jar xl-admin-order/target/xl-admin-order-0.0.1-SNAPSHOT.jar # :8093

# 7. 前端
cd mall-frontend && npm i && npm run dev                            # :5173

# 8. Nginx 可选：conf/nginx.conf 启动（或 Windows 版 nginx.exe）
#    自动代理 /api/* → 后端，托管前端 dist
```

---

## 🐧 CentOS7 部署（双实例）

```bash
# JDK（Azul Zulu）
tar -xzf zulu17.46.15-ca-jdk17.0.14-linux_x64.tar.gz -C /opt
export JAVA_HOME=/opt/zulu17.46.15-ca-jdk17.0.14-linux_x64
export PATH=$JAVA_HOME/bin:$PATH

# 双实例
nohup java -jar xl-shop-goods.jar --server.port=8084 \
  > /opt/app/8084.log 2>&1 &
nohup java -jar xl-shop-goods.jar --server.port=8085 \
  > /opt/app/8085.log 2>&1 &

# Nginx upstream 直连本机双实例（最低延迟）
upstream xl_shop_goods_cluster {
    server 127.0.0.1:8084 weight=1 max_fails=3 fail_timeout=5s;
    server 127.0.0.1:8085 weight=1 max_fails=3 fail_timeout=5s;
    least_conn; keepalive 64;
}

# 验证
curl -s http://127.0.0.1/api/seckill/stock-status?goodsId=2026
curl -s -X POST http://127.0.0.1/api/seckill/buy \
  -d "goodsId=2026&userId=999951"
# {"success":true,"data":{"result":"SUCCESS","msg":"秒杀成功，订单正在生成中","code":0}}
```

---

## 🎯 核心设计亮点

### 1. Redis Lua 原子秒杀（无锁）

Lua 脚本 `seckill.lua` 在 Redis 单线程内原子执行，杜绝超卖：

```lua
local newStock = redis.call("HINCRBY", stockKey, "stock", -1)
if newStock < 0 then
    redis.call("HINCRBY", stockKey, "stock", 1)    -- 原子回滚
    return 3
end
local exist = redis.call("SISMEMBER", setKey, uid)
if exist == 1 then
    redis.call("HINCRBY", stockKey, "stock", 1)   -- 已买过回滚
    return 1
end
redis.call("SADD", setKey, uid)
return 0
```

### 2. MQ 异步削峰 + 零阻塞 HTTP

- `ThreadPoolExecutor(64 core / 256 max, LinkedBlockingQueue 10000)`
- HTTP 线程只做 Lua eval + queue.offer，**MQ convertAndSend 挪到后台**
- rollback 信息用 `ConcurrentHashMap<String, long[]>` 内存保存，省 1 次 Redis SET
- 双重限流：`AtomicInteger INFLIGHT` + `Semaphore(6000 tryAcquire 非阻塞)`

### 3. RabbitMQ 可靠投递 + 死信补偿

- publisher-confirm-correlated + publisher-returns + DeliveryMode=PERSISTENT
- ConfirmCallback 失败自动从内存取 [goodsId,userId] 调 Lua `refundSeckill` 回滚库存
- Nack + requeue=false 进 TTL 5min 死信队列
- 死信监听器自动重试 ≤ 3 次（Redis INCRBY 计次），仍失败则人工兜底

### 4. Nginx 七层 LB + 限流

```nginx
upstream xl_shop_goods_cluster {
    server 127.0.0.1:8084 weight=1 max_fails=3 fail_timeout=5s;
    server 127.0.0.1:8085 weight=1 max_fails=3 fail_timeout=5s;
    least_conn; keepalive 64;
}

limit_req_zone  $binary_remote_addr zone=seckill:10m rate=50000r/s;
limit_conn_zone $server_name zone=seckill_conn:10m;

location /api/seckill/ {
    proxy_pass http://xl_shop_goods_cluster;
    limit_req  zone=seckill burst=50000 nodelay;
    limit_conn seckill_conn 32;
}
```

### 5. 多级缓存 + send-and-check

- 秒杀列表/详情：Redis 5 分钟缓存 + `ConcurrentHashMap` 3 秒本地缓存
- 秒杀结果接口 **send-and-check 模式**：buy 直接查 Redis Set 返回最终结论，前端不再轮询
- 结果缓存 TTL 3s + Redis 分片查询与 Lua 用相同 5 级 key

### 6. 微服务身份透传

- `AuthLoginInterceptor` 从 Header 取 token → JWT 解析 → 存入 `UserLoginContext(ThreadLocal)`
- `FeignTokenTransInterceptor` 自动复制 JWT Header 到每个 Feign 请求
- 下游拦截器重建 Context，全链路无需手动传参

### 7. 柔性分布式事务（无 XA）

```
Redis 预扣库存 ──▶ MQ 异步 ──▶ MySQL 订单落地
  │                                │
  │ (失败)                          │ (失败)
  └── ConfirmCallback 自动回滚库存    └── DeadLetter + 3 次自动重试 + 人工兜底
```

退款流程：Lua 原子 HINCRBY +1 库存 + SREM 清 Set。

### 8. 幂等 & 防重复

- `seckill:done:{userId}:{goodsId}` Redis Set 拦截消费端 MQ 重复消息
- HINCRBY 库存负数原子回滚 = 天然幂等
- 退款流程 Lua 里 HEXISTS 校验 + SISMEMBER 校验

---

## 📂 目录结构

```
purchase-mall/
├── pom.xml                         # 聚合父 POM
├── sql/                            # 数据库脚本
├── nginx/conf/                      # Nginx 配置（含 Linux 版）
├── jmeter-test/                     # JMeter + Node.js 压测脚本
├── mall-frontend/                   # Vue 3 SPA
├── xl-gateway/
├── xl-user/
├── xl-shop-goods/                  # 秒杀核心模块
│   └── src/main/java/.../
│       ├── constant/SeckillLuaScript.java
│       ├── task/SeckillAsyncTask.java
│       ├── util/SeckillLuaUtil.java
│       ├── service/impl/SeckillService.java
│       └── config/AsyncConfig.java
├── xl-order/
│   └── src/main/java/.../
│       └── mq/consumer/SeckillOrderConsumer.java
├── xl-common/
├── xl-admin-user/ xl-admin-goods/ xl-admin-order/
└── resume.html / resume.pdf         # 项目配套简历
```

## 📝 License

个人学习项目。代码可自由参考，请勿直接照抄面试（懂了再用）。

---

⭐ 如果有帮助，欢迎 Star / Fork / Issue。
