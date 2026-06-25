package com.xiaolv.xlshopgoods.controller;

import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xlshopgoods.domain.po.Shop;
import com.xiaolv.xlshopgoods.service.IShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user/shop")
@RequiredArgsConstructor
@Tag(name = "商铺模块")
public class ShopController {
    private final IShopService shopService;

    @GetMapping("/list")
    @Operation(summary = "查询全部商铺")
    public Result listAll() {
        List<Shop> list = shopService.list();
        return Result.ok(list);
    }

    @GetMapping("/{id}")
    @Operation(summary = "根据id查询商铺")
    public Result getById(@PathVariable Long id) {
        Shop shop = shopService.getById(id);
        return Result.ok(shop);
    }


}