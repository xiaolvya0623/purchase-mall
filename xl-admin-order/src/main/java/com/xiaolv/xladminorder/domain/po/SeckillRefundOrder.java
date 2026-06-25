package com.xiaolv.xladminorder.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-24
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("seckill_refund_order")
public class SeckillRefundOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 退款单id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 原秒杀订单id
     */
    private Long orderId;


    private Long shopId;

    /**
     * 秒杀商品id
     */
    private Long goodsId;

    /**
     * 下单用户id
     */
    private Long userId;

    /**
     * 1待商家审核 2审核通过 3审核拒绝
     */
    private Integer status;

    private LocalDateTime createTime;

    /**
     * 商家审核时间
     */
    private LocalDateTime auditTime;


}
