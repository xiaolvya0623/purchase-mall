package com.xiaolv.xlshopgoods.task;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.amqp.core.Message;

import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Slf4j
public class SeckillAsyncTask {
    @Resource
    private RabbitTemplate rabbitTemplate;

    public static final String SECKILL_EXCHANGE = "seckill.exchange";
    public static final String SECKILL_ROUTING_KEY = "seckill.rk";
    private static final int MAX_INFLIGHT = 8000;
    private static final int PERMITS = 6000;
    private static final Semaphore PERMIT = new Semaphore(PERMITS);

    public static final AtomicInteger INFLIGHT = new AtomicInteger(0);
    public static final ConcurrentMap<String, long[]> INFLIGHT_MAP = new ConcurrentHashMap<>();

    private static final int ASYNC_POOL_CORE = 64;
    private static final int ASYNC_POOL_MAX = 256;
    private static final int ASYNC_POOL_QUEUE = 10000;
    private static final ThreadPoolExecutor ASYNC_POOL = new ThreadPoolExecutor(
            ASYNC_POOL_CORE, ASYNC_POOL_MAX, 60L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(ASYNC_POOL_QUEUE),
            new NamedThreadFactory("seckill-mq-"),
            (r, ex) -> log.warn("MQ异步线程池饱和，丢弃任务 active={} queue={}", ex.getActiveCount(), ex.getQueue().size()));

    private static final class NamedThreadFactory implements ThreadFactory {
        private final String prefix;
        private final ThreadGroup group;
        private final AtomicInteger n = new AtomicInteger(1);

        NamedThreadFactory(String prefix) {
            this.prefix = prefix;
            this.group = new ThreadGroup(Thread.currentThread().getThreadGroup(), prefix);
        }

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(group, r, prefix + n.getAndIncrement(), 0);
            t.setDaemon(true);
            if (t.getPriority() != Thread.NORM_PRIORITY)
                t.setPriority(Thread.NORM_PRIORITY);
            return t;
        }
    }

    public static int getInflight() {
        return INFLIGHT.get();
    }

    public boolean canSend() {
        return INFLIGHT.get() < MAX_INFLIGHT && PERMIT.availablePermits() > 0;
    }

    public void submitSendSeckillMsg(Map<String, Object> orderMsg, String msgId,
            long goodsId, long userId) {
        if (INFLIGHT.get() >= MAX_INFLIGHT) {
            log.warn("MQ在途消息数已达上限{}，拒绝发送 msgId={}", MAX_INFLIGHT, msgId);
            return;
        }
        if (!PERMIT.tryAcquire()) {
            log.warn("发送信号量无可用配额，拒绝发送 msgId={}", msgId);
            return;
        }
        INFLIGHT.incrementAndGet();
        INFLIGHT_MAP.put(msgId, new long[] { goodsId, userId });
        ASYNC_POOL.submit(() -> {
            try {
                rabbitTemplate.convertAndSend(SECKILL_EXCHANGE, SECKILL_ROUTING_KEY, orderMsg, message -> {
                    message.getMessageProperties().setCorrelationId(msgId);
                    message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return message;
                });
            } catch (Exception e) {
                log.error("MQ发送异常 msgId:{}", msgId, e);
            } finally {
                PERMIT.release();
            }
        });
    }

    @PostConstruct
    public void init() {
        ConnectionFactory cf = rabbitTemplate.getConnectionFactory();
        if (cf == null) {
            log.warn("RabbitTemplate ConnectionFactory is NULL — RabbitMQ send may fail");
        }
        rabbitTemplate.setConfirmCallback((correlationData, ack, cause) -> {
            if (correlationData == null)
                return;
            String msgId = correlationData.getId();
            long[] meta = INFLIGHT_MAP.remove(msgId);
            if (ack) {
                INFLIGHT.decrementAndGet();
                return;
            }
            INFLIGHT.decrementAndGet();
            if (meta != null) {
                log.error("消息投递交换机失败，回滚库存 msgId={},goodsId={},userId={},原因={}",
                        msgId, meta[0], meta[1], cause);
            } else {
                log.error("消息投递交换机失败，回滚库存（元数据已丢） msgId={},原因={}", msgId, cause);
            }
        });
        rabbitTemplate.setReturnsCallback(returned -> {
            Message msg = returned.getMessage();
            String msgId = msg.getMessageProperties().getCorrelationId();
            long[] meta = INFLIGHT_MAP.remove(msgId);
            if (meta != null) {
                log.error("消息路由队列失败，回滚库存 msgId={},replyCode={},replyText={}",
                        msgId, returned.getReplyCode(), returned.getReplyText());
            } else {
                log.error("消息路由队列失败 msgId={},replyCode={},replyText={}",
                        msgId, returned.getReplyCode(), returned.getReplyText());
            }
        });
    }
}
