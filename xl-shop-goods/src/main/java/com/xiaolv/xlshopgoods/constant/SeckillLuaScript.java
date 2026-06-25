package com.xiaolv.xlshopgoods.constant;

import org.springframework.data.redis.core.script.DefaultRedisScript;

public class SeckillLuaScript {
    // 下单Lua脚本对象
    public static final DefaultRedisScript<Long> SECKILL_BUY_SCRIPT;
    // 退款Lua脚本对象
    public static final DefaultRedisScript<Long> SECKILL_REFUND_SCRIPT;

    static {
        String buyLua = """
                local stockKey = KEYS[1]
                local gid = ARGV[1]
                local uid = ARGV[2]
                local totalShard = tonumber(ARGV[3])
                local innerMod = 511
                
                -- 1. 计算分片+槽位，生成独立Set Key
                local shardIdx = tonumber(uid) % totalShard
                local slot = tonumber(uid) % innerMod
                local setKey = "seckill:user:" .. gid .. ":" .. shardIdx .. ":" .. slot
                
                -- 2. Set查重，原生O(1)，无字符串遍历
                local exist = redis.call("SISMEMBER", setKey, uid)
                if exist == 1 then
                    return 1 -- 1=重复抢购
                end
                
                -- 3. 库存兜底校验
                local stockRaw = redis.call("HGET", stockKey, "stock")
                local stock = tonumber(stockRaw or 0)
                if stock <= 0 then
                    return 3 -- 3=库存不足
                end
                
                -- 4. 原子扣库存+写入Set
                redis.call("HINCRBY", stockKey, "stock", -1)
                redis.call("SADD", setKey, uid)
                
                return 0 -- 0=抢购成功
                """;

        String refundLua = """
                local stockKey = KEYS[1]
                local gid = ARGV[1]
                local uid = ARGV[2]
                local totalShard = tonumber(ARGV[3])
                local innerMod = 511
                
                -- 1. 计算对应Set Key
                local shardIdx = tonumber(uid) % totalShard
                local slot = tonumber(uid) % innerMod
                local setKey = "seckill:user:" .. gid .. ":" .. shardIdx .. ":" .. slot
                
                -- 2. 判断是否存在抢购记录
                local exist = redis.call("SISMEMBER", setKey, uid)
                if exist == 0 then
                    return 1 -- 1=无抢购记录，退款失败
                end
                
                -- 3. Set移除用户，库存回滚
                redis.call("SREM", setKey, uid)
                local stockRaw = redis.call("HGET", stockKey, "stock")
                local stock = tonumber(stockRaw or 0)
                if stock >= 0 then
                    redis.call("HINCRBY", stockKey, "stock", 1)
                end
                return 0 -- 0=退款成功
                """;

        // 初始化下单脚本
        SECKILL_BUY_SCRIPT = new DefaultRedisScript<>();
        SECKILL_BUY_SCRIPT.setScriptText(buyLua);
        SECKILL_BUY_SCRIPT.setResultType(Long.class);

        // 初始化退款脚本
        SECKILL_REFUND_SCRIPT = new DefaultRedisScript<>();
        SECKILL_REFUND_SCRIPT.setScriptText(refundLua);
        SECKILL_REFUND_SCRIPT.setResultType(Long.class);
    }
}