package com.xiaolv.xladmingoods.util;


import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisIdWorker {
    // 构造注入，Spring自动装配
    public RedisIdWorker(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }
    private static final long BEGIN_TIMESTAMP = 1704067200L;
    private static final int COUNT_BITS = 32;
    private final StringRedisTemplate stringRedisTemplate;

    public long nextId(String keyPrefix) {
        long nowSecond = System.currentTimeMillis() / 1000;
        long timestamp = nowSecond - BEGIN_TIMESTAMP;
        String date = java.time.LocalDate.now().toString();
        long serial = stringRedisTemplate.opsForValue().increment("id:" + keyPrefix + ":" + date);
        return timestamp << COUNT_BITS | serial;
    }
}
