package com.xiaolv.xlshopgoods.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xiaolv.xlshopgoods.domain.dto.GoodsQueryDTO;
import com.xiaolv.xlshopgoods.domain.po.Goods;

public interface IGoodsService extends IService<Goods> {
    /** 根据id查询商品（带缓存穿透/雪崩防护） */
    Goods getGoodsById(Long id);

    /** 分页查询商品列表 */
    Page<Goods> pageGoods(GoodsQueryDTO queryDTO);
}