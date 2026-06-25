package com.xiaolv.xladminuser.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ShopLoginForm {
    @NotBlank(message = "登录类型不能为空")
    private String loginType; // password / code
    private String username;
    private String phone;
    private String password;
    private String code;
}