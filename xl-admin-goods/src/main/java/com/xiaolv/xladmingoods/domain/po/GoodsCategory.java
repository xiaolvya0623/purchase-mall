package com.xiaolv.xladmingoods.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 商品分类
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("goods_category")
public class GoodsCategory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 分类id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 父分类id 0一级分类
     */
    private Long parentId;

    /**
     * 所属商铺ID
     */
    private Long shopId;

    /**
     * 分类名称
     */
    private String categoryName;

    /**
     * 排序权重
     */
    private Integer sort;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;


}
