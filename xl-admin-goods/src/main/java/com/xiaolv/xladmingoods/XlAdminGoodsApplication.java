package com.xiaolv.xladmingoods;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.xiaolv.xladmingoods.mapper")
public class XlAdminGoodsApplication {

	public static void main(String[] args) {
		SpringApplication.run(XlAdminGoodsApplication.class, args);
	}

}
