package com.xiaolv.xluser.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiaolv.xlcommon.context.UserLoginContext;
import com.xiaolv.xluser.domain.dto.LoginForm;
import com.xiaolv.xluser.domain.dto.SendCodeForm;
import com.xiaolv.xluser.domain.po.User;
import com.xiaolv.xluser.domain.vo.UserVO;
import com.xiaolv.xluser.mapper.UserMapper;
import com.xiaolv.xluser.service.IUserService;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import jakarta.annotation.Resource;
import java.util.UUID;
import java.util.concurrent.TimeUnit;


@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    // 验证码5分钟过期
    private static final long CODE_EXPIRE_MIN = 5;
    // token 120分钟过期
    private static final long TOKEN_EXPIRE_MIN = 120;
    // 新用户默认明文密码
    private static final String DEFAULT_PWD = "123456";
    // 加密盐值，统一加盐，提升安全性
    private static final String SALT = "MALL2026_XL";

    /**
     * 统一加盐MD5加密方法
     *
     * @param rawPwd 明文密码
     * @return 加密后密文
     */
    private String encryptPwd(String rawPwd) {
        // 密码拼接盐再加密
        String rawWithSalt = rawPwd + SALT;
        return DigestUtils.md5DigestAsHex(rawWithSalt.getBytes());
    }

    @Override
    public void sendCode(SendCodeForm form) {
        String phone = form.getPhone();
        // 生成6位验证码
        String code = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
        // 模拟短信发送
        System.out.println("手机号【" + phone + "】验证码：" + code);
        // redis存验证码
        String codeKey = "sms:code:" + phone;
        stringRedisTemplate.opsForValue().set(codeKey, code, CODE_EXPIRE_MIN, TimeUnit.MINUTES);
        // 用户存在则缓存基础信息
        User user = getByPhone(phone);
        if (user != null) {
            stringRedisTemplate.opsForValue().set("user:info:" + user.getId(), user.getId().toString(), TOKEN_EXPIRE_MIN, TimeUnit.MINUTES);
        }
    }

    @Override
    public UserVO Login(LoginForm form) {
        User loginUser = null;
        if ("password".equals(form.getLoginType())) {
            // 账号密码登录
            loginUser = getByUsername(form.getUsername());
            if (loginUser == null) {
                throw new RuntimeException("账号不存在");
            }
            if (loginUser.getStatus() == 0) {
                throw new RuntimeException("账号已禁用");
            }
            // 前端明文密码 + 盐 加密，和库中密文对比
            String inputMd5 = encryptPwd(form.getPassword());
            if (!loginUser.getPassword().equals(inputMd5)) {
                throw new RuntimeException("密码错误");
            }
        } else if ("code".equals(form.getLoginType())) {
            // 验证码登录
            String phone = form.getPhone();
            String cacheCode = stringRedisTemplate.opsForValue().get("sms:code:" + phone);
            if (cacheCode == null || !cacheCode.equals(form.getCode())) {
                throw new RuntimeException("验证码错误或已过期");
            }
            loginUser = getByPhone(phone);
            // 无用户自动注册，默认密码加密入库
            if (loginUser == null) {
                User newUser = new User();
                newUser.setUsername(phone);
                newUser.setPhone(phone);
                newUser.setStatus(1);
                // 加密默认密码存入数据库，不再明文
                newUser.setPassword(encryptPwd(DEFAULT_PWD));
                save(newUser);
                loginUser = newUser;
            } else if (loginUser.getStatus() == 0) {
                throw new RuntimeException("账号已禁用");
            }
            // 删除验证码，一次性使用
            stringRedisTemplate.delete("sms:code:" + phone);
        } else {
            throw new RuntimeException("不支持该登录方式");
        }

        // 生成token
        String token = UUID.randomUUID().toString().replace("-", "");
        stringRedisTemplate.opsForValue().set("login:user:" + token, loginUser.getId().toString(), TOKEN_EXPIRE_MIN, TimeUnit.MINUTES);

        // 封装返回VO
        UserVO vo = new UserVO();
        vo.setId(loginUser.getId());
        vo.setUsername(loginUser.getUsername());
      //  vo.setPhone(loginUser.getPhone());
        vo.setAvatar(loginUser.getAvatar());
        vo.setToken(token);
        return vo;
    }

    @Override
    public User getByUsername(String username) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        return baseMapper.selectOne(wrapper);
    }

    @Override
    public User getByPhone(String phone) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, phone);
        return baseMapper.selectOne(wrapper);
    }

    @Override
    public void logout(String token) {
        stringRedisTemplate.delete("login:user:" + token);
    }

    @Override
    public UserVO getCurrentUser(String id) {
        if (id == null) {
            Long userId = UserLoginContext.get().getCurrentUserId();
            User user = getById(userId); // userId为null会查不到数据，建议加判断
            if (user == null) {
                throw new RuntimeException("用户不存在");
            }
            UserVO vo = new UserVO();
            vo.setId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setAvatar(user.getAvatar());
            return vo;
        }
        User user =  getById(Long.valueOf(id));
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }

        /**
         * 主动注册用户（自定义用户名、手机号、密码）
         */
        @Override
        public void register(String username, String phone, String rawPassword) {
            // 校验用户名/手机号是否已存在（防重复注册）
            User existUser = getByUsername(username);
            if (existUser != null) {
                throw new RuntimeException("用户名已被占用");
            }
            User phoneUser = getByPhone(phone);
            if (phoneUser != null) {
                throw new RuntimeException("该手机号已注册");
            }
            User user = new User();
            user.setUsername(username);
            user.setPhone(phone);
            user.setStatus(1);
            // 密码加盐加密
            user.setPassword(encryptPwd(rawPassword));
            save(user);
        }

/**
 * 修改用户密码
 */
        @Override
        public void updatePassword(Long userId, String newRawPwd) {
            User updateUser = new User();
            updateUser.setId(userId);
            updateUser.setPassword(encryptPwd(newRawPwd));
            updateById(updateUser);
        }
    }


