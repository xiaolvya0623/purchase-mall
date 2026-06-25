package com.xiaolv.xlshopgoods.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiaolv.xlcommon.result.Result;
import com.xiaolv.xlshopgoods.domain.dto.GoodsQueryDTO;
import com.xiaolv.xlshopgoods.domain.po.Goods;
import com.xiaolv.xlshopgoods.service.IGoodsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 商品表 前端控制器
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-20
 */
@RestController
@RequestMapping("/api/goods")
@RequiredArgsConstructor
@Tag(name = "商品模块", description = "C端商品查询、分页、库存操作接口")
    public class GoodsController {

        private final IGoodsService goodsService;

        /** 根据id获取商品详情 */
        @GetMapping("/{id}")
        @Operation(summary = "根据ID获取商品详情")
        public Result getById(@PathVariable Long id) {
            Goods goods = goodsService.getGoodsById(id);
            return Result.ok(goods);
        }

        /** 商品分页列表 */
        @GetMapping("/list")
        @Operation(description = "商品分页列表，支持商铺、分类、名称、上下架筛选")
        public Result list(GoodsQueryDTO queryDTO) {
            Page<Goods> page = goodsService.pageGoods(queryDTO);
            return Result.ok(page);
        }



    }

