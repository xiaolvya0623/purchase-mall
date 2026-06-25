package com.xiaolv.xladminorder.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xiaolv.xladminorder.domain.po.SeckillRefundOrder;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xiaolv.xlcommon.result.Result;

/**
 * 秒杀退款单服务接口
 */
public interface ISeckillRefundOrderService extends IService<SeckillRefundOrder> {

    /**
     * 商家审核退款单
     * @param refundId 退款单ID
     * @param auditType 审核类型 2同意 3拒绝
     * @param shopId 当前登录商家店铺ID（上下文自动传入，前端不传）
     * @return 审核结果
     */
    Result auditRefund(Long refundId, Integer auditType, Long shopId);

    /**
     * 分页查询本店退款单
     * @param status 退款单状态（可选）
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @param shopId 当前登录商家店铺ID（上下文自动传入）
     * @return 分页数据
     */
    IPage<SeckillRefundOrder> pageList(Integer status, Long pageNum, Long pageSize, Long shopId);
}