package com.xiaolv.xlgateway.filter;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@Order(-1)
public class AuthorizeFliter implements GlobalFilter {

    private static final List<String> WHITE_PREFIX = Arrays.asList(
            "/api/user/login",
            "/api/user/register",
            "/api/user/sendCode",
            "/api/user/logout",
            "/api/goods/list",
            "/api/goods/",
            "/api/goods-category/",
            "/api/shop/list",
            "/api/shop/",
            "/api/seckill/list",
            "/api/seckill/",
            "/captcha/",
            "/upload",
            "/admin/user/login",
            "/admin/user/register",
            "/admin/user/sendCode",
            "/admin/shop/login",
            "/admin/shop/register",
            "/admin/shop/sendCode");

    private static final String USER_LOGIN_PREFIX = "login:user:";
    private static final String ADMIN_LOGIN_PREFIX = "login:admin:";
    // token续期30分钟
    private static final long TOKEN_REFRESH_MIN = 30;

    private final ReactiveStringRedisTemplate reactiveRedisTemplate;

    // 管理员登录存储实体
    @Getter
    static class AdminLoginInfo {
        // getter/setter
        private String adminId;
        private String roleId;
        private String shopId;

        public void setAdminId(String adminId) {
            this.adminId = adminId;
        }

        public void setRoleId(String roleId) {
            this.roleId = roleId;
        }

        public void setShopId(String shopId) {
            this.shopId = shopId;
        }
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();
        String path = request.getPath().value();
        boolean isAdminPath = path.startsWith("/admin/");

        // 白名单前缀匹配放行（公开浏览 + 登录注册验证码 + 商家登录）
        for (String prefix : WHITE_PREFIX) {
            if (path.startsWith(prefix)) {
                return chain.filter(exchange);
            }
        }

        String token = request.getHeaders().getFirst("gateway-token");
        String testMockUid = request.getHeaders().getFirst("mock-user-id");
        // 压测mock
        if (StrUtil.isNotBlank(testMockUid)) {
            String mockShopId = request.getHeaders().getFirst("mock-shop-id");
            ServerHttpRequest.Builder reqBuilder = request.mutate()
                    .header("mock-user-id", testMockUid)
                    .header("is-admin", "0");
            if (StrUtil.isNotBlank(mockShopId)) {
                reqBuilder.header("mock-shop-id", mockShopId);
            }
            ServerHttpRequest newReq = reqBuilder.build();
            return chain.filter(exchange.mutate().request(newReq).build());
        }

        if (StrUtil.isBlank(token)) {
            return write401Response(response, "未携带登录凭证gateway-token，请先登录");
        }

        // 并行查询两种token缓存
        Mono<String> adminInfoMono = reactiveRedisTemplate.opsForValue().get(ADMIN_LOGIN_PREFIX + token);
        Mono<String> userIdMono = reactiveRedisTemplate.opsForValue().get(USER_LOGIN_PREFIX + token);

        return Mono.zip(adminInfoMono, userIdMono)
                .flatMap(tuple -> {
                    String adminJson = tuple.getT1();
                    String loginUserId = tuple.getT2();
                    boolean hasAdminToken = StrUtil.isNotBlank(adminJson);
                    boolean hasUserToken = StrUtil.isNotBlank(loginUserId);

                    // ========== 商家后台/admin 分支 ==========
                    if (isAdminPath) {
                        if (!hasAdminToken) {
                            if (hasUserToken) {
                                return write401Response(response, "当前为普通买家账号，无后台管理访问权限");
                            } else {
                                return write401Response(response, "登录已过期，请重新登录");
                            }
                        }
                        // 解析管理员完整信息 adminId / roleId / shopId
                        AdminLoginInfo adminInfo = JSON.parseObject(adminJson, AdminLoginInfo.class);
                        String adminKey = ADMIN_LOGIN_PREFIX + token;
                        // 续期token
                        return reactiveRedisTemplate.expire(adminKey, Duration.ofMinutes(TOKEN_REFRESH_MIN))
                                .then(Mono.just(exchange))
                                .map(ex -> {
                                    ServerHttpRequest newReq = ex.getRequest().mutate()
                                            .header("gateway-token", token)
                                            .header("is-admin", "1")
                                            .header("admin-id", adminInfo.getAdminId())
                                            .header("role-id", adminInfo.getRoleId())
                                            .header("shop-id", adminInfo.getShopId()) // 新增商铺ID透传头
                                            .build();
                                    return ex.mutate().request(newReq).build();
                                })
                                .flatMap(chain::filter);
                    }
                    // ========== 用户前台/api 分支 ==========
                    else {
                        if (!hasUserToken) {
                            if (hasAdminToken) {
                                return write401Response(response, "商家管理员账号禁止访问用户前台业务");
                            } else {
                                return write401Response(response, "登录已过期，请重新登录");
                            }
                        }
                        String userKey = USER_LOGIN_PREFIX + token;
                        return reactiveRedisTemplate.expire(userKey, Duration.ofMinutes(TOKEN_REFRESH_MIN))
                                .then(Mono.just(exchange))
                                .map(ex -> {
                                    ServerHttpRequest newReq = ex.getRequest().mutate()
                                            .header("gateway-token", token)
                                            .header("is-admin", "0")
                                            .header("user-id", loginUserId)
                                            .build();
                                    return ex.mutate().request(newReq).build();
                                })
                                .flatMap(chain::filter);
                    }
                });
    }

    /** 统一401响应 */
    private Mono<Void> write401Response(ServerHttpResponse response, String msg) {
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add("Content-Type", "application/json;charset=UTF-8");
        String json = "{\"success\":false,\"errorMsg\":\"" + msg + "\",\"data\":null}";
        return response.writeWith(Mono.just(response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8))));
    }
}