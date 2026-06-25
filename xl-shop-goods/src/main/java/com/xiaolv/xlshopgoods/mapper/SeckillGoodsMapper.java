package com.xiaolv.xlshopgoods.mapper;



import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaolv.xlshopgoods.domain.po.SeckillGoods;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SeckillGoodsMapper extends BaseMapper<SeckillGoods> {
    // 数据库扣减库存（乐观锁防超卖）

    int deductStock(@Param("id") Long id);
}
