package com.xiaolv.xlorder.config;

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
    // 死信交换机
    @Bean
    public DirectExchange seckillDlxExchange() {
        return new DirectExchange("seckill.dlx.exchange");
    }
    // 死信队列
    @Bean
    public Queue seckillDlxQueue() {
        return new Queue("seckill.dlx.queue", true);
    }
    // 绑定死信队列
    @Bean
    public Binding seckillDlxBinding() {
        return BindingBuilder.bind(seckillDlxQueue()).to(seckillDlxExchange()).with("dlx.rk");
    }

    // 秒杀业务队列，绑定死信参数
    @Bean
    public Queue seckillOrderQueue() {
        Map<String, Object> args = new HashMap<>();
        // 绑定死信交换机
        args.put("x-dead-letter-exchange", "seckill.dlx.exchange");
        args.put("x-dead-letter-routing-key", "dlx.rk");
        // 每条消息5秒过期，超时自动进死信交换机
        args.put("x-message-ttl", 5000);
        // 最大重试次数3次
        args.put("x-max-length", 10000);
        return new Queue("seckill.order.queue", true, false, false, args);
    }


    // 死信交换机 重新绑定业务队列，用于重试
    @Bean
    public Binding dlxReBindOrderQueue() {
        return BindingBuilder.bind(seckillOrderQueue())
                .to(seckillDlxExchange())
                .with("seckill.order.rk"); // 和生产者发送消息的路由键一致
    }
}