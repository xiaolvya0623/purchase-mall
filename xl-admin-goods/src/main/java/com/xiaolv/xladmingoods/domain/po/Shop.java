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
 * 商铺表
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-24
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("shop")
public class Shop implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商铺id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 商铺名称
     */
    private String shopName;

    /**
     * 商铺封面图
     */
    private String shopImg;

    /**
     * 商铺地址
     */
    private String address;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 0停业 1营业
     */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;


}
