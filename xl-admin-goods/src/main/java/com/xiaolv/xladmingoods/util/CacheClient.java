package com.xiaolv.xladmingoods.util;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaolv.xladmingoods.domain.dto.SeckillStockDTO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Component
public class CacheClient {
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper mapper;
    // 空值缓存2分钟，解决缓存穿透
    private static final Long CACHE_NULL_TTL = 2L;
    // 随机30秒偏移，防止缓存雪崩
    private static final Long RANDOM_TTL = 30L;

    // 构造注入：Spring自动注入StringRedisTemplate
    public CacheClient(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.mapper = new ObjectMapper();
    }

    // 写入缓存，带随机过期防雪崩
    public void set(String key, Object value, Long time, TimeUnit unit) {
        try {
            String json = mapper.writeValueAsString(value);
            // 基础秒数 + 随机偏移
            long ttl = unit.toSeconds(time) + (long) (Math.random() * RANDOM_TTL);
            stringRedisTemplate.opsForValue().set(key, json, ttl, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new RuntimeException("缓存序列化失败", e);
        }
    }

    // 查询缓存，解决缓存穿透
    public <R, ID> R queryWithPassThrough(
            String keyPrefix, ID id, Class<R> type, Function<ID, R> dbQuery, Long time, TimeUnit unit
    ) {
        String key = keyPrefix + id;
        String json = stringRedisTemplate.opsForValue().get(key);
        // 缓存命中，直接返回
        if (StrUtil.isNotBlank(json)) {
            try {
                return mapper.readValue(json, type);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        // 命中空字符串，代表数据库无数据，直接返回null
        if (json != null) {
            return null;
        }
        // 查询数据库
        R data = dbQuery.apply(id);
        if (data == null) {
            // 缓存空值，避免穿透
            this.set(key, "", CACHE_NULL_TTL, TimeUnit.MINUTES);
            return null;
        }
        // 写入缓存
        this.set(key, data, time, unit);
        return data;
    }

    /**
     * 逻辑过期方案查询，解决热点商品缓存击穿
     * @param keyPrefix 缓存前缀
     * @param id 商品ID
     * @param type 返回实体类型
     * @param dbQuery 数据库查询回调
     * @param expireSeconds 逻辑过期时长（秒）
     * @return 库存数据
     */
    public <R, ID> R queryWithLogicalExpire(
            String keyPrefix, ID id, Class<R> type, Function<ID, R> dbQuery, Long expireSeconds
    ) {
        String key = keyPrefix + id;
        String json = stringRedisTemplate.opsForValue().get(key);
        // 缓存不存在，直接返回null（秒杀预热会提前写入，正常不会走到这里）
        if (StrUtil.isBlank(json)) {
            return null;
        }
        // 反序列化库存对象
        R data;
        try {
            data = mapper.readValue(json, type);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
        // 获取逻辑过期时间
        Long expireTime = ((SeckillStockDTO) data).getExpireTime();
        long now = System.currentTimeMillis();
        // 缓存未过期，直接返回
        if (expireTime > now) {
            return data;
        }
        // ========== 缓存已过期，异步更新缓存 ==========
        // 使用互斥锁保证只有一个线程去更新DB+缓存
        String lockKey = "lock:" + key;
        Boolean lock = stringRedisTemplate.opsForValue().setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS);
        if (Boolean.TRUE.equals(lock)) {
            // 异步线程更新，不阻塞当前用户请求
            new Thread(() -> {
                try {
                    // 1. 查询最新数据库库存
                    R newData = dbQuery.apply(id);
                    // 2. 设置新逻辑过期时间
                    long newExpire = System.currentTimeMillis() + expireSeconds * 1000;
                    ((SeckillStockDTO) newData).setExpireTime(newExpire);
                    // 3. 写入Redis，物理永久不过期，靠逻辑字段控制失效
                    set(key, newData, 30L, TimeUnit.DAYS);
                } finally {
                    // 释放锁
                    stringRedisTemplate.delete(lockKey);
                }
            }).start();
        }
        // 过期也直接返回旧库存，保证高并发不打穿DB
        return data;
    }

    // 删除缓存（更新/删除数据后调用，保证缓存一致性）
    public void delete(String key) {
        stringRedisTemplate.delete(key);
    }
}