package com.xiaolv.xlorder.domain.po;

import java.math.BigDecimal;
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
 * 订单主表
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-17
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("t_order")
public class Order implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 订单id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 订单编号唯一
     */
    private String orderNo;

    /**
     * 买家id
     */
    private Long userId;

    /**
     * 商铺id
     */
    private Long shopId;

    /**
     * 订单总金额
     */
    private BigDecimal totalAmount;

    /**
     * 实付金额
     */
    private BigDecimal payAmount;

    /**
     * 0未支付 1已支付
     */
    private Integer payStatus;

    /**
     * 0待发货 1已发货 2已完成
     */
    private Integer deliveryStatus;

    /**
     * 0无售后 1申请退款 2退款完成
     */
    private Integer refundStatus;

    /**
     * 收货人姓名
     */
    private String receiverName;

    /**
     * 收货人手机号
     */
    private String receiverPhone;

    /**
     * 收货地址
     */
    private String receiverAddress;

    /**
     * 物流单号
     */
    private String deliveryCode;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;


}
