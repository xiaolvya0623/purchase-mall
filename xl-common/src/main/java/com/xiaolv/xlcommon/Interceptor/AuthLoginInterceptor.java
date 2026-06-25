package com.xiaolv.xlcommon.Interceptor;

import com.xiaolv.xlcommon.context.UserLoginContext;
import org.springframework.util.StringUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

public class AuthLoginInterceptor implements org.springframework.web.servlet.HandlerInterceptor {

    private static final List<String> WHITE_PREFIX = List.of(
            "/api/user/login",
            "/api/user/sendCode",
            "/admin/user/login",
            "/captcha/get",
            "/upload"
    );


    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        String uri = request.getRequestURI();
        // 标准化路径，消除末尾/带来的匹配失败
        String trimUri = uri;
        if(trimUri.endsWith("/")){
            trimUri = trimUri.substring(0, trimUri.length() - 1);
        }

        // 白名单接口直接放行，不做任何登录校验
        for (String prefix : WHITE_PREFIX) {
            if (trimUri.startsWith(prefix)) {
                return true;
            }
        }

        // ====================== 新增压测mock用户逻辑（优先执行） ======================
        String mockUid = request.getHeader("mock-user-id");
        String mockIsAdmin = request.getHeader("is-admin");
        if (StringUtils.hasText(mockUid)) {
            // 压测场景，固定C端买家 is-admin=0
            UserLoginContext ctx = new UserLoginContext();
            ctx.setToken("mock-test-token");
            ctx.setIsAdmin(Integer.valueOf(mockIsAdmin));
            ctx.setUserId(Long.valueOf(mockUid));
            UserLoginContext.set(ctx);
            // 直接放行，跳过下方gateway-token完整校验逻辑
            return true;
        }
        // ==========================================================================

        // 非白名单、非压测mock：走正常登录token校验流程
        String gatewayToken = request.getHeader("gateway-token");
        if (!StringUtils.hasText(gatewayToken)) {
            return write401Resp(response, "缺少登录凭证gateway-token，请重新登录");
        }

        String isAdmin = request.getHeader("is-admin");
        UserLoginContext ctx = new UserLoginContext();
        ctx.setToken(gatewayToken);

        try {
            if ("1".equals(isAdmin)) {
                String adminIdStr = request.getHeader("admin-id");
                String roleIdStr = request.getHeader("role-id");
                if (!StringUtils.hasText(adminIdStr) || !StringUtils.hasText(roleIdStr)) {
                    return write401Resp(response, "后台登录信息缺失，请重新登录");
                }
                ctx.setIsAdmin(1);
                ctx.setAdminId(Long.valueOf(adminIdStr));
                ctx.setRoleId(Long.valueOf(roleIdStr));
            } else {
                String userIdStr = request.getHeader("user-id");
                if (!StringUtils.hasText(userIdStr)) {
                    return write401Resp(response, "用户未登录，缺失user-id，请重新登录");
                }
                ctx.setIsAdmin(0);
                ctx.setUserId(Long.valueOf(userIdStr));
            }
        } catch (NumberFormatException e) {
            return write401Resp(response, "登录ID格式非法，请重新登录");
        }

        UserLoginContext.set(ctx);
        return true;
    }

    /**
     * 统一返回401未登录JSON响应
     */
    private boolean write401Resp(HttpServletResponse response, String msg) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(401);
        String json = "{\"code\":401,\"msg\":\"" + msg + "\"}";
        response.getWriter().write(json);
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 请求结束清除ThreadLocal，防止内存泄漏（mock/正常登录都会执行清除）
        UserLoginContext.remove();
    }
}