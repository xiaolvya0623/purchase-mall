package com.xiaolv.xlshopgoods.util;

import com.xiaolv.xlshopgoods.constant.RedisConst;
import com.xiaolv.xlshopgoods.constant.SeckillLuaScript;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.Collections;
import java.util.List;

@Component
@Slf4j
public class SeckillLuaUtil {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    @Qualifier("redis2StringRedisTemplate")
    private StringRedisTemplate redis2Template;

    public StringRedisTemplate getRedis1Template() {
        return stringRedisTemplate;
    }

    public StringRedisTemplate getRedis2Template() {
        return redis2Template;
    }

    public Long doSeckill(String stockKey, long gid, long uid) {
        int isRedis2 = SeckillLuaScript.isRedis2Shard(uid) ? 1 : 0;
        String[] args = new String[] {
                String.valueOf(gid), String.valueOf(uid),
                String.valueOf(RedisConst.TOTAL_SHARD), String.valueOf(isRedis2)
        };
        List<String> keys = Collections.singletonList(stockKey);
        Long code = stringRedisTemplate.execute(SeckillLuaScript.SECKILL_BUY_LUA_REDIS1, keys, (Object[]) args);
        if (code == null) {
            return 5L;
        }
        if (code != 11L) {
            return code;
        }
        // Redis#2 分片：库存已扣，现在在 Redis#2 做 Set
        String[] args2 = new String[] {
                String.valueOf(gid), String.valueOf(uid), String.valueOf(RedisConst.TOTAL_SHARD), "0"
        };
        Long r2 = redis2Template.execute(SeckillLuaScript.SECKILL_BUY_LUA_REDIS2,
                Collections.emptyList(), (Object[]) args2);
        if (r2 != null && r2 == 1L) {
            // Redis#2 发现重复 —— 补偿：Redis#1 库存加回去
            log.warn("Redis#2 发现重复 uid={} gid={}，回滚 Redis#1 库存", uid, gid);
            stringRedisTemplate.opsForHash().increment(stockKey, "stock", 1L);
            return 1L;
        }
        return 0L;
    }

    public Long refundSeckill(String stockKey, long gid, long uid) {
        int isRedis2 = SeckillLuaScript.isRedis2Shard(uid) ? 1 : 0;
        String[] args = new String[] {
                String.valueOf(gid), String.valueOf(uid),
                String.valueOf(RedisConst.TOTAL_SHARD), String.valueOf(isRedis2)
        };
        List<String> keys = Collections.singletonList(stockKey);
        Long code = stringRedisTemplate.execute(SeckillLuaScript.SECKILL_REFUND_LUA_REDIS1, keys, (Object[]) args);
        if (code == null) {
            return 5L;
        }
        if (code != 11L) {
            return code;
        }
        // Redis#2 分片：库存已+1，再到 Redis#2 SREM
        String[] args2 = new String[] {
                String.valueOf(gid), String.valueOf(uid), String.valueOf(RedisConst.TOTAL_SHARD), "0"
        };
        Long r2 = redis2Template.execute(SeckillLuaScript.SECKILL_REFUND_LUA_REDIS2,
                Collections.emptyList(), (Object[]) args2);
        if (r2 == null || r2 != 0L) {
            log.warn("Redis#2 退款 SREM 失败 uid={} gid={} r2={}", uid, gid, r2);
            // Redis#1 库存补回来（SREM 失败说明从未抢到，不该加库存）
            stringRedisTemplate.opsForHash().increment(stockKey, "stock", -1L);
            return 1L;
        }
        return 0L;
    }

    public void initStock(String stockKey, Long stockNum) {
        stringRedisTemplate.opsForHash().put(stockKey, "stock", stockNum.toString());
    }

    public void clearSeckillData(long gid, int totalShard) {
        int innerMod = 511;
        for (int shardIdx = 0; shardIdx < totalShard; shardIdx++) {
            for (int slot = 0; slot < innerMod; slot++) {
                String setKey = "seckill:user:" + gid + ":" + shardIdx + ":" + slot;
                if ((shardIdx & 1) == 0) {
                    stringRedisTemplate.delete(setKey);
                } else {
                    redis2Template.delete(setKey);
                }
            }
        }
        stringRedisTemplate.delete("seckill:stock:" + gid);
    }

    public void setSeckillActivity(Long goodsId, Long startTime, Long end) {
        String key = RedisConst.SECKILL_ACTIVITY_KEY + goodsId;
        stringRedisTemplate.opsForHash().put(key, "start", startTime.toString());
        stringRedisTemplate.opsForHash().put(key, "end", end.toString());
    }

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

    public void deleteActivityCache(Long goodsId) {
        stringRedisTemplate.delete(RedisConst.SECKILL_ACTIVITY_KEY + goodsId);
    }

    public boolean userAlreadyPurchased(long gid, long uid) {
        int shardIdx = (int) (uid % RedisConst.TOTAL_SHARD);
        int slot = (int) (uid % RedisConst.INNER_MOD);
        String setKey = "seckill:user:" + gid + ":" + shardIdx + ":" + slot;
        boolean onRedis2 = SeckillLuaScript.isRedis2Shard(uid);
        if (onRedis2) {
            Boolean b = redis2Template.opsForSet().isMember(setKey, String.valueOf(uid));
            return Boolean.TRUE.equals(b);
        }
        Boolean b = stringRedisTemplate.opsForSet().isMember(setKey, String.valueOf(uid));
        return Boolean.TRUE.equals(b);
    }
}
