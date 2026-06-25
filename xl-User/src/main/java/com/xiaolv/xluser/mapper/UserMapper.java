package com.xiaolv.xluser.mapper;

import com.xiaolv.xluser.domain.po.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * 普通买家用户表 Mapper 接口
 * </p>
 *
 * @author xiaolv
 * @since 2026-06-17
 */



@Mapper
public interface UserMapper extends BaseMapper<User> {
}