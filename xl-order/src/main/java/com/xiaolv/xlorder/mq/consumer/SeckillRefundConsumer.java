package com.xiaolv.xlorder.mq.consumer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import java.util.Map;

@Slf4j
@Component
public class SeckillRefundConsumer {

    @RabbitListener(queues = "seckill.refund.queue")
    public void consumeRefundMsg(Map<String,Object> msg){
        Long userId = Long.valueOf(msg.get("userId").toString());
        Long goodsId = Long.valueOf(msg.get("goodsId").toString());
        log.info("收到订单取消退款消息，通知商品服务回滚库存 userId={},goodsId={}",userId,goodsId);
        // 这里只做通知，真实库存回滚逻辑在goods模块SeckillService#seckillRefund
    }
}