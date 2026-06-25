package com.xiaolv.xlshopgoods.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitMqConfig {
    public static final String SECKILL_EXCHANGE = "seckill.exchange";
    public static final String SECKILL_QUEUE = "seckill.order.queue";
    public static final String SECKILL_ROUTING_KEY = "seckill.rk";
    // 死信交换机常量，和xl-order保持统一
    public static final String DLX_EXCHANGE = "seckill.dlx.exchange";
    public static final String DLX_ROUTING_KEY = "dlx.rk";

    // 秒杀业务直连交换机
    @Bean
    public DirectExchange seckillExchange() {
        return new DirectExchange(SECKILL_EXCHANGE, true, false);
    }

    // 队列参数和xl-order完全一致：死信 + 最大队列长度10000
    @Bean
    public Queue seckillOrderQueue() {
        Map<String, Object> args = new HashMap<>();
        // 死信配置
        args.put("x-dead-letter-exchange", DLX_EXCHANGE);
        args.put("x-dead-letter-routing-key", DLX_ROUTING_KEY);
        // 新增：和order对齐的队列最大长度限制
        args.put("x-max-length", 10000);
        return new Queue(SECKILL_QUEUE, true, false, false, args);
    }

    // 交换机绑定队列
    @Bean
    public Binding seckillBinding(Queue seckillOrderQueue, DirectExchange seckillExchange) {
        return BindingBuilder.bind(seckillOrderQueue).to(seckillExchange).with(SECKILL_ROUTING_KEY);
    }
}