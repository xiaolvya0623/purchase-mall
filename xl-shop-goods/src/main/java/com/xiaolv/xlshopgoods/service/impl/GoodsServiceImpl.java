package com.xiaolv.xlshopgoods.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiaolv.xlshopgoods.domain.dto.GoodsQueryDTO;
import com.xiaolv.xlshopgoods.domain.po.Goods;
import com.xiaolv.xlshopgoods.mapper.GoodsMapper;
import com.xiaolv.xlshopgoods.service.IGoodsService;
import com.xiaolv.xlshopgoods.util.CacheClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class GoodsServiceImpl extends ServiceImpl<GoodsMapper, Goods> implements IGoodsService {

    private final GoodsMapper goodsMapper;
    // 注入缓存工具
    private final CacheClient cacheClient;

    // 商品缓存key前缀 + 缓存过期30分钟
    private static final String GOODS_CACHE_PREFIX = "goods:";
    private static final Long GOODS_CACHE_TTL = 30L;

    /** 底层DB查询方法，给缓存回调使用 */
    private Goods getDbGoods(Long id) {
        return super.getById(id);
    }

    /** 带缓存防护（穿透+雪崩）查询商品 */
    @Override
    public Goods getGoodsById(Long id) {
        return cacheClient.queryWithPassThrough(
                GOODS_CACHE_PREFIX,
                id,
                Goods.class,
                this::getDbGoods,
                GOODS_CACHE_TTL,
                TimeUnit.MINUTES
        );
    }

    @Override
    public Page<Goods> pageGoods(GoodsQueryDTO queryDTO) {
        Page<Goods> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        LambdaQueryWrapper<Goods> wrapper = new LambdaQueryWrapper<>();
        if (queryDTO.getShopId() != null) {
            wrapper.eq(Goods::getShopId, queryDTO.getShopId());
        }
        if (queryDTO.getCategoryId() != null) {
            wrapper.eq(Goods::getCategoryId, queryDTO.getCategoryId());
        }
        if (StringUtils.hasText(queryDTO.getGoodsName())) {
            wrapper.like(Goods::getGoodsName, queryDTO.getGoodsName());
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(Goods::getStatus, queryDTO.getStatus());
        }
        wrapper.orderByDesc(Goods::getCreateTime);
        return page(page, wrapper);
    }
}