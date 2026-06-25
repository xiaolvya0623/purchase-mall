package com.xiaolv.xlshopgoods.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaolv.xlshopgoods.domain.po.Goods;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface GoodsMapper extends BaseMapper<Goods> {


}