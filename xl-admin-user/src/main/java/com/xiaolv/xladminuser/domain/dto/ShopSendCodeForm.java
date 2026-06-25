package com.xiaolv.xladminuser.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ShopSendCodeForm {
    @NotBlank(message = "手机号不能为空")
    private String phone;
}