package com.xiaolv.xlcommon.context;

import lombok.Data;

/**
 * 登录用户上下文，单一线程隔离，同时兼容C端买家、B端管理员
 */
@Data
public class UserLoginContext {
    // ========== 通用字段 ==========
    private String token;
    private String phone;
    /** 0=C端普通买家，1=B端管理员 */
    private Integer isAdmin;
    //当前操作商铺ID（仅B端管理员有效）
    private Long shopId;

    // ========== C端买家（isAdmin=0） ==========
    private Long userId;

    // ========== B端管理员（isAdmin=1） ==========
    private Long adminId;
    private Long roleId; // 管理员角色ID，用于权限判断

    private static final ThreadLocal<UserLoginContext> LOCAL = new ThreadLocal<>();

    public static void set(UserLoginContext context) {
        LOCAL.set(context);
    }

    public static UserLoginContext get() {
        return LOCAL.get();
    }

    public static void remove() {
        LOCAL.remove();
    }

    // 快捷判断是否管理员
    public boolean isAdmin() {
        return Integer.valueOf(1).equals(isAdmin);
    }

    // 快捷获取C端用户ID，非管理员时调用
    public Long getCurrentUserId() {
        if (this.isAdmin()) {
            throw new RuntimeException("当前登录账号为后台管理员，无法获取买家用户ID");
        }
        return this.userId;
    }

    // 快捷获取管理员ID、角色ID
    public Long getCurrentAdminId() {
        if (!this.isAdmin()) {
            throw new RuntimeException("当前登录账号为前台买家，无管理员信息");
        }
        return this.adminId;
    }

    public Long getCurrentRoleId() {
        if (!this.isAdmin()) {
            throw new RuntimeException("当前登录账号无角色信息");
        }
        return this.roleId;
    }

    // 快捷获取商铺ID（仅管理员可用）
    public Long getCurrentShopId() {
        if (!this.isAdmin()) {
            throw new RuntimeException("前台买家无商铺操作权限，无法获取商铺ID");
        }
        return this.shopId;
    }
}