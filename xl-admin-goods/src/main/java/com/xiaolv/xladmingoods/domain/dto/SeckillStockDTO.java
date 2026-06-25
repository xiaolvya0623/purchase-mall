package com.xiaolv.xladmingoods.domain.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SeckillStockDTO {
    // 商品剩余库存
    private Integer stock;
    // 逻辑过期时间戳（毫秒）
    private Long expireTime;
}