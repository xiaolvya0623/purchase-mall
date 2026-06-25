package com.xiaolv.xlshopgoods.controller;




import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xlcommon.feign.SeckillFeignClient;
import com.xiaolv.xlshopgoods.service.impl.SeckillService;

import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;


/**
 * <p>
 * 秒杀订单表 前端控制器
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-20
 */


@RestController
@RequestMapping("/api/seckill")
public class SeckillController implements SeckillFeignClient {
    @Resource
    private SeckillService seckillService;

    // 抢购接口，仅C端前端调用，不对外Feign暴露

       // Long code = seckillService.seckillBuy(goodsId, userId);
        @PostMapping("/buy")
        public Result seckillBuy(@RequestParam Long goodsId,
                @RequestHeader(value = "mock-user-id", required = false) Long mockUserId) {
            if (mockUserId == null) {
                return Result.fail("登录用户ID不能为空");
            }
            Long code = seckillService.seckillBuy(goodsId, mockUserId);
            return switch (code.intValue()) {
                case 0 -> Result.ok("抢购成功");
                case 1 -> Result.fail("请勿重复抢购");
                case 2 -> Result.fail("当前抢购分组人数已满，请稍后重试");
                case 3 -> Result.fail("商品库存不足");
                case 4 -> Result.fail("下单消息发送失败，请重试");
                case 5 -> Result.fail("请求参数非法");
                default -> Result.fail("抢购失败");
            };
        }

    // 实现公共Feign接口的退款方法，供xl-admin-order远程调用
    @Override
    public Result seckillRefund(Long goodsId, Long userId) {
        boolean success = seckillService.seckillRefund(goodsId, userId);
        return Result.ok(success);
    }


}
