package com.xiaolv.xladminuser.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 商家登录账号表
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-24
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("shop_account")
public class ShopAccount implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 账号主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关联商铺id
     */
    private Long shopId;

    /**
     * 账号名称
     */
    private String username;

    /**
     * 登录手机号，唯一
     */
    private String phone;

    /**
     * 加盐MD5密码
     */
    private String password;

    /**
     * 0禁用 1正常
     */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;


}
