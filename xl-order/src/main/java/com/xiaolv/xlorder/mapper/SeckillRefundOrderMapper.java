package com.xiaolv.xlorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaolv.xlorder.domain.po.SeckillRefundOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SeckillRefundOrderMapper extends BaseMapper<SeckillRefundOrder> {
    // 更新退款单审核状态与审核时间
    @Update("update seckill_refund_order set status=#{status},audit_time=now() where id=#{id}")
    int auditRefund(Long id, Integer status);
}