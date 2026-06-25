package com.xiaolv.xladminorder.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiaolv.xladminorder.domain.po.SeckillRefundOrder;
import com.xiaolv.xladminorder.mapper.SeckillOrderMapper;
import com.xiaolv.xladminorder.mapper.SeckillRefundOrderMapper;
import com.xiaolv.xladminorder.service.ISeckillRefundOrderService;
import com.xiaolv.xlcommon.feign.SeckillFeignClient;
import com.xiaolv.xlcommon.result.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillRefundOrderServiceImpl extends ServiceImpl<SeckillRefundOrderMapper, SeckillRefundOrder>
        implements ISeckillRefundOrderService {

    private final SeckillOrderMapper seckillOrderMapper;
    private final SeckillRefundOrderMapper seckillRefundOrderMapper;
    private final SeckillFeignClient seckillFeignClient;

    /**
     * 商家审核退款：同意/拒绝
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result auditRefund(Long refundId, Integer auditType, Long shopId) {
        // ========== 1. 入参合法性校验 ==========
        if (refundId == null) {
            return Result.fail("退款单ID不能为空");
        }
        if (auditType == null || (!auditType.equals(2) && !auditType.equals(3))) {
            return Result.fail("审核类型非法，仅支持2=同意退款、3=拒绝退款");
        }
        if (shopId == null) {
            return Result.fail("商铺信息缺失，请重新登录");
        }

        // ========== 2. 查询退款单 + 店铺越权校验 ==========
        SeckillRefundOrder refundOrder = seckillRefundOrderMapper.selectById(refundId);
        if (refundOrder == null) {
            return Result.fail("退款单据不存在");
        }
        // 校验归属本店
        if (!refundOrder.getShopId().equals(shopId)) {
            return Result.fail("无权操作非本店退款订单");
        }
        // 仅待审核状态可操作
        if (!refundOrder.getStatus().equals(1)) {
            return Result.fail("该退款单已完成审核，不可重复操作");
        }

        Long orderId = refundOrder.getOrderId();
        Long goodsId = refundOrder.getGoodsId();
        Long userId = refundOrder.getUserId();

        // ========== 3. 拒绝退款逻辑（无需远程调用） ==========
        if (auditType == 3) {
            seckillRefundOrderMapper.auditRefund(refundId, 3);
            return Result.ok("已拒绝本次退款申请");
        }

        // ========== 4. 同意退款：远程调用商品服务恢复Redis库存 ==========
        Result feignResult;
        try {
            feignResult = seckillFeignClient.seckillRefund(goodsId, userId);
        } catch (Exception e) {
            // 修复：日志打印携带refundId+异常堆栈，方便排查
            log.error("远程调用商品退款接口异常 refundId:{}", refundId, e);
            return Result.fail("库存释放服务异常，审核失败，请稍后重试");
        }

        // ========== 5. 判断远程调用结果 ==========
        if (feignResult.getSuccess() && Boolean.TRUE.equals(feignResult.getData())) {
            // 更新退款单审核状态、取消秒杀订单
            seckillRefundOrderMapper.auditRefund(refundId, 2);
            seckillOrderMapper.cancelOrder(orderId);
            return Result.ok("审核通过，订单已取消");
        } else {
            String msg = StringUtils.hasText(feignResult.getErrorMsg())
                    ? feignResult.getErrorMsg()
                    : "库存回滚逻辑执行失败";
            return Result.fail("库存回滚失败，审核未通过：" + msg);
        }
    }

    /**
     * 分页查询当前店铺退款单
     */
    @Override
    public IPage<SeckillRefundOrder> pageList(Integer status, Long pageNum, Long pageSize, Long shopId) {
        // 分页参数校验
        if (pageNum == null || pageNum < 1) {
            throw new RuntimeException("页码必须大于等于1");
        }
        if (pageSize == null || pageSize < 1 || pageSize > 100) {
            throw new RuntimeException("分页条数范围1~100");
        }
        if (shopId == null) {
            throw new RuntimeException("商铺信息缺失，请重新登录");
        }

        Page<SeckillRefundOrder> page = new Page<>(pageNum, pageSize);
        return this.page(page, Wrappers.lambdaQuery(SeckillRefundOrder.class)
                .eq(status != null, SeckillRefundOrder::getStatus, status)
                .eq(SeckillRefundOrder::getShopId, shopId)
                .orderByDesc(SeckillRefundOrder::getCreateTime));
    }
}