package com.xiaolv.xlcommon.feign;

import com.xiaolv.xlcommon.context.UserLoginContext;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.stereotype.Component;

/**
 * Feign远程调用自动透传登录上下文拦截器
 * 发起feign调用时，自动把ThreadLocal中的登录身份塞入请求头传给下游微服务
 * 对齐网关下发标准header：gateway-token、is-admin、user-id/admin-id/role-id/shop-id
 */
@Component
public class FeignTokenTransInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        UserLoginContext context = UserLoginContext.get();
        // 当前线程无登录上下文，不填充任何头
        if (context == null) {
            return;
        }

        // 通用基础头统一透传
        template.header("gateway-token", context.getToken());
        template.header("is-admin", context.getIsAdmin().toString());

        // B端管理员分支：admin-id、role-id、shop-id
        if (context.isAdmin()) {
            template.header("admin-id", context.getCurrentAdminId().toString());
            template.header("role-id", context.getCurrentRoleId().toString());
            template.header("shop-id", context.getCurrentShopId().toString());
        } else {
            // C端买家分支：user-id
            template.header("user-id", context.getCurrentUserId().toString());
        }
    }
}