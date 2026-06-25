package com.xiaolv.xladminorder.mapper;

import com.xiaolv.xladminorder.domain.po.SeckillOrder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * <p>
 * 秒杀订单表 Mapper 接口
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-24
 */
@Mapper
public interface SeckillOrderMapper extends BaseMapper<SeckillOrder> {

    /**
     * 将秒杀订单改为已取消
     */
    @Update("UPDATE seckill_order SET status = 3 WHERE order_id = #{orderId}")
    void cancelOrder(@Param("orderId") Long orderId);


}
