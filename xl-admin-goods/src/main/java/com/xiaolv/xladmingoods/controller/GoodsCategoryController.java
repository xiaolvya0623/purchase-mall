package com.xiaolv.xladmingoods.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaolv.xladmingoods.domain.po.Goods;
import com.xiaolv.xladmingoods.domain.po.GoodsCategory;
import com.xiaolv.xladmingoods.mapper.GoodsMapper;
import com.xiaolv.xladmingoods.service.IGoodsCategoryService;
import com.xiaolv.xlcommon.context.UserLoginContext;
import com.xiaolv.xlcommon.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/**
 * 商品分类商家后台控制器
 * 全部接口校验管理员商铺权限，禁止跨商铺操作分类
 */
@RestController
@RequestMapping("/admin/goods-category")
@RequiredArgsConstructor
public class GoodsCategoryController {
    private final IGoodsCategoryService categoryService;
    private final GoodsMapper goodsMapper;

    /**
     * 新增商品分类
     */
    @PostMapping
    @Operation(summary = "新增分类", description = "自动绑定当前登录管理员所属商铺，仅本店可见")
    public Result save(@RequestBody GoodsCategory category) {
        // 1. 获取当前登录商铺ID
        Long currentShopId = UserLoginContext.get().getCurrentShopId();

        // 2. 基础参数校验
        if (category == null || !StringUtils.hasText(category.getCategoryName())) {
            return Result.fail("分类名称不能为空");
        }
        if (category.getSort() != null && category.getSort() < 0) {
            return Result.fail("排序权重不能为负数");
        }
        // 父分类ID校验：0=一级分类，非0必须是本店存在的一级分类
        Long parentId = category.getParentId();
        if (parentId != null && parentId > 0) {
            GoodsCategory parentCategory = categoryService.getById(parentId);
            if (parentCategory == null) {
                return Result.fail("父分类不存在");
            }
        }

        // 3. 分类强制绑定当前店铺ID，防止前端篡改
        category.setShopId(currentShopId);
        boolean save = categoryService.save(category);
        return Result.ok(save);
    }

    /**
     * 修改商品分类
     */
    @PutMapping
    @Operation(summary = "修改分类", description = "仅允许操作本店创建的分类")
    public Result update(@RequestBody GoodsCategory category) {
        // 1. 参数校验
        if (category == null || category.getId() == null) {
            return Result.fail("分类ID不能为空");
        }
        if (StringUtils.hasText(category.getCategoryName()) && category.getCategoryName().length() > 50) {
            return Result.fail("分类名称长度不能超过50");
        }

        // 2. 校验商铺归属权限
        Long currentShopId = UserLoginContext.get().getCurrentShopId();
        boolean authPass = checkCategoryShopAuth(category.getId(), currentShopId);
        if (!authPass) {
            return Result.fail("权限不足，无法操作其他商铺分类");
        }

        // 强制shopId不变，防止篡改跨店铺
        category.setShopId(currentShopId);
        boolean update = categoryService.updateById(category);
        return Result.ok(update);
    }

    /**
     * 删除分类
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除分类", description = "1.仅本店分类可删除 2.分类下存在商品禁止删除")
    public Result delete(@PathVariable Long id) {
        // 1. 参数校验
        if (id == null) {
            return Result.fail("分类ID不能为空");
        }
        Long currentShopId = UserLoginContext.get().getCurrentShopId();

        // 2. 商铺权限校验
        boolean authPass = checkCategoryShopAuth(id, currentShopId);
        if (!authPass) {
            return Result.fail("权限不足，无法操作其他商铺分类");
        }

        // 3. 校验该分类下是否存在商品，有商品禁止删除
        long goodsCount = goodsMapper.selectCount(
                new LambdaQueryWrapper<Goods>().eq(Goods::getCategoryId, id)
        );
        if (goodsCount > 0) {
            return Result.fail("该分类下存在商品，禁止删除");
        }

        boolean remove = categoryService.removeById(id);
        return Result.ok(remove);
    }

    // ==================== 公共权限校验工具 ====================
    /**
     * 校验当前商铺是否拥有该分类操作权限
     * @param categoryId 分类ID
     * @param operateShopId 当前登录商铺ID
     * @return true=本店分类，允许操作
     */
    private boolean checkCategoryShopAuth(Long categoryId, Long operateShopId) {
        GoodsCategory dbCategory = categoryService.getById(categoryId);
        if (dbCategory == null) {
            throw new RuntimeException("分类不存在");
        }
        return operateShopId.equals(dbCategory.getShopId());
    }
}