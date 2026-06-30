package com.xiaolv.xlcommon.dto;

import java.io.Serializable;

public class OrderCreateMsg implements Serializable {
    private Long orderId;
    private Long userId;
    private Long goodsId;
    private Integer num;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public Integer getNum() { return num; }
    public void setNum(Integer num) { this.num = num; }
}
