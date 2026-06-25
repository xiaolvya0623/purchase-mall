package com.xiaolv.xlshopgoods.service.impl;

import com.xiaolv.xlcommon.context.UserLoginContext;
import com.xiaolv.xlshopgoods.constant.RedisConst;
import com.xiaolv.xlshopgoods.domain.po.SeckillGoods;
import com.xiaolv.xlshopgoods.mapper.SeckillGoodsMapper;
import com.xiaolv.xlshopgoods.task.SeckillAsyncTask;
import com.xiaolv.xlshopgoods.util.SeckillLuaUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import jakarta.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class SeckillService {
    @Resource
    private SeckillGoodsMapper seckillGoodsMapper;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private SeckillLuaUtil seckillLuaUtil;
    @Resource
    private RabbitTemplate rabbitTemplate;
    @Resource
    private SeckillAsyncTask seckillAsyncTask;



    /**
     * 初始化RabbitTemplate 投递确认回调、路由失败回调
     */
    @PostConstruct
    public void initRabbitCallback() {
        // 1. 交换机投递确认回调
        rabbitTemplate.setConfirmCallback((correlationData, ack, cause) -> {
            if (correlationData == null) {
                return;
            }
            String msgId = correlationData.getId();
            String rollbackKey = RedisConst.ROLLBACK_STOCK_CACHE + msgId;
            if (!ack) {
                // 消息投递交换机失败，回滚Redis预扣库存
                String val = stringRedisTemplate.opsForValue().get(rollbackKey);
                if (val != null) {
                    String[] arr = val.split(",");
                    Long goodsId = Long.valueOf(arr[0]);
                    Long userId = Long.valueOf(arr[1]);
                    String stockKey = RedisConst.SECKILL_STOCK_KEY + goodsId;
                    List<String> argsList = List.of(goodsId.toString(), userId.toString(), String.valueOf(RedisConst.TOTAL_SHARD));
                    seckillLuaUtil.refundSeckill(stockKey, argsList.toArray(new String[0]));
                    log.error("消息投递交换机失败，回滚库存 msgId={},goodsId={},userId={},原因={}",
                            msgId, goodsId, userId, cause);
                }
                // 失败直接删除回滚标记
                stringRedisTemplate.delete(rollbackKey);
            } else {
                // 投递交换机成功，不删除回滚缓存，交给消费者消费成功/幂等拦截后清理
                log.info("秒杀消息投递确认成功 msgId={}，保留库存回滚标记等待消费确认", msgId);
            }
        });

        // 2. 消息路由失败回调（交换机存在，但找不到匹配队列）
        rabbitTemplate.setReturnsCallback(returned -> {
            Message msg = returned.getMessage();
            String msgId = msg.getMessageProperties().getCorrelationId();
            String rollbackKey = RedisConst.ROLLBACK_STOCK_CACHE + msgId;
            String val = stringRedisTemplate.opsForValue().get(rollbackKey);
            if (val != null) {
                String[] arr = val.split(",");
                Long goodsId = Long.valueOf(arr[0]);
                Long userId = Long.valueOf(arr[1]);
                String stockKey = RedisConst.SECKILL_STOCK_KEY + goodsId;
                List<String> argsList = List.of(goodsId.toString(), userId.toString(), String.valueOf(RedisConst.TOTAL_SHARD));
                seckillLuaUtil.refundSeckill(stockKey, argsList.toArray(new String[0]));
                log.error("消息路由队列失败，回滚库存 msgId={},replyCode={},replyText={}",
                        msgId, returned.getReplyCode(), returned.getReplyText());
            }
            // 路由失败直接删除回滚标记
            stringRedisTemplate.delete(rollbackKey);
        });
    }

    /**
     * 秒杀抢购核心入口
     * @param goodsId 秒杀商品ID
     * @param userId 抢购用户ID
     * @return 状态码 0成功 1重复抢购 2槽位已满 3库存不足 4发送MQ异常 5参数非法
     */
    public Long seckillBuy(Long goodsId, Long userId) {
        // 1. 参数校验
        if (goodsId == null || userId == null) {
            log.warn("秒杀参数为空 goodsId={},userId={}", goodsId, userId);
            return 5L;
        }
        String stockKey = RedisConst.SECKILL_STOCK_KEY + goodsId;
        List<String> argsList = List.of(goodsId.toString(), userId.toString(), String.valueOf(RedisConst.TOTAL_SHARD));
        // 2. Redis Lua预扣库存 + 一人一单拦截
        Long luaCode = seckillLuaUtil.doSeckill(stockKey, argsList.toArray(new String[0]));
        // luaCode:1重复抢购 2分片槽位已满 3库存不足
        if (luaCode != 0) {
            return luaCode;
        }

        // 3. 生成全局唯一消息ID，绑定库存回滚缓存
        String msgId = UUID.randomUUID().toString().replace("-", "");
        CorrelationData correlationData = new CorrelationData(msgId);
        // 存入Redis：key=回滚标记，value=goodsId,userId
        stringRedisTemplate.opsForValue().set(RedisConst.ROLLBACK_STOCK_CACHE + msgId, goodsId + "," + userId);
        // 4. 交给异步线程池发送，主线程直接返回，不等待任何MQ回执
        Map<String, Object> msgMap = Map.of("userId", userId, "goodsId", goodsId);
        seckillAsyncTask.sendSeckillMsg(msgMap, msgId);

        // 直接返回抢购成功，前端不用等待网络IO
        return 0L;
    }

    /**
     * 手动退款：Redis恢复一人一单标记、恢复DB库存
     */

    @Transactional(rollbackFor = Exception.class)
    public boolean seckillRefund(Long goodsId, Long userId) {
        // 1. 参数非空校验
        if (goodsId == null || userId == null) {
            log.warn("退款参数为空 goodsId={},userId={}", goodsId, userId);
            return false;
        }

        // 2. 商铺越权校验
        UserLoginContext loginCtx = UserLoginContext.get();
        if (loginCtx == null || !loginCtx.isAdmin()) {
            log.error("无管理员登录上下文，禁止执行退款库存回滚 goodsId={},userId={}", goodsId, userId);
            return false;
        }
        Long currentShopId = loginCtx.getCurrentShopId();

        // 3. 校验商品归属本店
        SeckillGoods seckillGoods = seckillGoodsMapper.selectById(goodsId);
        if (seckillGoods == null) {
            log.error("退款失败：秒杀商品不存在 goodsId={}", goodsId);
            return false;
        }
        if (!currentShopId.equals(seckillGoods.getShopId())) {
            log.error("越权退款拦截：当前商铺{} 商品归属商铺{} goodsId={}",
                    currentShopId, seckillGoods.getShopId(), goodsId);
            return false;
        }

        // 幂等key：同一用户同一商品只能退款一次
        String refundIdempotentKey = "seckill:refund:idempotent:" + goodsId + ":" + userId;
        Boolean exist = stringRedisTemplate.hasKey(refundIdempotentKey);
        if (exist) {
            log.warn("重复退款拦截，已执行过库存回滚 goodsId={},userId={}", goodsId, userId);
            return true; // 直接返回成功，不再执行DB+1
        }

        // 2. Lua恢复Redis库存
        String stockKey = RedisConst.SECKILL_STOCK_KEY + goodsId;
        List<String> args = List.of(goodsId.toString(), userId.toString(), String.valueOf(RedisConst.TOTAL_SHARD));
        Long luaCode = seckillLuaUtil.refundSeckill(stockKey, args.toArray(new String[0]));
        if (luaCode != 0) {
            log.warn("Lua退款失败 goodsId={},userId={},luaCode={}", goodsId, userId, luaCode);
            return false;
        }

        // 3. DB库存+1
        seckillGoods = seckillGoodsMapper.selectById(goodsId);
        seckillGoods.setStockCount(seckillGoods.getStockCount() + 1);
        seckillGoodsMapper.updateById(seckillGoods);

        // 写入幂等标记，永久有效/或订单过期时间
        stringRedisTemplate.opsForValue().set(refundIdempotentKey, "1");
        log.info("退款库存回滚完成 goodsId={},userId={},shopId={}", goodsId, userId, currentShopId);
        return true;

    }

}