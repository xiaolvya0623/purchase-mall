package com.xiaolv.xladmingoods.controller;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaolv.xladmingoods.domain.po.Shop;
import com.xiaolv.xladmingoods.domain.po.ShopAccountShop;
import com.xiaolv.xladmingoods.service.IShopAccountShopService;
import com.xiaolv.xladmingoods.service.IShopService;
import com.xiaolv.xlcommon.context.UserLoginContext;
import com.xiaolv.xlcommon.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/shop")
@RequiredArgsConstructor
public class ShopController {
    private final IShopService shopService;
    private final IShopAccountShopService relService;

    /**
     * 新增商铺，自动绑定当前登录商家账号
     */
    @PostMapping
    @Operation(summary = "新增商铺，自动绑定当前登录商家账号")
    public Result save(@RequestBody Shop shop) {
        // 1. 入参基础校验
        if (shop == null || !StringUtils.hasText(shop.getShopName())) {
            return Result.fail("商铺名称不能为空");
        }
        // 2. 获取当前登录管理员账号ID
        Long loginAccountId = UserLoginContext.get().getCurrentAdminId();

        // 3. 新增商铺
        boolean save = shopService.save(shop);
        if (!save) {
            return Result.fail("商铺新增失败");
        }
        // 4. 建立账号与商铺绑定关系
        ShopAccountShop rel = new ShopAccountShop();
        rel.setAccountId(loginAccountId);
        rel.setShopId(shop.getId());
        relService.save(rel);
        return Result.ok(true);
    }

    /**
     * 修改商铺，仅允许已绑定该商铺的商家操作
     */
    @PutMapping
    @Operation(summary = "修改商铺，仅允许已绑定该商铺的商家操作")
    public Result update(@RequestBody Shop shop) {
        // 1. 入参校验
        if (shop == null || shop.getId() == null) {
            return Result.fail("商铺ID不能为空");
        }
        if (StringUtils.hasText(shop.getShopName()) && shop.getShopName().length() > 50) {
            return Result.fail("商铺名称长度不能超过50");
        }

        Long loginAccountId = UserLoginContext.get().getCurrentAdminId();
        Long targetShopId = shop.getId();

        // 2. 校验当前账号是否绑定该商铺
        boolean bindExist = checkAccountBindShop(loginAccountId, targetShopId);
        if (!bindExist) {
            return Result.fail("权限不足，你未绑定该商铺，无法编辑");
        }

        // 3. 校验商铺是否存在
        Shop dbShop = shopService.getById(targetShopId);
        if (dbShop == null) {
            return Result.fail("商铺不存在");
        }

        boolean update = shopService.updateById(shop);
        return Result.ok(update);
    }

    /**
     * 删除商铺，仅允许已绑定该商铺的商家操作
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除商铺，仅允许已绑定该商铺的商家操作")
    public Result delete(@PathVariable Long id) {
        // 1. 参数校验
        if (id == null) {
            return Result.fail("商铺ID不能为空");
        }
        Long loginAccountId = UserLoginContext.get().getCurrentAdminId();

        // 2. 绑定关系校验
        boolean bindExist = checkAccountBindShop(loginAccountId, id);
        if (!bindExist) {
            return Result.fail("权限不足，你未绑定该商铺，无法删除");
        }

        // 3. 判断商铺是否存在
        Shop targetShop = shopService.getById(id);
        if (targetShop == null) {
            return Result.fail("商铺不存在");
        }

        // 4. 删除商铺 + 删除绑定关联
        boolean remove = shopService.removeById(id);
        if (remove) {
            relService.remove(
                    new LambdaQueryWrapper<ShopAccountShop>()
                            .eq(ShopAccountShop::getShopId, id)
            );
        }
        return Result.ok(remove);
    }

    /**
     * 查询当前商家绑定的所有商铺
     */
    @GetMapping("/own/list")
    @Operation(summary = "查询当前登录账号绑定的全部商铺")
    public Result ownShopList() {
        Long loginAccountId = UserLoginContext.get().getCurrentAdminId();
        List<ShopAccountShop> relList = relService.lambdaQuery()
                .eq(ShopAccountShop::getAccountId, loginAccountId)
                .list();

        if (CollUtil.isEmpty(relList)) {
            return Result.ok(Collections.emptyList());
        }

        List<Long> shopIdList = relList.stream()
                .map(ShopAccountShop::getShopId)
                .collect(Collectors.toList());
        List<Shop> shopList = shopService.listByIds(shopIdList);
        return Result.ok(shopList);
    }

    // ==================== 抽取公共校验方法 ====================
    /**
     * 校验当前账号是否绑定指定商铺
     * @param accountId 登录管理员账号
     * @param shopId 商铺ID
     * @return true=已绑定 false=未绑定
     */
    private boolean checkAccountBindShop(Long accountId, Long shopId) {
        long count = relService.count(
                new LambdaQueryWrapper<ShopAccountShop>()
                        .eq(ShopAccountShop::getAccountId, accountId)
                        .eq(ShopAccountShop::getShopId, shopId)
        );
        return count > 0;
    }
}