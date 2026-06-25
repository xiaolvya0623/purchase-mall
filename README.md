# purchase-mall
基于 SpringBoot + RabbitMQ + Redis 实现高并发分布式秒杀，通过 Lua 库存分片、消息死信重试、多层幂等缓存、生产者 Confirm 回调保障 Redis 缓存、MySQL、消息中间件数据最终一致性，包含下单防超卖、售后退款防重复累加完整柔性分布式事务兜底方案。
