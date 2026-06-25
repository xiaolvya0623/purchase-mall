package com.xiaolv.xlorder.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiaolv.xlorder.domain.po.Order;
import com.xiaolv.xlorder.domain.po.SeckillOrder;
import com.xiaolv.xlorder.mapper.OrderMapper;
import com.xiaolv.xlorder.mapper.SeckillOrderMapper;
import com.xiaolv.xlorder.service.IOrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements IOrderService {

    @Resource
    private SeckillOrderMapper seckillOrderMapper;
    @Resource
    private RabbitTemplate rabbitTemplate;
    private static final String SECKILL_REFUND_QUEUE = "seckill.refund.queue";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelSeckillOrder(Long userId, String orderNo) {
        // 1. 查询秒杀订单
        SeckillOrder seckillOrder = seckillOrderMapper.getByOrderNo(orderNo);
        if (seckillOrder == null) {
            log.warn("取消订单：不存在该秒杀订单 orderNo={}", orderNo);
            return false;
        }
        // 校验下单人
        if (!seckillOrder.getUserId().equals(userId)) {
            log.warn("取消订单：用户无权限 userId={},orderUserId={}", userId, seckillOrder.getUserId());
            return false;
        }
        // 仅待支付可取消
        if (!seckillOrder.getStatus().equals(0)) {
            log.warn("取消订单：订单非待支付状态，不可取消 status={}", seckillOrder.getStatus());
            return false;
        }

        // 2. 更新秒杀订单状态为已取消
        seckillOrder.setStatus(2);
        seckillOrder.setCancelTime(LocalDateTime.now());
        seckillOrderMapper.updateById(seckillOrder);

        // 3. 更新主订单状态
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getId, seckillOrder.getOrderId());
        Order order = getOne(wrapper);
        order.setRefundStatus(1);
        updateById(order);

        // 4. 发送退款MQ通知商品模块回滚Redis库存
        Map<String,Object> msg = new HashMap<>();
        msg.put("userId", userId);
        msg.put("goodsId", seckillOrder.getGoodsId());
        rabbitTemplate.convertAndSend(SECKILL_REFUND_QUEUE, msg);
        log.info("订单取消成功，发送库存回滚消息 orderNo={},goodsId={}", orderNo, seckillOrder.getGoodsId());
        return true;
    }


}