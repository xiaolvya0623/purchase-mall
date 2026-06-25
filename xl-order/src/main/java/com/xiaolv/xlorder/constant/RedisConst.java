package com.xiaolv.xlorder.constant;

public class RedisConst {
    // 商品缓存前缀
    public static final String CACHE_GOODS = "cache:goods:";
    // 商品缓存过期 30分钟
    public static final Long GOODS_TTL = 30L;
    // 空缓存 2分钟
    public static final Long CACHE_NULL_TTL = 2L;

    // 秒杀商品可售库存
    public static final String SECKILL_STOCK_KEY = "seck:stock:";
    // 已抢购用户集合，实现一人一单
    public static final String SECKILL_USER = "seck:user:";
    // MQ消费分布式锁（商品+用户粒度）
    public static final String SECKILL_LOCK = "seck:lock:";
    public static final int TOTAL_SHARD = 50;
    public static final int INNER_MOD = 511;
    public static final int MAX_UID_PER_SLOT = 9;
    // 秒杀活动有效标识 key seckill:activity:{goodsId}
    public static final String SECKILL_ACTIVITY_KEY = "seckill:activity:";
    public static final String SECKILL_SOLDOUT_KEY = "seckill:soldout:";
}