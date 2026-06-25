package com.xiaolv.xlorder.mq.consumer;

import com.rabbitmq.client.Channel;
import com.xiaolv.xlorder.service.ISeckillOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class SeckillOrderConsumer {
    @Resource
    private ISeckillOrderService seckillOrderService;
    private final StringRedisTemplate stringRedisTemplate;

    // Redis下单完成标记前缀
    private static final String SECKILL_DONE_KEY_PREFIX = "seckill:done:";
    // 库存回滚缓存前缀，和生产者统一
    private static final String ROLLBACK_STOCK_CACHE = "seckill:rollback:";
    // 消息重试次数缓存前缀
    private static final String RETRY_COUNT_KEY_PREFIX = "seckill:retry:";
    // done标记过期时长2小时
    private static final long EXPIRE_HOUR = 2;
    // 最大允许重试3次
    private static final int MAX_RETRY_TIMES = 3;

    @RabbitListener(queues = "seckill.order.queue")
    public void consumeSeckillOrder(Message message, Map<String, Object> msg, Channel channel) {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String msgId = message.getMessageProperties().getCorrelationId();
        String redisIdempotentKey;
        String rollbackCacheKey;
        String retryCountKey = RETRY_COUNT_KEY_PREFIX + msgId;
        Long goodsId;
        Long userId;

        // 1. 本条消息重试次数自增，缓存1小时自动过期
        Long currentRetry = stringRedisTemplate.opsForValue().increment(retryCountKey, 1);
        stringRedisTemplate.expire(retryCountKey, 1, TimeUnit.HOURS);
        log.info("消息msgId={},当前重试次数={}", msgId, currentRetry);

        // 达到最大重试次数，永久丢死信，停止循环重试
        if (currentRetry > MAX_RETRY_TIMES) {
            log.error("消息{}已达到最大重试{}次上限，永久进入死信队列", msgId, MAX_RETRY_TIMES);
            try {
                if (channel.isOpen()) {
                    channel.basicNack(deliveryTag, false, false);
                }
            } catch (IOException ioEx) {
                log.error("达到最大重试次数发送Nack异常 msgId={}", msgId, ioEx);
            }
            return;
        }

        // 2. 前置校验消息参数，参数非法脏消息直接丢死信，不重试
        try {
            Object goodsIdObj = msg.get("goodsId");
            Object userIdObj = msg.get("userId");
            if (goodsIdObj == null || userIdObj == null) {
                log.error("消息参数缺失 goodsId/userId, msgId={}", msgId);
                if (channel.isOpen()) {
                    channel.basicNack(deliveryTag, false, false);
                }
                return;
            }
            goodsId = Long.valueOf(goodsIdObj.toString());
            userId = Long.valueOf(userIdObj.toString());
        } catch (Exception e) {
            log.error("消息参数转换失败 msg={}, msgId={}", msg, msgId, e);
            if (channel.isOpen()) {
                try {
                    channel.basicNack(deliveryTag, false, false);
                } catch (IOException ioEx) {
                    log.error("参数转换失败消息发送Nack回执异常 msgId={}", msgId, ioEx);
                }
            }
            return;
        }

        log.info("开始消费秒杀消息 userId={},goodsId={},msgId={}", userId, goodsId, msgId);
        redisIdempotentKey = SECKILL_DONE_KEY_PREFIX + userId + ":" + goodsId;
        rollbackCacheKey = ROLLBACK_STOCK_CACHE + msgId;

        try {
            // 3. 幂等拦截：已下单直接ack丢弃，清理rollback、重试计数缓存
            Boolean hasRecord = stringRedisTemplate.hasKey(redisIdempotentKey);
            if (hasRecord) {
                log.warn("Redis幂等拦截：用户{}商品{}已下单，丢弃消息", userId, goodsId);
                stringRedisTemplate.delete(rollbackCacheKey);
                stringRedisTemplate.delete(retryCountKey);
                log.info("幂等拦截完成，清理库存回滚标记、重试计数 msgId={}", msgId);
                if (channel.isOpen()) {
                    channel.basicAck(deliveryTag, false);
                }
                return;
            }

            // 4. 执行数据库创建订单（事务操作，失败抛异常不会走set done）
            seckillOrderService.createSeckillOrder(goodsId, userId);
            log.info("秒杀订单创建完成 userId={},goodsId={}", userId, goodsId);

            // 仅订单入库成功后，才写入done幂等标记，清理全部临时缓存
            stringRedisTemplate.opsForValue().set(redisIdempotentKey, "1", EXPIRE_HOUR, TimeUnit.HOURS);
            stringRedisTemplate.delete(rollbackCacheKey);
            stringRedisTemplate.delete(retryCountKey);

            // 正常确认消息，MQ永久删除消息
            if (channel.isOpen()) {
                channel.basicAck(deliveryTag, false);
            }
        } catch (Exception e) {
            log.error("消费创建订单异常，等待5秒TTL超时自动重试 userId={},goodsId={},msgId={},当前重试次数={}",
                    userId, goodsId, msgId, currentRetry, e);
            // 业务异常不手动Nack，不发送ACK回执，等待5s消息TTL超时自动走死信循环重试
            // 不写入done标记、不删除rollback缓存，保留库存回滚凭证
        }
    }
}