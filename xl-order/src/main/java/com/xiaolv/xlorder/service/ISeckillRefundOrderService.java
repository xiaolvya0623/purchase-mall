package com.xiaolv.xlorder.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xlorder.domain.po.SeckillRefundOrder;

/**
 * 秒杀退款单 服务接口
 *
 * @author xiaolv
 * @since 2026-06-24
 */
public interface ISeckillRefundOrderService extends IService<SeckillRefundOrder> {

    /**
     * 用户提交退款申请（仅生成退款单，不释放库存）
     * @param orderId 秒杀全局订单号 seckill_order.order_id
     */
    Result applyRefund(Long orderId);


}