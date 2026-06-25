package com.xiaolv.xladmingoods.config.config;

import com.xiaolv.xlcommon.Interceptor.AuthLoginInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
public class WebConfig implements WebMvcConfigurer {

    // 将拦截器注册为Spring Bean
    @Bean
    public AuthLoginInterceptor authLoginInterceptor(){
        return new AuthLoginInterceptor();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注入容器中的拦截器实例
        registry.addInterceptor(authLoginInterceptor())
                .addPathPatterns("/**");
    }
}