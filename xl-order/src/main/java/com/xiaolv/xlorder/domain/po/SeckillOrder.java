package com.xiaolv.xlorder.domain.po;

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
 * 秒杀订单表
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("seckill_order")
public class SeckillOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 自增主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 全局唯一订单号（Redis ID生成器）
     */
    private Long orderId;

    /**
     * 下单用户ID
     */
    private Long userId;

    /**
     * 秒杀商品ID
     */
    private Long goodsId;

    /**
     * 订单状态：0待支付 1已支付 2已取消
     */
    private Integer status;

    /**
     * 订单创建时间
     */
    private LocalDateTime createTime;

    /**
     * 支付完成时间
     */
    private LocalDateTime payTime;

    private Long shopId;

    /**
     * 订单取消时间
     */
    private LocalDateTime cancelTime;


    public Long getshopId() {
        return shopId;
    }
}
