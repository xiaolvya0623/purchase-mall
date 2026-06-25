package com.xiaolv.xlshopgoods.domain.po;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("seckill_goods")
public class SeckillGoods {
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 商品基础ID */
    private Long goodsId;

    /** 剩余库存 */
    private Long stockCount;

    /** 秒杀总库存 */
    private Long totalStock;

    /** 秒杀价格 */
    private BigDecimal seckillPrice;

    /** 秒杀开始时间 */
    private LocalDateTime startTime;


    /** 秒杀商品店铺id */
    private Long ShopId;

    /** 秒杀结束时间 */
    private LocalDateTime endTime;

    /** 活动状态 1=有效进行中 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
