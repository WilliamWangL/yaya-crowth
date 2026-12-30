package com.yaya.growth.admin.mapper;

import com.yaya.growth.admin.DailyCount;
import com.yaya.growth.admin.StatusAmount;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理端只读统计查询，避免为看板引入额外聚合表。
 */
public interface AdminStatsMapper {

    @Select("SELECT COUNT(*) FROM sys_user")
    long countUsers();

    @Select("SELECT COUNT(*) FROM baby_profile WHERE deleted = 0")
    long countBabies();

    @Select("SELECT COUNT(*) FROM baby_growth_record")
    long countGrowthRecords();

    @Select("SELECT COUNT(*) FROM affiliate_click WHERE status = 'READY' AND created_at >= #{from}")
    long countClicksSince(@Param("from") LocalDateTime from);

    @Select("""
            SELECT COUNT(*) FROM (
              SELECT user_id FROM affiliate_click WHERE status = 'READY' AND created_at >= #{from}
              UNION
              SELECT b.user_id FROM baby_growth_record r
              JOIN baby_profile b ON b.id = r.baby_id
              WHERE r.created_at >= #{from}
            ) active_users
            """)
    long countActiveUsersSince(@Param("from") LocalDateTime from);

    @Select("""
            SELECT COALESCE(SUM(commission_amount), 0)
            FROM affiliate_order
            WHERE status IN ('CONFIRMED', 'SETTLED') AND ordered_at >= #{from}
            """)
    BigDecimal sumCommissionSince(@Param("from") LocalDateTime from);

    @Select("SELECT COUNT(*) FROM user_withdraw WHERE status IN ('REVIEWING', 'REVIEWED', 'APPROVED')")
    long countPendingWithdrawals();

    @Select("SELECT COALESCE(SUM(amount), 0) FROM user_withdraw WHERE status = 'PAID' AND paid_at >= #{from}")
    BigDecimal sumPaidSince(@Param("from") LocalDateTime from);

    @Select("SELECT COUNT(*) FROM food_recipe WHERE status = 'PENDING_REVIEW'")
    long countPendingRecipes();

    @Select("SELECT COUNT(*) FROM food_recipe WHERE status = 'NEEDS_INFO'")
    long countNeedsInfoRecipes();

    @Select("SELECT COUNT(*) FROM product_info WHERE status = 'ON_SHELF'")
    long countOnShelfProducts();

    @Select("SELECT COUNT(*) FROM product_info WHERE status = 'PENDING_REVIEW'")
    long countPendingProducts();

    @Select("SELECT COUNT(*) FROM affiliate_order WHERE user_id = 0")
    long countUnattributedOrders();

    @Select("""
            SELECT DATE(measured_at) AS day, COUNT(*) AS total
            FROM baby_growth_record
            WHERE measured_at >= #{since}
            GROUP BY DATE(measured_at)
            """)
    List<DailyCount> selectGrowthByDay(@Param("since") LocalDate since);

    @Select("""
            SELECT DATE(created_at) AS day, COUNT(*) AS total
            FROM affiliate_click
            WHERE status = 'READY' AND created_at >= #{since}
            GROUP BY DATE(created_at)
            """)
    List<DailyCount> selectClicksByDay(@Param("since") LocalDate since);

    @Select("""
            SELECT DATE(ordered_at) AS day, COUNT(*) AS total
            FROM affiliate_order
            WHERE ordered_at >= #{since}
            GROUP BY DATE(ordered_at)
            """)
    List<DailyCount> selectOrdersByDay(@Param("since") LocalDate since);

    @Select("SELECT status, COALESCE(SUM(amount), 0) AS amount FROM user_rebate GROUP BY status")
    List<StatusAmount> selectRebateDistribution();
}
