package com.xiaolv.xlshopgoods.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiaolv.xlshopgoods.domain.po.GoodsCategory;
import com.xiaolv.xlshopgoods.mapper.GoodsCategoryMapper; // 必须导入Mapper
import com.xiaolv.xlshopgoods.service.IGoodsCategoryService;
import org.springframework.stereotype.Service;

@Service
// 规范：ServiceImpl<Mapper, 实体类>
public class GoodsCategoryServiceImpl extends ServiceImpl<GoodsCategoryMapper, GoodsCategory> implements IGoodsCategoryService {

}