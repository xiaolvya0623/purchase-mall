package com.xiaolv.xlcommon.Interceptor;

import com.xiaolv.xlcommon.context.UserLoginContext;
import org.springframework.util.StringUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class AuthLoginInterceptor implements org.springframework.web.servlet.HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        UserLoginContext ctx = new UserLoginContext();

        String mockUid = request.getHeader("mock-user-id");
        String mockIsAdmin = request.getHeader("is-admin");

        if (StringUtils.hasText(mockUid)) {
            ctx.setToken("mock-test-token");
            ctx.setIsAdmin(StringUtils.hasText(mockIsAdmin) ? Integer.valueOf(mockIsAdmin) : 0);
            try {
                Long uid = Long.valueOf(mockUid);
                if (ctx.getIsAdmin() == 1) {
                    ctx.setAdminId(uid);
                } else {
                    ctx.setUserId(uid);
                }
            } catch (NumberFormatException ignored) {
            }
            UserLoginContext.set(ctx);
            return true;
        }

        String gatewayToken = request.getHeader("gateway-token");
        if (StringUtils.hasText(gatewayToken)) {
            ctx.setToken(gatewayToken);
            String isAdmin = request.getHeader("is-admin");
            try {
                if ("1".equals(isAdmin)) {
                    String adminIdStr = request.getHeader("admin-id");
                    String roleIdStr = request.getHeader("role-id");
                    ctx.setIsAdmin(1);
                    if (StringUtils.hasText(adminIdStr)) {
                        ctx.setAdminId(Long.valueOf(adminIdStr));
                    }
                    if (StringUtils.hasText(roleIdStr)) {
                        ctx.setRoleId(Long.valueOf(roleIdStr));
                    }
                } else {
                    String userIdStr = request.getHeader("user-id");
                    ctx.setIsAdmin(0);
                    if (StringUtils.hasText(userIdStr)) {
                        ctx.setUserId(Long.valueOf(userIdStr));
                    }
                }
            } catch (NumberFormatException ignored) {
            }
            UserLoginContext.set(ctx);
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception ex) {
        UserLoginContext.remove();
    }
}
