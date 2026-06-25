package com.xiaolv.xladminuser.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiaolv.xladminuser.domain.dto.ShopLoginForm;
import com.xiaolv.xladminuser.domain.dto.ShopRegisterForm;
import com.xiaolv.xladminuser.domain.dto.ShopSendCodeForm;
import com.xiaolv.xladminuser.domain.po.ShopAccount;
import com.xiaolv.xladminuser.domain.vo.ShopAccountVO;

public interface IShopAccountService extends IService<ShopAccount> {
    void sendCode(ShopSendCodeForm form);
    ShopAccountVO login(ShopLoginForm form);
    void register(ShopRegisterForm form);
    void logout(String token);
    ShopAccountVO getCurrentAdmin(String id);

    ShopAccount getByPhone(String phone);
    ShopAccount getByUsername(String username);
}