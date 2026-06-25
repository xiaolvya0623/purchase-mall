package com.xiaolv.xlcommon.feign;
import com.xiaolv.xlcommon.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient("xl-shop-goods")
public interface SeckillFeignClient {
    @PostMapping("/api/seckill/refund")
    Result seckillRefund(@RequestParam("goodsId") Long goodsId, @RequestParam("userId") Long userId);
}