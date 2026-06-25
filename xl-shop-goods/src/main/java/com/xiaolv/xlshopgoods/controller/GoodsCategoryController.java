package com.xiaolv.xlshopgoods.controller;

import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xlshopgoods.domain.po.GoodsCategory;
import com.xiaolv.xlshopgoods.service.IGoodsCategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/goods-category")
@RequiredArgsConstructor
@Tag(name = "商品分类模块")
public class GoodsCategoryController {
    private final IGoodsCategoryService categoryService;

    @GetMapping("/list")
    @Operation(summary = "查询全部分类")
    public Result listAll() {
        List<GoodsCategory> list = categoryService.list();
        return Result.ok(list);
    }

    @GetMapping("/{id}")
    @Operation(summary = "根据id查询分类")
    public Result getById(@PathVariable Long id) {
        GoodsCategory category = categoryService.getById(id);
        return Result.ok(category);
    }

    @PostMapping
    @Operation(summary = "新增分类")
    public Result save(@RequestBody GoodsCategory category) {
        boolean save = categoryService.save(category);
        return Result.ok(save);
    }

    @PutMapping
    @Operation(summary = "修改分类")
    public Result update(@RequestBody GoodsCategory category) {
        boolean update = categoryService.updateById(category);
        return Result.ok(update);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除分类")
    public Result delete(@PathVariable Long id) {
        boolean remove = categoryService.removeById(id);
        return Result.ok(remove);
    }
}