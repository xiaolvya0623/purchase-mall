package com.xiaolv.xlshopgoods.constant;

import org.springframework.data.redis.core.script.DefaultRedisScript;

public class SeckillLuaScript {

    public static final int RET_OK = 0;
    public static final int RET_DUP = 1;
    public static final int RET_SLOT_FULL = 2;
    public static final int RET_NO_STOCK = 3;
    public static final int RET_REDIS2_DO = 11;
    public static final int RET_REFUND_NO_RECORD = 1;
    public static final int RET_REFUND_OK = 0;

    public static final DefaultRedisScript<Long> SECKILL_BUY_LUA_REDIS1;
    public static final DefaultRedisScript<Long> SECKILL_BUY_LUA_REDIS2;
    public static final DefaultRedisScript<Long> SECKILL_REFUND_LUA_REDIS1;
    public static final DefaultRedisScript<Long> SECKILL_REFUND_LUA_REDIS2;

    static {
        String buyRedis1 = """
                local stockKey = KEYS[1]
                local gid = ARGV[1]
                local uid = ARGV[2]
                local totalShard = tonumber(ARGV[3])
                local isRedis2Shard = tonumber(ARGV[4]) == 1
                local innerMod = 511
                local shardIdx = tonumber(uid) % totalShard
                local slot = tonumber(uid) % innerMod
                local setKey = "seckill:user:" .. gid .. ":" .. shardIdx .. ":" .. slot
                local newStock = redis.call("HINCRBY", stockKey, "stock", -1)
                if newStock < 0 then
                    redis.call("HINCRBY", stockKey, "stock", 1)
                    return 3
                end
                if isRedis2Shard then
                    return 11
                end
                local exist = redis.call("SISMEMBER", setKey, uid)
                if exist == 1 then
                    redis.call("HINCRBY", stockKey, "stock", 1)
                    return 1
                end
                redis.call("SADD", setKey, uid)
                return 0
                """;

        String buyRedis2 = """
                local gid = ARGV[1]
                local uid = ARGV[2]
                local totalShard = tonumber(ARGV[3])
                local innerMod = 511
                local shardIdx = tonumber(uid) % totalShard
                local slot = tonumber(uid) % innerMod
                local setKey = "seckill:user:" .. gid .. ":" .. shardIdx .. ":" .. slot
                local exist = redis.call("SISMEMBER", setKey, uid)
                if exist == 1 then
                    return 1
                end
                redis.call("SADD", setKey, uid)
                return 0
                """;

        String refundRedis1 = """
                local stockKey = KEYS[1]
                local gid = ARGV[1]
                local uid = ARGV[2]
                local totalShard = tonumber(ARGV[3])
                local isRedis2Shard = tonumber(ARGV[4]) == 1
                local innerMod = 511
                local shardIdx = tonumber(uid) % totalShard
                local slot = tonumber(uid) % innerMod
                local setKey = "seckill:user:" .. gid .. ":" .. shardIdx .. ":" .. slot
                if isRedis2Shard then
                    redis.call("HINCRBY", stockKey, "stock", 1)
                    return 11
                end
                local exist = redis.call("SISMEMBER", setKey, uid)
                if exist == 0 then
                    return 1
                end
                redis.call("SREM", setKey, uid)
                redis.call("HINCRBY", stockKey, "stock", 1)
                return 0
                """;

        String refundRedis2 = """
                local gid = ARGV[1]
                local uid = ARGV[2]
                local totalShard = tonumber(ARGV[3])
                local innerMod = 511
                local shardIdx = tonumber(uid) % totalShard
                local slot = tonumber(uid) % innerMod
                local setKey = "seckill:user:" .. gid .. ":" .. shardIdx .. ":" .. slot
                local exist = redis.call("SISMEMBER", setKey, uid)
                if exist == 0 then
                    return 1
                end
                redis.call("SREM", setKey, uid)
                return 0
                """;

        SECKILL_BUY_LUA_REDIS1 = new DefaultRedisScript<>();
        SECKILL_BUY_LUA_REDIS1.setScriptText(buyRedis1);
        SECKILL_BUY_LUA_REDIS1.setResultType(Long.class);

        SECKILL_BUY_LUA_REDIS2 = new DefaultRedisScript<>();
        SECKILL_BUY_LUA_REDIS2.setScriptText(buyRedis2);
        SECKILL_BUY_LUA_REDIS2.setResultType(Long.class);

        SECKILL_REFUND_LUA_REDIS1 = new DefaultRedisScript<>();
        SECKILL_REFUND_LUA_REDIS1.setScriptText(refundRedis1);
        SECKILL_REFUND_LUA_REDIS1.setResultType(Long.class);

        SECKILL_REFUND_LUA_REDIS2 = new DefaultRedisScript<>();
        SECKILL_REFUND_LUA_REDIS2.setScriptText(refundRedis2);
        SECKILL_REFUND_LUA_REDIS2.setResultType(Long.class);
    }

    public static int shardForUid(long uid, int totalShard) {
        return (int) (uid % totalShard);
    }

    public static boolean isRedis2Shard(long uid) {
        return (uid & 1L) == 1L;
    }
}
