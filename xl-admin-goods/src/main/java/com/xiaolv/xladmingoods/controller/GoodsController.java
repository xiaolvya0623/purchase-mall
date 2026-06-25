package com.xiaolv.xladmingoods.controller;

import com.xiaolv.xlcommon.context.UserLoginContext;
import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xladmingoods.domain.po.Goods;
import com.xiaolv.xladmingoods.service.IGoodsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/goods")
@RequiredArgsConstructor
@Tag(name = "商家后台商品管理接口", description = "商品新增/编辑/秒杀库存预热/缓存清理")
public class GoodsController {

    private final IGoodsService goodsService;

    /**
     * 新增商品
     */
    @PostMapping
    @Operation(summary = "新增商品")
    public Result saveGoods(@RequestBody Goods goods) {
        // 获取当前登录管理员所属商铺ID，后续service可做数据隔离校验
        Long shopId = UserLoginContext.get().getCurrentShopId();
        goods.setShopId(shopId);
        Boolean success = goodsService.saveGoods(goods);
        return Result.ok(success);
    }

    /**
     * 修改商品
     */
    @PutMapping
    @Operation(summary = "编辑商品")
    public Result updateGoods(@RequestBody Goods goods) {
        // 绑定当前操作商铺，服务层校验商品归属
        Long shopId = UserLoginContext.get().getCurrentShopId();
        goods.setShopId(shopId);
        Boolean success = goodsService.updateGoods(goods);
        return Result.ok(success);
    }

    /**
     * 秒杀库存预热接口（仅本店管理员可操作）
     */
    @PostMapping("/seckill/init/{goodsId}")
    @Operation(summary = "秒杀库存预热，同步库存到Redis")
    public Result initSeckillStock(@PathVariable Long goodsId) {
        // UserLoginContext 由 AuthLoginInterceptor 从网关透传的 shop-id/admin-id 请求头自动注入
        // service内部会校验该goods归属shopId == 当前登录shopId，防止越权
        goodsService.initSeckillStock(goodsId);
        return Result.ok(null);
    }

    /**
     * 清除商品秒杀Redis缓存
     */
    @DeleteMapping("/seckill/cache/{goodsId}")
    @Operation(summary = "清除商品秒杀库存缓存")
    public Result clearSeckillCache(@PathVariable Long goodsId) {
        goodsService.clearSeckillCache(goodsId);
        return Result.ok(null);
    }

    /**
     * 根据ID查询单商品（商家后台详情）
     */
    @GetMapping("/{goodsId}")
    @Operation(summary = "根据商品ID查询详情")
    public Result getGoodsById(@PathVariable Long goodsId) {
        Goods goods = goodsService.getById(goodsId);
        return Result.ok(goods);
    }
}