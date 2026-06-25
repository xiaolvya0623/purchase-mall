package com.xiaolv.xladmingoods.util;

import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class SimpleRedisLock {
    private final StringRedisTemplate redisTemplate;
    private final String lockName;
    private static final String ID_PREFIX = UUID.randomUUID() + "-";

    public SimpleRedisLock(String lockName, StringRedisTemplate redisTemplate) {
        this.lockName = lockName;
        this.redisTemplate = redisTemplate;
    }

    // 获取锁
    public boolean tryLock(long timeoutSec) {
        String threadId = ID_PREFIX + Thread.currentThread().getId();
        return Boolean.TRUE.equals(redisTemplate.opsForValue()
                .setIfAbsent(lockName, threadId, timeoutSec, TimeUnit.SECONDS));
    }

    // 释放锁 Lua脚本防误删
    public void unlock() {
        String script = """
                if redis.call('get', KEYS[1]) == ARGV[1] then
                    return redis.call('del', KEYS[1])
                end
                return 0
                """;
        redisTemplate.execute(
                new org.springframework.data.redis.core.script.DefaultRedisScript<>(script, Long.class),
                java.util.Collections.singletonList(lockName),
                ID_PREFIX + Thread.currentThread().getId()
        );
    }
}