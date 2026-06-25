package com.xiaolv.xluser.controller;


import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xluser.domain.dto.LoginForm;
import com.xiaolv.xluser.domain.dto.RegisterForm;
import com.xiaolv.xluser.domain.dto.SendCodeForm;
import com.xiaolv.xluser.domain.vo.UserVO;
import com.xiaolv.xluser.service.IUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;


/**
 * <p>
 * 普通买家用户表 前端控制器
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-17
 */



@RestController
@RequestMapping("/api/user")
@Tag(name = "普通买家用户表 前端控制器")
@RefreshScope
public class UserController {

    @Resource
    private IUserService IUserService;

    @PostMapping("/login")
    @Operation(summary = "用户登录（密码/验证码）")
    public Result Login(@Valid @RequestBody LoginForm loginForm) {
        UserVO vo = IUserService.Login(loginForm);
        return Result.ok(vo);
    }

    @PostMapping("/sendCode")
    @Operation(summary = "发送手机验证码")
    public Result sendCode(@Valid @RequestBody SendCodeForm form) {
        IUserService.sendCode(form);
        return Result.ok();
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录")
    public Result logout(@RequestHeader("gateway-token") String token) {
        IUserService.logout(token);
        return Result.ok();
    }

    @GetMapping(value = {"/info","/info/{id}"})
    @Operation(summary = "获取当前登录用户信息")
    public Result info(@PathVariable(required = false) String id) {
        UserVO vo = IUserService.getCurrentUser(id);
        return Result.ok(vo);
    }


    @Operation(summary = "用户注册接口")
    @PostMapping("/register")
    public Result register(@RequestBody RegisterForm form) {
        IUserService.register(form.getUsername(), form.getPhone(), form.getPassword());
        return Result.ok();
    }

}





