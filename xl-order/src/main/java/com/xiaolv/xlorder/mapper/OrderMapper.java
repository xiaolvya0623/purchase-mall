package com.xiaolv.xlorder.mapper;

import com.xiaolv.xlorder.domain.po.Order;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 订单主表 Mapper 接口
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-17
 */
public interface OrderMapper extends BaseMapper<Order> {
    // 自定义查询：根据订单号+用户ID查询订单
    Order getByOrderNoAndUserId(@Param("orderNo") String orderNo, @Param("userId") Long userId);
    // 自定义更新订单
    int updateById(@Param("order") Order order);
}
