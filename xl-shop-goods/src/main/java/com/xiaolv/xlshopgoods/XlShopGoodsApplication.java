package com.xiaolv.xlshopgoods;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class XlShopGoodsApplication {

	public static void main(String[] args) {
		SpringApplication.run(XlShopGoodsApplication.class, args);
	}

}
