package com.xiaolv.xlorder;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients(basePackages = {"com.xiaolv.xlcommon.feign", "com.xiaolv.xlorder.feign"})
@MapperScan("com.xiaolv.xlorder.mapper")
public class XlOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(XlOrderApplication.class, args);
    }

}
