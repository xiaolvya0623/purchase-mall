package com.xiaolv.xlshopgoods.domain.dto;

import lombok.Data;

@Data
public class GoodsQueryDTO {
    private Long shopId;
    private Long categoryId;
    private String goodsName;
    private Integer status;
    private Long pageNum = 1L;
    private Long pageSize = 10L;
}