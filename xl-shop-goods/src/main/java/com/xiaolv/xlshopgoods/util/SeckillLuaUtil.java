package com.xiaolv.xlshopgoods.util;

import com.xiaolv.xlshopgoods.constant.RedisConst;
import com.xiaolv.xlshopgoods.constant.SeckillLuaScript;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Component
public class SeckillLuaUtil {
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 执行秒杀下单Lua
     * @param stockKey 库存HashKey
     * @param argsArr gid,uid,totalShard
     * @return 0成功 1重复 3无库存
     */
    public Long doSeckill(String stockKey, String[] argsArr) {
        List<String> keys = Collections.singletonList(stockKey);
        return stringRedisTemplate.execute(SeckillLuaScript.SECKILL_BUY_SCRIPT, keys, (Object[]) argsArr);
    }

    /**
     * 执行退款Lua
     */
    public Long refundSeckill(String stockKey, String[] argsArr) {
        List<String> keys = Collections.singletonList(stockKey);
        return stringRedisTemplate.execute(SeckillLuaScript.SECKILL_REFUND_SCRIPT, keys, (Object[]) argsArr);
    }

    /**
     * 初始化秒杀库存
     */
    public void initStock(String stockKey, Long stockNum) {
        stringRedisTemplate.opsForHash().put(stockKey, "stock", stockNum.toString());
    }

    /**
     * 清空活动所有分片Set（替换原Hash清理逻辑）
     */
    public void clearSeckillData(String gid, int totalShard) {
        String stockKey = "seckill:stock:" + gid;
        int innerMod = 511;
        // 遍历所有分片+所有槽位Set，批量删除
        for (int shardIdx = 0; shardIdx < totalShard; shardIdx++) {
            for (int slot = 0; slot < innerMod; slot++) {
                String setKey = "seckill:user:" + gid + ":" + shardIdx + ":" + slot;
                stringRedisTemplate.delete(setKey);
            }
        }
        stringRedisTemplate.delete(stockKey);
    }

    /**
     * 缓存秒杀活动信息到Redis
     */
    public void setSeckillActivity(Long goodsId, Long startTime, Long end) {
        String key = RedisConst.SECKILL_ACTIVITY_KEY + goodsId;
        stringRedisTemplate.opsForHash().put(key, "start", startTime.toString());
        stringRedisTemplate.opsForHash().put(key, "end", end.toString());
    }

    /**
     * 判断当前时间是否在秒杀活动区间内
     * @return true 活动有效；false 未开始/已结束
     */
    public boolean isActivityValid(Long goodsId) {
        String key = RedisConst.SECKILL_ACTIVITY_KEY + goodsId;
        Object startStr = stringRedisTemplate.opsForHash().get(key, "start");
        Object endStr = stringRedisTemplate.opsForHash().get(key, "end");
        if (startStr == null || endStr == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        long start = Long.parseLong(startStr.toString());
        long end = Long.parseLong(endStr.toString());
        return now >= start && now <= end;
    }

    /**
     * 删除活动缓存（下架/结束时调用）
     */
    public void deleteActivityCache(Long goodsId) {
        String key = RedisConst.SECKILL_ACTIVITY_KEY + goodsId;
        stringRedisTemplate.delete(key);
    }
}