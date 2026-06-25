package com.xiaolv.xlorder.service;

public interface ISeckillOrderService {
    /**
     * MQ消费：异步创建秒杀订单
     * @param goodsId 秒杀商品id
     * @param userId 用户id
     */
    void createSeckillOrder(Long goodsId, Long userId);

    /**
     * 判断用户是否已下单该商品（幂等）
     */
    boolean userHasSeckillOrder(Long userId, Long goodsId);
}