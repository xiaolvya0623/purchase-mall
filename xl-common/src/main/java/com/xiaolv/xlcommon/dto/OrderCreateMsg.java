package com.xiaolv.xlcommon.dto;
import lombok.Data;
import java.io.Serializable;

@Data
public class OrderCreateMsg implements Serializable {
    private Long orderId;     // 全局唯一订单号
    private Long userId;      // 下单用户ID
    private Long goodsId;     // 商品ID
    private Integer num;      // 购买数量
}