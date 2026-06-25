package com.xiaolv.xladminorder.mapper;

import com.xiaolv.xladminorder.domain.po.SeckillRefundOrder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-24
 */
public interface SeckillRefundOrderMapper extends BaseMapper<SeckillRefundOrder> {

    /**
     * 更新退款单审核状态
     * @param refundId 退款单id
     * @param status 2同意 3拒绝
     */
    @Update("UPDATE seckill_refund_order SET status = #{status}, audit_time = NOW() WHERE id = #{refundId}")
    void auditRefund(@Param("refundId") Long refundId, @Param("status") Integer status);



}
