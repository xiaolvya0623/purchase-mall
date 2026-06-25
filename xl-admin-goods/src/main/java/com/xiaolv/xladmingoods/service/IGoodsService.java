package com.xiaolv.xladmingoods.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiaolv.xladmingoods.domain.po.Goods;

public interface IGoodsService extends IService<Goods> {
    Boolean saveGoods(Goods goods);
    Boolean updateGoods(Goods goods);

    /** 秒杀库存预热，将商品库存同步至Redis */
    void initSeckillStock(Long goodsId);

    /** 清除该商品秒杀库存Redis缓存 */
    void clearSeckillCache(Long goodsId);
}