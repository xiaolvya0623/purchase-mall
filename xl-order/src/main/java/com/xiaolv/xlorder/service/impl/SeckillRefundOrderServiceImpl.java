package com.xiaolv.xlorder.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiaolv.xlcommon.feign.SeckillFeignClient;
import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xlorder.domain.po.SeckillOrder;
import com.xiaolv.xlorder.domain.po.SeckillRefundOrder;
import com.xiaolv.xlorder.mapper.SeckillOrderMapper;
import com.xiaolv.xlorder.mapper.SeckillRefundOrderMapper;
import com.xiaolv.xlorder.service.ISeckillRefundOrderService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class SeckillRefundOrderServiceImpl
        extends ServiceImpl<SeckillRefundOrderMapper, SeckillRefundOrder>
        implements ISeckillRefundOrderService {

    @Resource
    private SeckillRefundOrderMapper refundOrderMapper;

    @Resource
    private SeckillOrderMapper seckillOrderMapper;

    @Resource
    private SeckillFeignClient seckillFeignClient;

    /**
     * 用户提交退款申请
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result applyRefund(Long orderId) {
        // 1. 根据全局订单号查询秒杀主订单
        SeckillOrder seckillOrder = seckillOrderMapper.selectByOrderId(orderId);
        if (seckillOrder == null) {
            return Result.fail("秒杀订单不存在");
        }
        // 仅已支付(1)订单允许申请退款
        if (!seckillOrder.getStatus().equals(1)) {
            return Result.fail("仅已支付订单可发起退款申请");
        }
        // 校验是否已存在退款单，防止重复提交
        long refundCount = seckillOrderMapper.countRefundByOrderId(orderId);
        if (refundCount > 0) {
            return Result.fail("该订单已提交退款申请，请勿重复操作");
        }

        // 2. 新增退款单：状态1=待商家审核，存入店铺ID
        SeckillRefundOrder refundOrder = new SeckillRefundOrder();
        refundOrder.setOrderId(orderId);
        refundOrder.setGoodsId(seckillOrder.getGoodsId());
        refundOrder.setShopId(seckillOrder.getshopId()); // 新增店铺ID
        refundOrder.setUserId(seckillOrder.getUserId());
        refundOrder.setStatus(1);
        refundOrderMapper.insert(refundOrder);

        return Result.ok("退款申请提交成功，请等待商家审核");
    }
}