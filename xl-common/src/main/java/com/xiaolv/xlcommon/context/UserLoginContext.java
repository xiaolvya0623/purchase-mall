package com.xiaolv.xlcommon.context;

public class UserLoginContext {
    private String token;
    private String phone;
    /** 0=C端普通买家，1=B端管理员 */
    private Integer isAdmin;
    /** 当前操作商铺ID（仅B端管理员有效） */
    private Long shopId;
    /** C端买家（isAdmin=0） */
    private Long userId;
    /** B端管理员（isAdmin=1） */
    private Long adminId;
    /** 管理员角色ID，用于权限判断 */
    private Long roleId;

    private static final ThreadLocal<UserLoginContext> LOCAL = new ThreadLocal<>();

    public static void set(UserLoginContext context) { LOCAL.set(context); }
    public static UserLoginContext get() { return LOCAL.get(); }
    public static void remove() { LOCAL.remove(); }

    public static boolean isAdmin() {
        UserLoginContext ctx = LOCAL.get();
        if (ctx == null) { throw new RuntimeException("登录上下文不存在，请校验token"); }
        return Integer.valueOf(1).equals(ctx.getIsAdmin());
    }
    public static Long getCurrentUserId() {
        UserLoginContext ctx = LOCAL.get();
        if (ctx == null) { throw new RuntimeException("登录上下文不存在，请校验token"); }
        if (isAdmin()) { throw new RuntimeException("当前登录账号为后台管理员，无法获取买家用户ID"); }
        return ctx.getUserId();
    }
    public static Long getCurrentAdminId() {
        UserLoginContext ctx = LOCAL.get();
        if (ctx == null) { throw new RuntimeException("登录上下文不存在，请校验token"); }
        if (!isAdmin()) { throw new RuntimeException("当前登录账号为前台买家，无管理员信息"); }
        return ctx.getAdminId();
    }
    public static Long getCurrentRoleId() {
        UserLoginContext ctx = LOCAL.get();
        if (ctx == null) { throw new RuntimeException("登录上下文不存在，请校验token"); }
        if (!isAdmin()) { throw new RuntimeException("当前登录账号无角色信息"); }
        return ctx.getRoleId();
    }
    public static Long getCurrentShopId() {
        UserLoginContext ctx = LOCAL.get();
        if (ctx == null) { throw new RuntimeException("登录上下文不存在，请校验token"); }
        if (!isAdmin()) { throw new RuntimeException("前台买家无商铺操作权限，无法获取商铺ID"); }
        return ctx.getShopId();
    }

    // ========= getters / setters =========
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Integer getIsAdmin() { return isAdmin; }
    public void setIsAdmin(Integer isAdmin) { this.isAdmin = isAdmin; }
    public Long getShopId() { return shopId; }
    public void setShopId(Long shopId) { this.shopId = shopId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getAdminId() { return adminId; }
    public void setAdminId(Long adminId) { this.adminId = adminId; }
    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }
}
