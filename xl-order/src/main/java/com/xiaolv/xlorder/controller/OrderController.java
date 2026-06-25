package com.xiaolv.xlorder.controller;


import com.xiaolv.xlcommon.context.UserLoginContext;
import com.xiaolv.xlorder.result.Result;
import com.xiaolv.xlorder.service.IOrderService;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;

/**
 * <p>
 * 订单主表 前端控制器
 * </p>
 *
 * @author xiaolv
 */

@RestController
@RequestMapping("/api/order")
public class OrderController {
    @Resource
    private IOrderService orderService;

    /**
     * 取消秒杀订单
     */
    @PostMapping("/seckill/cancel")
    public Result cancelSeckillOrder(@RequestParam String orderNo) {
        Long userId = UserLoginContext.get().getCurrentUserId();
        if (userId == null) {
            return Result.fail("请登录");
        }
        boolean ok = orderService.cancelSeckillOrder(userId, orderNo);
        return Result.ok(ok);
    }
}