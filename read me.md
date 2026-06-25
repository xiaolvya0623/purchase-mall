

# 一.商城秒杀后台项目简介

### 一、项目概述

本项目是一套**多商户分布式秒杀电商后台系统**，面向平台入驻商家提供商品管理、分类维护、秒杀活动配置、订单处理、退款审核等全链路后台管理能力，采用微服务架构拆分业务，依托中间件实现高并发秒杀流量削峰、库存一致性保障、异步订单解耦，严格基于商铺维度做数据隔离，杜绝跨店铺越权操作，适配中小多商户商城秒杀业务场景。

项目 Maven 模块结构

```
purchasemall 【聚合父工程，统一依赖版本管理】
├─ xl-common        公共基础模块（全服务依赖）
├─ xl-gateway       API网关（路由、鉴权、跨域、Token透传）
# C端买家服务（/api/** 接口
├─ xl-user          C端买家用户（注册、登录、个人信息）
├─ xl-shop-goods    C端商品/商铺浏览查询
├─ xl-order         C端订单、买家退款申请
# B端商家后台服务（/admin/** 接口）
├─ xl-admin-user    后台管理员、角色、权限管理
├─ xl-admin-goods   商家商品、商铺管理（新增/上下架）
├─ xl-admin-order   商家订单、退款审核
```

各模块职责说明

1. purchasemall（父工程）

   统一管理所有依赖版本、插件配置，子模块直接继承，无需重复定义版本；

2. xl-common 公共模块

   - 双端登录线程上下文 `UserLoginContext`；
   - 网关 Feign 透传 Token 拦截器；
   - 统一返回 `Result`、全局异常处理器；
   - Redis订单全局唯一id、Redis缓存击穿雪崩穿透解决工具，UUID、分页等通用工具；
   - 通用 MVC 配置、接口文档；

3. xl-gateway 网关

   - 路由分发：区分 `/api/**` C 端、`/admin/**` B 端；
   - 全局鉴权过滤器，区分两套 Token 校验，白名单：登录、注册、验证码免 Token 访问；
   - 请求头向下游微服务透传登录凭证；

4. C 端服务（面向普通消费者，仅操作本人数据）

   - xl-user：买家账号注册登录、个人资料；
   - xl-shop-goods：商品秒杀、商铺、分类前台浏览；
   - xl-order：异步创建秒杀订单、取消订单、发起退款申请；

5. B 端后台服务（商家运营，全平台数据 + 本店数据隔离）

   - xl-admin-user：后台商家账号创建，登录，店铺创建；
   - xl-admin-goods：商户管理、商品新增 / 上下架、库存修改；
   - xl-admin-order：商家订单分页、退款审核；



### 二、环境部署架构

1. 注册配置中心 Nacos

   部署于开发本机，统一管理全服务配置、服务注册与发现，实现配置热更新、服务动态上下线，微服务间通过 Nacos 完成 Feign 远程调用寻址。

2. 持久层 MySQL

   独立虚拟机部署，存储商户、买家、商铺、商品、分类、秒杀活动、订单、退款等全业务结构化数据；表设计基于商铺shop_id

   做天然数据隔离，分层区分普通商品库存、秒杀活动库存，配套索引优化分页、关联查询性能。

3. 缓存中间件 Redis

   虚拟机独立部署，承担三大核心能力：

   - 登录 Token 分布式存储，网关鉴权、解析商铺身份；
   - 秒杀高并发预扣库存、分片一人一单防重复抢购，通过 Lua 脚本保证库存操作原子性；
   - MQ 消息投递失败库存回滚标记、幂等防重复调用缓存，保障库存数据最终一致。

4. 消息队列 RabbitMQ

   虚拟机独立部署，实现秒杀下单异步解耦：前端抢购请求预扣 Redis 库存后直接返回结果，异步线程投递消息，由消费线程异步创建数据库秒杀订单；配套消息投递确认、路由失败回调机制，消息丢失自动回滚 Redis 库存，避免超卖、漏单问题。

### 三、核心技术栈

后端：SpringBoot + SpringCloud Nacos + OpenFeign + MyBatis-Plus

中间件：Redis（Lua 分片秒杀）、RabbitMQ（异步消息、死信回调）

数据库：MySQL（多商户分隔离表设计）

工具：ThreadLocal 线程上下文、全局 Feign 鉴权拦截器、分布式事务兜底

### 四、核心业务能力

1. 商户 & 权限体系

   商家账号与商铺多对多绑定，网关解析登录 Token 携带商铺身份存入线程上下文；所有后台接口、Feign 远程调用自动透传商铺标识，全链路校验操作归属，禁止跨商铺编辑商品、审核退款、操作库存。

2. 商品 & 分类管理

   商家新增 / 维护自有商品、树形两级商品分类，分类、商品强制绑定当前登录商铺；

3. 高并发秒杀核心能力

4. Redis 分片 Lua 脚本原子预扣库存，前置拦截重复抢购、库存不足请求；MQ 异步创建订单削峰压减 MySQL 压力；消息投递异常自动回滚 Redis 库存；商家后台支持预热秒杀库存、一键清理秒杀缓存。

5. 秒杀订单 & 售后退款

   秒杀订单独立存储，商家后台分页查询本店订单；买家发起退款后商家审核，Feign 远程调用商品服务完成 Redis + 数据库库存恢复；Lua 脚本防重复退款，幂等缓存避免库存重复累加。

### 五、架构设计优势

1. **部署分层解耦**：Nacos 本地轻量化部署便于开发调试，数据库、缓存、消息队列独立虚拟机隔离，生产环境可独立扩容、故障互不影响；
2. **秒杀高并发保障**：Redis 前置拦截绝大部分流量，MQ 异步化解数据库压力，Lua + 消息回调双重兜底防止超卖；
3. **多商户数据安全隔离**：全链路携带商铺标识，数据库、缓存、远程调用三层校验，天然隔离不同店铺业务数据；
4. **分布式一致性兜底**：Redis 预扣 + MQ 异步落库 + 消息失败回滚 + 退款幂等多重机制，保证秒杀库存、订单数据最终一致。

# 二，mall_c 数据库 10 张完整表关联关系梳理

库内表清单：

```
user`、`shop`、`shop_account`、`shop_account_shop`、`goods_category`、`goods`、`seckill_goods`、`t_order`、`seckill_order`、`seckill_refund_order
```

### 一、主体角色表（买家 / 商家 / 商铺）

### 1. user 普通买家表（C 端消费者）

主键：`id`

对外关联：

- `t_order.user_id` = `user.id`（普通订单下单人）
- `seckill_order.user_id` = `user.id`（秒杀下单人）
- `seckill_refund_order.user_id` = `user.id`（退款申请人）

### 2. shop 商铺表

主键：`id`

对外关联：

1. 多对多中间表：`shop_account_shop.shop_id` = `shop.id`
2. 商品类：`goods.shop_id` / `goods_category.shop_id` / `seckill_goods.shop_id`
3. 订单类：`t_order.shop_id` / `seckill_order.shop_id` / `seckill_refund_order.shop_id`

### 3. shop_account 商家后台管理员账号

主键：`id`

对外关联：`shop_account_shop.account_id` = `shop_account.id`

### 4. shop_account_shop 商家 - 商铺中间表（多对多）

联合唯一键 `(account_id,shop_id)`

- `account_id` → `shop_account.id`

- ```
  shop_id → shop.id
  ```

  

  业务：一个管理员可绑定多家商铺，一个商铺可分配多个管理员

### 二、商品 & 分类模块

### 5. goods_category 商品分类（新增 shop_id 字段后）

主键：`id`

1. 自关联树形：`parent_id` = 本表 id（0 = 一级分类）
2. 归属商铺：`shop_id` → `shop.id`
3. 商品关联：`goods.category_id` = `goods_category.id`

### 6. goods 普通商品主表

主键：`id`

1. 所属商铺：`shop_id` → `shop.id`
2. 所属分类：`category_id` → `goods_category.id`
3. 秒杀一对一：`seckill_goods.goods_id` = `goods.id`（唯一约束，一个商品仅一场秒杀）
4. 普通订单项：`order_item.goods_id` = `goods.id`

### 7. seckill_goods 秒杀活动商品表

主键：`id`

1. 绑定基础商品：`goods_id` → `goods.id`（唯一 uk）
2. 归属商铺：`shop_id` → `shop.id`
3. 秒杀订单：`seckill_order.goods_id` = `seckill_goods.id`
4. 退款单：`seckill_refund_order.goods_id` = `seckill_goods.id`

### 三、订单、售后模块

### 8. t_order 普通订单主表

主键：`id`，唯一订单号 `order_no`

1. 下单买家：`user_id` → `user.id`
2. 所属商铺：`shop_id` → `shop.id`
3. 一对多订单项：`order_item.order_id` = `t_order.id`

### 9. seckill_order 秒杀订单表

主键：`id`，唯一订单号 `order_id`

1. 下单用户：`user_id` → `user.id`
2. 秒杀商品：`goods_id` → `seckill_goods.id`
3. 归属商铺：`shop_id` → `shop.id`
4. 退款关联：`seckill_refund_order.order_id` = `seckill_order.order_id`

### 10. seckill_refund_order 秒杀退款售后单

主键：`id`

1. 原秒杀订单：`order_id` → `seckill_order.order_id`
2. 秒杀商品：`goods_id` → `seckill_goods.id`
3. 操作商铺：`shop_id` → `shop.id`
4. 退款申请人：`user_id` → `user.id`

### 一对多 / 多对多总览

1. shop 商铺 一对多

   goods、goods_category、seckill_goods、t_order、seckill_order、seckill_refund_order

2. shop_account ↔ shop 多对多

   通过中间表 shop_account_shop

3. **goods_category 一对多 goods**，自身树形自关联

4. **goods 一对一 seckill_goods**（uk_goods_id 唯一约束）

5. user 买家 一对多

   t_order、seckill_order、seckill_refund_order

6. seckill_goods 一对多

   seckill_order、seckill_refund_order



# 三，purchase-mall 分布式微电商项目亮点清单

### 一、架构设计亮点

1. 标准化 Spring Cloud Alibaba 微服务拆分

   按业务域垂直拆分模块：C 端用户 / 商品 / 订单、B 端商家管理、网关、公共依赖模块，低耦合可独立部署扩容；父工程统一 Maven 依赖版本管理，杜绝版本冲突，全项目 JDK17 统一规范。

2. 双端流量隔离网关架构

   Gateway 作为唯一流量入口，通过路由区分  C 端普通买家

   ```
   /api/**
   ```

    B 端商家后台

   ```
   /admin/**
   ```

   两套登录体系完全隔离，统一鉴权、跨域、Token 透传，白名单放行登录 / 验证码接口。

   

3. 公共依赖统一封装

   ```
   xl-common
   ```

    抽离全局工具、统一返回体、全局异常、登录上下文、Feign 拦截器，全服务复用，消除重复样板代码。

### 二、权限与数据安全亮点

1. 商家店铺数据强隔离

   采用多对多中间表 

   ```
   ShopAccountShop
   ```

    绑定商家与商铺关系，所有 B 端增删改查接口强制校验商家绑定商铺 ID，杜绝越权查看 / 编辑其他店铺商品、订单、退款；前端无法篡改商铺 ID，以服务端 DB 绑定关系为准。

2. 双套无状态登录 Token 体系

   C 端买家 Token、B 端商家管理员 Token 使用不同 Redis Key 前缀隔离存储，通过 ThreadLocal实现 ，UserLoginContext线程上下文，Feign 远程调用自动透传登录身份，下游接口直接获取当前操作人信息。

### 三、缓存高并发防护亮点（三大缓存问题完整闭环）

1. 通用缓存工具封装 CacheClient

   统一封装 Redis 操作，内置三大防护能力，全项目复用，避免每个业务手写缓存逻辑：

   - 缓存穿透：不存在 ID 自动缓存空值 2 分钟，恶意无效请求不打穿数据库；
   - 缓存雪崩：写入缓存自动叠加 0~30 秒随机 TTL 偏移，打散批量过期时间；

2. 秒杀热点商品缓存击穿专项优化

   秒杀库存采用逻辑过期方案解决热点 Key 击穿：缓存过期时仅单异步线程更新 DB，海量并发直接返回旧库存，无请求阻塞，适配秒杀超高并发场景；搭配分布式互斥锁兜底。

3. 缓存一致性保障

   商品新增 / 编辑 / 删除后主动删除对应 Redis 缓存，秒杀库存提供单独清理接口，商家可手动同步库存缓存，保证 DB 与 Redis 数据一致。

### 四、秒杀高并发业务亮点

1. 秒杀库存预热前置机制

   商家后台提供库存预热接口，仅本店管理员可操作，提前将商品库存同步至 Redis，秒杀流量前置拦截，大幅降低数据库压力；

2. 库存缓存逻辑过期设计

   秒杀库存不依赖 Redis 物理过期，靠自定义过期时间戳控制失效，物理缓存设置 30 天兜底，避免热点 Key 集中失效；

3. 权限绑定秒杀操作

   库存预热、清理缓存接口纳入商铺权限校验，仅对应店铺商家可操作，防止恶意篡改其他店铺秒杀库存。

   | 模块                  | 接口 / 场景                | 穿透风险          | 雪崩风险            | 击穿风险             | 当前防护         |
   | --------------------- | -------------------------- | ----------------- | ------------------- | -------------------- | ---------------- |
   | xl-shop-goods (C 端)  | 商品详情 `/api/goods/{id}` | ✅已防护（空缓存） | ✅已防护（随机 TTL） | 无                   | 穿透 / 雪崩防护  |
   | xl-admin-goods (商家) | 秒杀库存预热 / 查询        | ✅已防护           | ✅物理 30 天无雪崩   | ✅逻辑过期 + 分布式锁 | 三大防护全部闭环 |

### 五、持久层与代码规范亮点

1. MyBatis-Plus 标准化封装

   统一分页、Lambda 条件构造器，分页查询、单条查询分层清晰，代码无原生硬编码 SQL；

2. 分层统一规范

   所有微服务固定分层：controller（接口）→service（业务）→mapper（持久层）→entity/DTO（实体传输对象），代码可读性高；

3. 全局统一返回与异常处理

   全接口统一 Result，响应格式，全局异常处理器捕获运行时异常，统一返回友好业务提示，无需每个接口单独 try-catch。

### 六、中间件与运维配置亮点

1. ### Nacos 统一配置 + 注册中心

   所有服务注册发现，公共配置 mall-common.yaml统一管理 Redis、数据库参数，配置动态刷新无需重启服务；

2. RabbitMQ 异步解耦预留扩展

   项目架构预留消息队列能力，可快速接入订单创建、售后退款异步通知、库存回滚等异步业务；

3. Knife4j 自动接口文档

   基于 OpenAPI3 自动生成前后端联调接口文档，支持在线调试，无需手动维护接口文档注释；

4. Redis 连接池标准化

   统一使用 StringRedisTemplate，序列化规则全局统一，缓存工具封装连接池复用逻辑，优化并发 Redis 请求性能。

### 七、业务完整电商闭环亮点

覆盖电商全链路业务：

1. C 端：商品浏览、分页查询、购物车、下单、发起退款；
2. B 端：商铺管理、商品上下架、订单管理、退款审核、秒杀库存管理；
3. 交易权限闭环：从商品创建、编辑、秒杀预热到订单、退款全链路店铺数据隔离，形成完整多商户电商业务闭环。

### 八、可扩展性亮点

1. 模块完全解耦，可单独扩容订单、商品服务应对大促流量；
2. 缓存工具、登录上下文、权限校验均抽离公共模块，新增业务模块直接复用；
3. 秒杀逻辑内置商品服务，无需新增独立秒杀微服务，架构轻量化；
4. 支持扩展分布式锁、限流、分表分库、ES 商品检索等高阶特性