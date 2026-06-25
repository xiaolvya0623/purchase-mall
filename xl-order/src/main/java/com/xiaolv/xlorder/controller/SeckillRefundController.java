package com.xiaolv.xlorder.controller;

import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xlorder.service.ISeckillRefundOrderService;

import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/seckill-refund")
public class SeckillRefundController {
    @Resource
    private ISeckillRefundOrderService seckillRefundService;

    // ========== 用户前端接口：提交退款申请 ==========
    @PostMapping("/apply")
    public Result applyRefund(@RequestParam Long orderId) {
        return seckillRefundService.applyRefund(orderId);
    }


}