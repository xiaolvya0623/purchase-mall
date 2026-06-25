package com.xiaolv.xladmingoods.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("shop_account_shop")
public class ShopAccountShop {
    private Long id;
    private Long accountId;
    private Long shopId;
    private LocalDateTime createTime;
}