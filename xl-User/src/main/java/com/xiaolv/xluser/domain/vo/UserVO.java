package com.xiaolv.xluser.domain.vo;


import lombok.Data;

@Data
public class UserVO {
    private Long id;
    private String username;
    private String avatar;
    private String token;
}