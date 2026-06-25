package com.xiaolv.xladmingoods.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiaolv.xladmingoods.domain.dto.SeckillStockDTO;
import com.xiaolv.xladmingoods.domain.po.Goods;
import com.xiaolv.xladmingoods.mapper.GoodsMapper;
import com.xiaolv.xladmingoods.service.IGoodsService;
import com.xiaolv.xladmingoods.util.CacheClient;
import com.xiaolv.xlcommon.context.UserLoginContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class GoodsServiceImpl extends ServiceImpl<GoodsMapper, Goods> implements IGoodsService {

    private final GoodsMapper goodsMapper;
    private final CacheClient cacheClient;
    private final StringRedisTemplate redisTemplate;
    // 秒杀库存Redis Key前缀
    private static final String SECKILL_STOCK_KEY = "seckill:stock:";
    // 秒杀库存逻辑过期时长 1天（单位：秒）
    private static final Long SECKILL_EXPIRE_SECONDS = 86400L;
    // 商品普通缓存前缀
    private static final String GOODS_CACHE_KEY = "goods:";

    @Override
    public Boolean saveGoods(Goods goods) {
        // 1.入参非空校验
        if(goods == null || !StringUtils.hasText(goods.getGoodsName()) || goods.getStock() == null || goods.getStock() < 0){
            throw new RuntimeException("商品参数非法：名称不能为空、库存不能为负数");
        }
        // 2.商铺强制绑定，防止篡改shopId
        Long currentShopId = UserLoginContext.get().getCurrentShopId();
        goods.setShopId(currentShopId);
        return this.save(goods);
    }

    @Override
    public Boolean updateGoods(Goods goods) {
        // 1.入参校验
        if(goods == null || goods.getId() == null){
            throw new RuntimeException("商品ID不能为空");
        }
        if(StringUtils.hasText(goods.getGoodsName()) && goods.getGoodsName().length() > 100){
            throw new RuntimeException("商品名称长度不能超过100");
        }
        if(goods.getStock() != null && goods.getStock() < 0){
            throw new RuntimeException("库存不能为负数");
        }

        // 2.商铺越权校验：只能修改本店商品
        Long currentShopId = UserLoginContext.get().getCurrentShopId();
        Goods dbGoods = this.getById(goods.getId());
        if(dbGoods == null){
            throw new RuntimeException("商品不存在");
        }
        if(!currentShopId.equals(dbGoods.getShopId())){
            throw new RuntimeException("无权修改其他商铺商品");
        }
        // 强制shopId不变，防止篡改跨店铺
        goods.setShopId(currentShopId);

        boolean update = this.updateById(goods);
        // 更新商品同步清除普通商品缓存 + 秒杀库存缓存
        cacheClient.delete(GOODS_CACHE_KEY + goods.getId());
        clearSeckillCache(goods.getId());
        return update;
    }

    /** 秒杀库存预热：写入带逻辑过期的库存对象，物理永久缓存 */
    @Override
    public void initSeckillStock(Long goodsId) {
        // 1.参数校验
        if(goodsId == null){
            throw new RuntimeException("商品ID不能为空");
        }
        // 2.查询数据库商品
        Goods goods = this.getById(goodsId);
        if (goods == null) {
            throw new RuntimeException("商品不存在，无法初始化秒杀库存");
        }
        // 3.商铺越权校验：只能操作本店商品
        Long currentShopId = UserLoginContext.get().getCurrentShopId();
        if(!currentShopId.equals(goods.getShopId())){
            throw new RuntimeException("无权初始化其他商铺的秒杀库存");
        }
        // 4.库存合法性校验
        if(goods.getStock() == null || goods.getStock() <= 0){
            throw new RuntimeException("商品库存不足，无法开启秒杀预热");
        }

        // 封装逻辑过期实体
        SeckillStockDTO stockDTO = new SeckillStockDTO();
        stockDTO.setStock(goods.getStock());
        // 设置逻辑过期时间：当前时间 + 1天
        stockDTO.setExpireTime(System.currentTimeMillis() + SECKILL_EXPIRE_SECONDS * 1000);
        // 写入Redis，物理过期设30天（远大于逻辑过期，仅作兜底）
        cacheClient.set(SECKILL_STOCK_KEY + goodsId, stockDTO, 30L, TimeUnit.DAYS);
    }

    /** 清理秒杀库存缓存 */
    @Override
    public void clearSeckillCache(Long goodsId) {
        // 1.参数校验
        if(goodsId == null){
            throw new RuntimeException("商品ID不能为空");
        }
        // 2.商铺越权校验
        Long currentShopId = UserLoginContext.get().getCurrentShopId();
        Goods goods = this.getById(goodsId);
        if(goods == null){
            throw new RuntimeException("商品不存在");
        }
        if(!currentShopId.equals(goods.getShopId())){
            throw new RuntimeException("无权清理其他商铺的秒杀缓存");
        }

        String key = SECKILL_STOCK_KEY + goodsId;
        redisTemplate.delete(key);
    }
}