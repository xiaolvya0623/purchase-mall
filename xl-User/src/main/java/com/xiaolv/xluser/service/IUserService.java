package com.xiaolv.xluser.service;

import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xluser.domain.dto.LoginForm;
import com.xiaolv.xluser.domain.dto.SendCodeForm;
import com.xiaolv.xluser.domain.po.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xiaolv.xluser.domain.vo.UserVO;

/**
 * <p>
 * 普通买家用户表 服务类
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-17
 */


public interface IUserService extends IService<User> {
    /**
     * 发送短信验证码
     */
    void sendCode(SendCodeForm form);

    /**
     * 统一登录：密码/验证码
     */
    UserVO Login(LoginForm form);

    /**
     * 根据用户名查询用户
     */
    User getByUsername(String username);

    /**
     * 根据手机号查询用户
     */
    User getByPhone(String phone);

    /**
     * 退出登录
     */
    void logout(String token);

    /**
     * 获取当前登录用户信息
     */
    UserVO getCurrentUser(String id);

    // 主动注册账号
    void register(String username, String phone, String rawPassword);

    // 修改密码
    void updatePassword(Long userId, String newRawPwd);

}