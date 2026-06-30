package com.xiaolv.xlshopgoods.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xlcommon.feign.SeckillFeignClient;
import com.xiaolv.xlshopgoods.domain.po.Goods;
import com.xiaolv.xlshopgoods.domain.po.SeckillGoods;
import com.xiaolv.xlshopgoods.mapper.GoodsMapper;
import com.xiaolv.xlshopgoods.mapper.SeckillGoodsMapper;
import com.xiaolv.xlshopgoods.service.impl.SeckillService;
import com.xiaolv.xlshopgoods.constant.RedisConst;
import com.xiaolv.xlshopgoods.task.SeckillAsyncTask;
import com.xiaolv.xlshopgoods.util.SeckillLuaUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/seckill")
@Slf4j
public class SeckillController implements SeckillFeignClient {

    private static final String CACHE_KEY_LIST = "seckill:cache:list";
    private static final String CACHE_KEY_DETAIL = "seckill:cache:detail:";
    private static final long LIST_CACHE_TTL_SECONDS = 5;
    private static final long DETAIL_CACHE_TTL_SECONDS = 5;
    private static final long RESULT_CACHE_TTL_SECONDS = 30;

    private final Map<String, LocalCacheEntry> localCache = new ConcurrentHashMap<>();
    private static final long LOCAL_CACHE_TTL_MS = 3000;

    private Object localGet(String key) {
        LocalCacheEntry e = localCache.get(key);
        if (e == null)
            return null;
        if (System.currentTimeMillis() - e.ts > LOCAL_CACHE_TTL_MS) {
            localCache.remove(key, e);
            return null;
        }
        return e.val;
    }

    private void localPut(String key, Object val) {
        localCache.put(key, new LocalCacheEntry(val, System.currentTimeMillis()));
    }

    private void localInvalidateAll() {
        localCache.clear();
    }

    private static class LocalCacheEntry {
        final Object val;
        final long ts;

        LocalCacheEntry(Object val, long ts) {
            this.val = val;
            this.ts = ts;
        }
    }

    @Resource
    private SeckillService seckillService;

    @Resource
    private SeckillGoodsMapper seckillGoodsMapper;

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private SeckillLuaUtil seckillLuaUtil;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    @Qualifier("redis2StringRedisTemplate")
    private StringRedisTemplate redis2Template;

    @Resource
    private ObjectMapper objectMapper;

    @PostMapping("/init-stock")
    public Result initStock(@RequestParam Long goodsId, @RequestParam Long stockNum) {
        String stockKey = RedisConst.SECKILL_STOCK_KEY + goodsId;
        seckillLuaUtil.initStock(stockKey, stockNum);
        seckillLuaUtil.clearSeckillData(goodsId, RedisConst.TOTAL_SHARD);
        localInvalidateAll();
        stringRedisTemplate.delete(CACHE_KEY_LIST);
        stringRedisTemplate.delete(CACHE_KEY_DETAIL + goodsId);
        return Result.ok("Redis 库存初始化完成 goodsId=" + goodsId + " stock=" + stockNum);
    }

    @GetMapping("/stock-status")
    public Result stockStatus(@RequestParam Long goodsId) {
        String stockKey = RedisConst.SECKILL_STOCK_KEY + goodsId;
        Object stockObj = seckillLuaUtil.getRedis1Template().opsForHash().get(stockKey, "stock");
        Map<String, Object> m = new HashMap<>();
        m.put("goodsId", goodsId);
        m.put("stockKey", stockKey);
        m.put("redis1_stock", stockObj != null ? stockObj.toString() : null);
        m.put("inflight_mq", SeckillAsyncTask.getInflight());
        return Result.ok(m);
    }

    @GetMapping("/list")
    public Result seckillList() {
        Object localHit = localGet(CACHE_KEY_LIST);
        if (localHit != null)
            return Result.ok(localHit);

        String redisList = stringRedisTemplate.opsForValue().get(CACHE_KEY_LIST);
        if (redisList != null) {
            try {
                List<Map<String, Object>> list = objectMapper.readValue(redisList, new TypeReference<>() {
                });
                localPut(CACHE_KEY_LIST, list);
                return Result.ok(list);
            } catch (Exception ignored) {
            }
        }
        List<Map<String, Object>> merged = doSeckillListQuery();
        try {
            String json = objectMapper.writeValueAsString(merged);
            stringRedisTemplate.opsForValue().set(CACHE_KEY_LIST, json, LIST_CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception ignored) {
        }
        localPut(CACHE_KEY_LIST, merged);
        return Result.ok(merged);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> doSeckillListQuery() {
        LocalDateTime now = LocalDateTime.now();
        List<SeckillGoods> seckillList = seckillGoodsMapper.selectList(
                new QueryWrapper<SeckillGoods>()
                        .eq("status", 1)
                        .le("start_time", now)
                        .ge("end_time", now));
        if (seckillList.isEmpty())
            return List.of();
        List<Long> goodsIds = seckillList.stream().map(SeckillGoods::getGoodsId).collect(Collectors.toList());
        List<Goods> goodsList = goodsMapper.selectBatchIds(goodsIds);
        Map<Long, Goods> goodsMap = goodsList.stream().collect(Collectors.toMap(Goods::getId, g -> g, (a, b) -> a));
        return seckillList.stream().map(s -> {
            Map<String, Object> m = new HashMap<>();
            m.put("seckillId", s.getId());
            m.put("goodsId", s.getGoodsId());
            m.put("stockCount", s.getStockCount());
            m.put("totalStock", s.getTotalStock());
            m.put("seckillPrice", s.getSeckillPrice());
            m.put("startTime", s.getStartTime());
            m.put("endTime", s.getEndTime());
            Goods g = goodsMap.get(s.getGoodsId());
            if (g != null) {
                m.put("goodsName", g.getGoodsName());
                m.put("goodsImg", g.getGoodsImg());
                m.put("originalPrice", g.getPrice());
                m.put("shopId", g.getShopId());
                m.put("categoryId", g.getCategoryId());
            }
            return m;
        }).collect(Collectors.toList());
    }

    @GetMapping("/detail/{goodsId}")
    public Result seckillDetail(@PathVariable Long goodsId) {
        String key = CACHE_KEY_DETAIL + goodsId;
        Object localHit = localGet(key);
        if (localHit != null)
            return Result.ok(localHit);

        String redisDetail = stringRedisTemplate.opsForValue().get(key);
        if (redisDetail != null) {
            try {
                Map<String, Object> m = objectMapper.readValue(redisDetail, new TypeReference<>() {
                });
                localPut(key, m);
                return Result.ok(m);
            } catch (Exception ignored) {
            }
        }

        Map<String, Object> m = doSeckillDetail(goodsId);
        try {
            String json = objectMapper.writeValueAsString(m);
            stringRedisTemplate.opsForValue().set(key, json, DETAIL_CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception ignored) {
        }
        localPut(key, m);
        return Result.ok(m);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> doSeckillDetail(Long goodsId) {
        SeckillGoods seckill = seckillGoodsMapper
                .selectOne(new QueryWrapper<SeckillGoods>().eq("goods_id", goodsId).eq("status", 1));
        if (seckill == null) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("goodsId", goodsId);
            empty.put("available", false);
            return empty;
        }
        Goods g = goodsMapper.selectById(goodsId);
        Map<String, Object> m = new HashMap<>();
        m.put("seckillId", seckill.getId());
        m.put("goodsId", seckill.getGoodsId());
        m.put("stockCount", seckill.getStockCount());
        m.put("totalStock", seckill.getTotalStock());
        m.put("seckillPrice", seckill.getSeckillPrice());
        m.put("startTime", seckill.getStartTime());
        m.put("endTime", seckill.getEndTime());
        m.put("available", true);
        if (g != null) {
            m.put("goodsName", g.getGoodsName());
            m.put("goodsImg", g.getGoodsImg());
            m.put("originalPrice", g.getPrice());
            m.put("shopId", g.getShopId());
            m.put("categoryId", g.getCategoryId());
            m.put("detail", g.getDetail());
        }
        return m;
    }

    private String resolveResultStatus(Long goodsId, Long userId) {
        boolean purchased = seckillLuaUtil.userAlreadyPurchased(goodsId, userId);
        return purchased ? "SUCCESS" : "PENDING";
    }

    @GetMapping("/result")
    public Result seckillResult(@RequestParam Long goodsId,
            @RequestParam(value = "userId", required = false) Long userId,
            @RequestHeader(value = "mock-user-id", required = false) Long mockUserId) {
        Long finalUserId = userId != null ? userId : mockUserId;
        if (finalUserId == null)
            return Result.fail("用户ID不能为空");

        String cacheKey = "seckill:result:" + goodsId + ":" + finalUserId;
        String cached = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return Result.ok(Map.of("goodsId", goodsId, "userId", finalUserId,
                    "result", cached, "cached", true));
        }
        String status = resolveResultStatus(goodsId, finalUserId);
        stringRedisTemplate.opsForValue().set(cacheKey, status, RESULT_CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        return Result.ok(Map.of("goodsId", goodsId, "userId", finalUserId,
                "result", status, "cached", false));
    }

    @PostMapping("/buy")
    public Result seckillBuy(@RequestParam Long goodsId,
            @RequestParam(value = "userId", required = false) Long userId,
            @RequestHeader(value = "mock-user-id", required = false) Long mockUserId) {
        Long finalUserId = userId != null ? userId : mockUserId;
        if (finalUserId == null)
            return Result.fail("用户ID不能为空");

        Long code = seckillService.seckillBuy(goodsId, finalUserId);
        Map<String, Object> payload = new HashMap<>();
        payload.put("goodsId", goodsId);
        payload.put("userId", finalUserId);
        payload.put("code", code.intValue());
        switch (code.intValue()) {
            case 0 -> {
                payload.put("result", "SUCCESS");
                payload.put("queued", true);
                payload.put("msg", "秒杀成功，订单正在生成中");
            }
            case 1 -> {
                String real = resolveResultStatus(goodsId, finalUserId);
                payload.put("result", real);
                payload.put("queued", "SUCCESS".equals(real));
                payload.put("msg", "SUCCESS".equals(real) ? "您已抢购过，订单处理中" : "重复请求，未抢到");
            }
            case 2 -> {
                payload.put("result", "QUEUE_FULL");
                payload.put("queued", false);
                payload.put("msg", "当前抢购分组人数已满，请稍后重试");
            }
            case 3 -> {
                payload.put("result", "SOLD_OUT");
                payload.put("queued", false);
                payload.put("msg", "商品库存不足");
            }
            case 4 -> {
                payload.put("result", "MQ_FAIL");
                payload.put("queued", false);
                payload.put("msg", "下单消息发送失败，请重试");
            }
            case 5 -> {
                payload.put("result", "BAD_REQUEST");
                payload.put("queued", false);
                payload.put("msg", "请求参数非法");
            }
            case 6 -> {
                payload.put("result", "FLOW_LIMIT");
                payload.put("queued", false);
                payload.put("msg", "当前排队人数过多，请稍后再试");
            }
            default -> {
                payload.put("result", "FAIL");
                payload.put("queued", false);
                payload.put("msg", "抢购失败");
            }
        }
        return Result.ok(payload);
    }

    @Override
    public Result seckillRefund(Long goodsId, Long userId) {
        boolean success = seckillService.seckillRefund(goodsId, userId);
        localInvalidateAll();
        stringRedisTemplate.delete(CACHE_KEY_DETAIL + goodsId);
        stringRedisTemplate.delete(CACHE_KEY_LIST);
        return Result.ok(success);
    }
}
