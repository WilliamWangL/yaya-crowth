package com.yaya.growth.rebate.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yaya.growth.rebate.UserRebate;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserRebateMapper extends BaseMapper<UserRebate> {

    @Select("""
            SELECT p.code
            FROM affiliate_order o
            JOIN affiliate_platform p ON p.id = o.platform_id
            WHERE o.id = #{orderId}
            """)
    String selectPlatformCode(@Param("orderId") Long orderId);

    @Select("SELECT o.order_amount FROM affiliate_order o WHERE o.id = #{orderId}")
    java.math.BigDecimal selectOrderAmount(@Param("orderId") Long orderId);
}
