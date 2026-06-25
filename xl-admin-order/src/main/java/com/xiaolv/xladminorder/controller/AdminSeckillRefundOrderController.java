package com.xiaolv.xladminorder.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xiaolv.xladminorder.service.ISeckillRefundOrderService;
import com.xiaolv.xlcommon.context.UserLoginContext;
import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xladminorder.domain.po.SeckillRefundOrder;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 秒杀退款商家后台管理接口
 */
@RestController
@RequestMapping("/admin/seckill-refund")

public class AdminSeckillRefundOrderController {

    @Resource
    private ISeckillRefundOrderService adminSeckillRefundService;

    /**
     * 商家审核退款单
     * 自动从登录上下文获取当前操作商铺，不再由前端传入shopId，杜绝篡改越权
     * @param refundId 退款单主键id
     * @param auditType 2同意退款 3拒绝退款
     */
    @PostMapping("/audit")
    @Operation(summary = "商家审核秒杀退款单", description = "仅可操作本店退款单，shopId由登录上下文自动携带")
    public Result auditRefund(@RequestParam Long refundId,
                                      @RequestParam Integer auditType) {
        // 1. 参数非空校验
        if (refundId == null) {
            return Result.fail("退款单ID不能为空");
        }
        if (auditType == null) {
            return Result.fail("审核类型不能为空");
        }
        // 2. 审核状态值范围校验
        if (!auditType.equals(2) && !auditType.equals(3)) {
            return Result.fail("审核类型参数非法，仅支持2同意、3拒绝");
        }
        // 3. 从登录上下文获取当前商铺

        Long currentShopId = UserLoginContext.get().getCurrentShopId();
        return adminSeckillRefundService.auditRefund(refundId, auditType, currentShopId);
    }

    /**
     * 分页查询本店退款单
     * shopId自动从登录上下文获取，前端无需传递
     * @param status 退款单状态（可选）
     * @param pageNum 页码
     * @param pageSize 每页条数
     */
    @PostMapping("/page")
    @Operation(summary = "分页查询本店秒杀退款单", description = "自动过滤当前商铺数据，无需前端传入shopId")
    public Result pageList(@RequestParam(required = false) Integer status,
                                                      @RequestParam Long pageNum,
                                                      @RequestParam Long pageSize) {
        // 分页参数校验
        if (pageNum == null || pageNum < 1) {
            return Result.fail("页码必须大于等于1");
        }
        if (pageSize == null || pageSize < 1 || pageSize > 100) {
            return Result.fail("分页条数范围1~100");
        }
        // 自动获取当前登录商铺ID
        Long currentShopId = UserLoginContext.get().getCurrentShopId();
        IPage<SeckillRefundOrder> page = adminSeckillRefundService.pageList(status, pageNum, pageSize, currentShopId);
        return Result.ok(page);
    }
}