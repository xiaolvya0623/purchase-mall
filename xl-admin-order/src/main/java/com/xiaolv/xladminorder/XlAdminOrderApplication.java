package com.xiaolv.xladminorder;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@MapperScan("com.xiaolv.xladminorder.mapper")
@EnableFeignClients(basePackages = { "com.xiaolv.xlcommon.feign", "com.xiaolv.xladminorder.feign" })
public class XlAdminOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(XlAdminOrderApplication.class, args);
    }

}
