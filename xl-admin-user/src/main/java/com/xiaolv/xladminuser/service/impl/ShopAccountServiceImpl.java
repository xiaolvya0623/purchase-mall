package com.xiaolv.xladminuser.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiaolv.xladminuser.domain.dto.ShopLoginForm;
import com.xiaolv.xladminuser.domain.dto.ShopRegisterForm;
import com.xiaolv.xladminuser.domain.dto.ShopSendCodeForm;
import com.xiaolv.xladminuser.domain.po.ShopAccount;
import com.xiaolv.xladminuser.domain.vo.ShopAccountVO;
import com.xiaolv.xladminuser.mapper.ShopAccountMapper;
import com.xiaolv.xladminuser.service.IShopAccountService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class ShopAccountServiceImpl extends ServiceImpl<ShopAccountMapper, ShopAccount> implements IShopAccountService {

    @Resource
    private ShopAccountMapper shopAccountMapper;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    // 验证码5分钟过期
    private static final long CODE_EXPIRE_MIN = 5;
    // 商家token 120分钟过期
    private static final long TOKEN_EXPIRE_MIN = 120;
    // 加密盐值 和C端统一
    private static final String SALT = "MALL2026_XL";
    private static final String ADMIN_LOGIN_PREFIX = "login:admin:";
    private static final String SMS_CODE_PREFIX = "sms:code:";

    /** 统一加盐MD5加密 */
    private String encryptPwd(String rawPwd) {
        String rawWithSalt = rawPwd + SALT;
        return DigestUtils.md5DigestAsHex(rawWithSalt.getBytes());
    }

    @Override
    public void sendCode(ShopSendCodeForm form) {
        String phone = form.getPhone();
        // 6位随机验证码
        String code = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
        System.out.println("商家手机号【" + phone + "】验证码：" + code);
        // 存入Redis
        String codeKey = SMS_CODE_PREFIX + phone;
        stringRedisTemplate.opsForValue().set(codeKey, code, CODE_EXPIRE_MIN, TimeUnit.MINUTES);
    }

    @Override
    public ShopAccountVO login(ShopLoginForm form) {
        ShopAccount loginAccount = null;
        if ("password".equals(form.getLoginType())) {
            // 账号密码登录
            loginAccount = getByUsername(form.getUsername());
            if (loginAccount == null) {
                throw new RuntimeException("商家账号不存在");
            }
            if (loginAccount.getStatus() == 0) {
                throw new RuntimeException("账号已被禁用");
            }
            String inputMd5 = encryptPwd(form.getPassword());
            if (!loginAccount.getPassword().equals(inputMd5)) {
                throw new RuntimeException("密码错误");
            }
        } else if ("code".equals(form.getLoginType())) {
            // 手机号验证码登录
            String phone = form.getPhone();
            String cacheCode = stringRedisTemplate.opsForValue().get(SMS_CODE_PREFIX + phone);
            if (cacheCode == null || !cacheCode.equals(form.getCode())) {
                throw new RuntimeException("验证码错误或已过期");
            }
            loginAccount = getByPhone(phone);
            if (loginAccount == null) {
                throw new RuntimeException("该手机号未注册商家账号，请先注册");
            }
            if (loginAccount.getStatus() == 0) {
                throw new RuntimeException("账号已被禁用");
            }
            // 验证码一次性销毁
            stringRedisTemplate.delete(SMS_CODE_PREFIX + phone);
        } else {
            throw new RuntimeException("不支持该登录方式");
        }

        // 生成商家token
        String token = UUID.randomUUID().toString().replace("-", "");
        String redisKey = ADMIN_LOGIN_PREFIX + token;
        // Redis存储 value=shopId
        stringRedisTemplate.opsForValue().set(redisKey, loginAccount.getShopId().toString(), TOKEN_EXPIRE_MIN, TimeUnit.MINUTES);

        ShopAccountVO vo = new ShopAccountVO();
        BeanUtils.copyProperties(loginAccount, vo);
        vo.setToken(token);
        return vo;
    }

    @Override
    public void register(ShopRegisterForm form) {
        Long shopId = form.getShopId();
        String username = form.getUsername();
        String phone = form.getPhone();
        String rawPwd = form.getPassword();

        // 手机号唯一校验
        ShopAccount phoneAcc = getByPhone(phone);
        if (phoneAcc != null) {
            throw new RuntimeException("该手机号已注册商家账号");
        }
        // 用户名不为空则校验唯一
        if (StringUtils.hasText(username)) {
            ShopAccount nameAcc = getByUsername(username);
            if (nameAcc != null) {
                throw new RuntimeException("账号名称已被占用");
            }
        }

        ShopAccount account = new ShopAccount();
        account.setShopId(shopId);
        account.setUsername(username);
        account.setPhone(phone);
        account.setStatus(1);
        account.setPassword(encryptPwd(rawPwd));
        this.save(account);
    }

    @Override
    public void logout(String token) {
        stringRedisTemplate.delete(ADMIN_LOGIN_PREFIX + token);
    }

    @Override
    public ShopAccountVO getCurrentAdmin(String id) {
        if (id == null) {
            // 从上下文获取当前登录shopId
            Long shopId = com.xiaolv.xlcommon.context.UserLoginContext.get().getCurrentAdminId();
            LambdaQueryWrapper<ShopAccount> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ShopAccount::getShopId, shopId);
            ShopAccount account = this.getOne(wrapper);
            if (account == null) {
                throw new RuntimeException("商家账号不存在");
            }
            ShopAccountVO vo = new ShopAccountVO();
            BeanUtils.copyProperties(account, vo);
            return vo;
        }
        ShopAccount account = this.getById(Long.valueOf(id));
        ShopAccountVO vo = new ShopAccountVO();
        BeanUtils.copyProperties(account, vo);
        return vo;
    }

    @Override
    public ShopAccount getByPhone(String phone) {
        LambdaQueryWrapper<ShopAccount> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShopAccount::getPhone, phone);
        return this.getOne(wrapper);
    }

    @Override
    public ShopAccount getByUsername(String username) {
        LambdaQueryWrapper<ShopAccount> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShopAccount::getUsername, username);
        return this.getOne(wrapper);
    }
}