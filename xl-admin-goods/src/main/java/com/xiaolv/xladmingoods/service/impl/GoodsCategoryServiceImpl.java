package com.xiaolv.xladmingoods.service.impl;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiaolv.xladmingoods.domain.po.GoodsCategory;
import com.xiaolv.xladmingoods.mapper.GoodsCategoryMapper;
import com.xiaolv.xladmingoods.service.IGoodsCategoryService;
import org.springframework.stereotype.Service;

@Service
public class GoodsCategoryServiceImpl extends ServiceImpl<GoodsCategoryMapper, GoodsCategory>implements IGoodsCategoryService  {
}
