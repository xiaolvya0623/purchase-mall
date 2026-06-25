package com.xiaolv.xlshopgoods.task;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.Map;

@Component
@Slf4j
public class SeckillAsyncTask {
    @Resource
    private RabbitTemplate rabbitTemplate;
    private static final String SECKILL_EXCHANGE = "seckill.exchange";
    private static final String SECKILL_ROUTING_KEY = "seckill.rk";

    /**
     * 异步发送RabbitMQ订单消息，剥离主线程IO阻塞
     */
    @Async("seckillAsyncExecutor")
    public void sendSeckillMsg(Map<String, Object> orderMsg, String msgId) {
        try {
            rabbitTemplate.convertAndSend(SECKILL_EXCHANGE, SECKILL_ROUTING_KEY, orderMsg, message -> {
                message.getMessageProperties().setCorrelationId(msgId);
                message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                return message;
            });
            log.info("异步发送秒杀订单MQ成功 msgId:{}", msgId);
        } catch (Exception e) {
            log.error("MQ发送失败 msgId:{},msg:{}", msgId, orderMsg, e);
            // 投递失败由rabbitTemplate异步confirm回调统一回滚库存，此处仅打印日志
        }
    }
}