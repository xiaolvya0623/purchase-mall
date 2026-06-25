package com.xiaolv.xluser.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;


@Data
public class LoginForm {
    /** 登录类型 password / code */
    @NotBlank(message = "登录类型不能为空")
    private String loginType;
    // 密码登录
    private String username;
    private String password;
    // 验证码登录
    private String phone;
    private String code;
}