package com.xiaolv.xlshopgoods.service.impl;

import com.xiaolv.xlcommon.context.UserLoginContext;
import com.xiaolv.xlshopgoods.constant.RedisConst;
import com.xiaolv.xlshopgoods.domain.po.SeckillGoods;
import com.xiaolv.xlshopgoods.mapper.SeckillGoodsMapper;
import com.xiaolv.xlshopgoods.task.SeckillAsyncTask;
import com.xiaolv.xlshopgoods.util.SeckillLuaUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class SeckillService {
    @Resource
    private SeckillGoodsMapper seckillGoodsMapper;
    @Resource
    private SeckillLuaUtil seckillLuaUtil;
    @Resource
    private SeckillAsyncTask seckillAsyncTask;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    public Long seckillBuy(Long goodsId, Long userId) {
        if (goodsId == null || userId == null) {
            return 5L;
        }
        String stockKey = RedisConst.SECKILL_STOCK_KEY + goodsId;
        Long luaCode = seckillLuaUtil.doSeckill(stockKey, goodsId, userId);
        if (luaCode != 0) {
            return luaCode;
        }
        if (!seckillAsyncTask.canSend()) {
            log.warn("MQ发送通道饱和，取消当前订单以保护服务 goodsId={},userId={}", goodsId, userId);
            seckillLuaUtil.refundSeckill(stockKey, goodsId, userId);
            return 6L;
        }
        String msgId = UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> msgMap = Map.of("userId", userId, "goodsId", goodsId);
        seckillAsyncTask.submitSendSeckillMsg(msgMap, msgId, goodsId, userId);
        return 0L;
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean seckillRefund(Long goodsId, Long userId) {
        if (goodsId == null || userId == null) {
            return false;
        }
        UserLoginContext loginCtx = UserLoginContext.get();
        if (loginCtx == null || !loginCtx.isAdmin()) {
            return false;
        }
        Long currentShopId = loginCtx.getCurrentShopId();
        SeckillGoods seckillGoods = seckillGoodsMapper.selectById(goodsId);
        if (seckillGoods == null) {
            return false;
        }
        if (!currentShopId.equals(seckillGoods.getShopId())) {
            return false;
        }
        String refundIdempotentKey = "seckill:refund:idempotent:" + goodsId + ":" + userId;
        Boolean exist = stringRedisTemplate.hasKey(refundIdempotentKey);
        if (exist) {
            return true;
        }
        String stockKey = RedisConst.SECKILL_STOCK_KEY + goodsId;
        Long luaCode = seckillLuaUtil.refundSeckill(stockKey, goodsId, userId);
        if (luaCode != 0) {
            return false;
        }
        seckillGoods = seckillGoodsMapper.selectById(goodsId);
        seckillGoods.setStockCount(seckillGoods.getStockCount() + 1);
        seckillGoodsMapper.updateById(seckillGoods);
        stringRedisTemplate.opsForValue().set(refundIdempotentKey, "1");
        return true;
    }
}
