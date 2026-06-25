package com.xiaolv.xlcommon.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        // 定义token鉴权头
        SecurityScheme scheme = new SecurityScheme()
                .name("gateway-token") // 和你拦截器header一致
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER);

        // 全局所有接口自动带上该header
        SecurityRequirement security = new SecurityRequirement().addList("gateway-token");

        return new OpenAPI()
                .info(new Info()
                        .title("商城API文档")
                        .version("1.0")
                        .description("前后端联调在线调试"))
                .addSecurityItem(security)
                .components(new io.swagger.v3.oas.models.Components().addSecuritySchemes("gateway-token", scheme));
    }
}