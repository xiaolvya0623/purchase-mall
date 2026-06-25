package com.xiaolv.xladminuser.controller;

import com.xiaolv.xladminuser.domain.dto.ShopLoginForm;
import com.xiaolv.xladminuser.domain.dto.ShopRegisterForm;
import com.xiaolv.xladminuser.domain.dto.ShopSendCodeForm;
import com.xiaolv.xladminuser.domain.vo.ShopAccountVO;
import com.xiaolv.xladminuser.service.IShopAccountService;
import com.xiaolv.xlcommon.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/user")
@Tag(name = "商家账号登录注册模块（网关白名单）")
@RefreshScope
public class ShopAccountController {

    @Resource
    private IShopAccountService shopAccountService;

    @PostMapping("/login")
    @Operation(summary = "商家登录（密码/验证码）")
    public Result login(@Valid @RequestBody ShopLoginForm loginForm) {
        ShopAccountVO vo = shopAccountService.login(loginForm);
        return Result.ok(vo);
    }

    @PostMapping("/sendCode")
    @Operation(summary = "商家发送手机验证码")
    public Result sendCode(@Valid @RequestBody ShopSendCodeForm form) {
        shopAccountService.sendCode(form);
        return Result.ok();
    }

    @PostMapping("/logout")
    @Operation(summary = "商家退出登录")
    public Result logout(@RequestHeader("gateway-token") String token) {
        shopAccountService.logout(token);
        return Result.ok();
    }

    @GetMapping({"/info", "/info/{id}"})
    @Operation(summary = "获取当前登录商家信息")
    public Result info(@PathVariable(required = false) String id) {
        ShopAccountVO vo = shopAccountService.getCurrentAdmin(id);
        return Result.ok(vo);
    }

    @PostMapping("/register")
    @Operation(summary = "商家账号注册，绑定商铺ID")
    public Result register(@Valid @RequestBody ShopRegisterForm form) {
        shopAccountService.register(form);
        return Result.ok("注册成功");
    }
}