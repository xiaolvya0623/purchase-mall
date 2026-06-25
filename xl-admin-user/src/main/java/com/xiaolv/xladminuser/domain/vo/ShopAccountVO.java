package com.xiaolv.xladminuser.domain.vo;

import lombok.Data;

@Data
public class ShopAccountVO {
    private Long id;
    private Long shopId;
    private String username;
    private String phone;
    private String token;
}