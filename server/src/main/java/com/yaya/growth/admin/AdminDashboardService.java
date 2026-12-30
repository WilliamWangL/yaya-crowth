package com.yaya.growth.admin;

import com.yaya.growth.admin.mapper.AdminStatsMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminDashboardService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final AdminStatsMapper statsMapper;

    public AdminDashboardService(AdminStatsMapper statsMapper) {
        this.statsMapper = statsMapper;
    }

    public DashboardView dashboard() {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate since = today.minusDays(6);
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();

        Map<LocalDate, Long> growth = toMap(statsMapper.selectGrowthByDay(since));
        Map<LocalDate, Long> clicks = toMap(statsMapper.selectClicksByDay(since));
        Map<LocalDate, Long> orders = toMap(statsMapper.selectOrdersByDay(since));
        List<TrendPoint> trend = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = since.plusDays(i);
            trend.add(new TrendPoint(day.toString(), growth.getOrDefault(day, 0L),
                    clicks.getOrDefault(day, 0L), orders.getOrDefault(day, 0L)));
        }

        Stats stats = new Stats(
                statsMapper.countUsers(),
                statsMapper.countBabies(),
                statsMapper.countGrowthRecords(),
                statsMapper.countActiveUsersSince(todayStart),
                statsMapper.countClicksSince(todayStart),
                nz(statsMapper.sumCommissionSince(monthStart)),
                nz(statsMapper.sumPaidSince(todayStart)),
                statsMapper.countPendingRecipes(),
                statsMapper.countNeedsInfoRecipes(),
                statsMapper.countPendingProducts(),
                statsMapper.countPendingWithdrawals(),
                statsMapper.countUnattributedOrders(),
                statsMapper.countOnShelfProducts());
        return new DashboardView(stats, trend, statsMapper.selectRebateDistribution(),
                LocalDateTime.now(ZONE));
    }

    private Map<LocalDate, Long> toMap(List<DailyCount> rows) {
        Map<LocalDate, Long> map = new HashMap<>();
        for (DailyCount row : rows) {
            if (row.getDay() != null) {
                map.put(row.getDay(), row.getTotal());
            }
        }
        return map;
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public record DashboardView(Stats stats, List<TrendPoint> trend,
                                List<StatusAmount> rebateDistribution, LocalDateTime generatedAt) {
    }

    public record Stats(long userCount, long babyCount, long growthCount, long activeUsersToday,
                        long clickToday, BigDecimal monthCommission, BigDecimal paidToday,
                        long pendingRecipes, long needsInfoRecipes, long pendingProducts,
                        long pendingWithdrawals, long unattributedOrders, long onShelfProducts) {
    }

    public record TrendPoint(String date, long growth, long clicks, long orders) {
    }
}
