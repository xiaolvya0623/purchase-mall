package com.xiaolv.xlorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaolv.xlorder.domain.po.SeckillOrder;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface SeckillOrderMapper extends BaseMapper<SeckillOrder> {

    /** 根据用户+商品查询是否存在秒杀订单（幂等防重复下单） */
    @Select("select count(1) from seckill_order where user_id = #{userId} and goods_id = #{goodsId}")
    int countUserGoodsOrder(@Param("userId") Long userId, @Param("goodsId") Long goodsId);

    /** 根据订单号查询秒杀订单 */
    @Select("select * from seckill_order so left join t_order o on so.order_id = o.id where o.order_no = #{orderNo}")
    SeckillOrder getByOrderNo(@Param("orderNo") String orderNo);


    // 根据全局订单号查询
    @Select("select * from seckill_order where order_id = #{orderId}")
    SeckillOrder selectByOrderId(Long orderId);

    // 更新订单为已取消
    @Update("update seckill_order set status=2,cancel_time=now() where order_id=#{orderId}")
    int cancelOrder(Long orderId);

    // 判断该订单是否已有退款单
    @Select("select count(1) from seckill_refund_order where order_id=#{orderId}")
    long countRefundByOrderId(Long orderId);
}