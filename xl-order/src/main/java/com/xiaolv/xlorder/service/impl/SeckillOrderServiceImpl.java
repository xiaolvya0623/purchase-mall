package com.xiaolv.xlorder.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiaolv.xlorder.domain.po.Order;
import com.xiaolv.xlorder.domain.po.SeckillOrder;
import com.xiaolv.xlorder.mapper.SeckillOrderMapper;
import com.xiaolv.xlorder.service.IOrderService;
import com.xiaolv.xlorder.service.ISeckillOrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
public class SeckillOrderServiceImpl extends ServiceImpl<SeckillOrderMapper, SeckillOrder> implements ISeckillOrderService {

    @Resource
    private SeckillOrderMapper seckillOrderMapper;
    @Resource
    private IOrderService orderService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createSeckillOrder(Long goodsId, Long userId) {
        // 1. 幂等校验：防止重复消费重复创建订单
        if (userHasSeckillOrder(userId, goodsId)) {
            log.info("用户{}商品{}已存在秒杀订单，跳过创建", userId, goodsId);
            return;
        }

        // 2. 构建主订单
        String orderNo = "SK" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0,6);
        Order mainOrder = new Order();
        mainOrder.setOrderNo(orderNo);
        mainOrder.setUserId(userId);
        mainOrder.setTotalAmount(new BigDecimal("99.00"));
        mainOrder.setPayAmount(new BigDecimal("99.00"));
        mainOrder.setPayStatus(0);
        mainOrder.setDeliveryStatus(0);
        mainOrder.setShopId(1L);
        mainOrder.setRefundStatus(0);
        mainOrder.setCreateTime(LocalDateTime.now());
        mainOrder.setUpdateTime(LocalDateTime.now());
        orderService.save(mainOrder);



        // 4. 秒杀子订单记录
        SeckillOrder seckillOrder = new SeckillOrder();
        seckillOrder.setOrderId(mainOrder.getId());
        seckillOrder.setUserId(userId);
        seckillOrder.setGoodsId(goodsId);
        seckillOrder.setStatus(0);
        seckillOrder.setCreateTime(LocalDateTime.now());
        seckillOrderMapper.insert(seckillOrder);

        log.info("秒杀订单创建完成 orderNo={},userId={},goodsId={}", orderNo, userId, goodsId);
    }

    @Override
    public boolean userHasSeckillOrder(Long userId, Long goodsId) {
        int count = seckillOrderMapper.countUserGoodsOrder(userId, goodsId);
        return count > 0;
    }
}