package com.xiaolv.xlorder.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiaolv.xlorder.domain.po.Order;

public interface IOrderService extends IService <Order> {
    /**
     * 取消秒杀订单
     * @param userId 当前登录用户
     * @param orderNo 订单编号
     * @return true成功 false失败
     */
    boolean cancelSeckillOrder(Long userId, String orderNo);


}