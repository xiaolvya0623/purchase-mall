package com.xiaolv.xladmingoods.service.impl;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiaolv.xladmingoods.domain.po.Shop;
import com.xiaolv.xladmingoods.mapper.ShopMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 商铺表 服务实现类
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-24
 */
@Service
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements IService<Shop> {

}
