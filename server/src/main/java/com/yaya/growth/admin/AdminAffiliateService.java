package com.yaya.growth.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yaya.growth.audit.AuditService;
import com.yaya.growth.admin.mapper.AdminStatsMapper;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.product.AffiliateOrder;
import com.yaya.growth.product.AffiliatePlatform;
import com.yaya.growth.product.mapper.AffiliateOrderMapper;
import com.yaya.growth.product.mapper.AffiliatePlatformMapper;
import com.yaya.growth.rebate.UserRebate;
import com.yaya.growth.rebate.UserWallet;
import com.yaya.growth.rebate.UserWalletLog;
import com.yaya.growth.rebate.mapper.UserRebateMapper;
import com.yaya.growth.rebate.mapper.UserWalletLogMapper;
import com.yaya.growth.rebate.mapper.UserWalletMapper;
import com.yaya.growth.security.CurrentAdmin;
import com.yaya.growth.user.SysUser;
import com.yaya.growth.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminAffiliateService {

    private static final Set<String> REBATE_STATUSES = Set.of(
            "ESTIMATED", "PENDING", "CONFIRMED", "SETTLED", "WITHDRAWING", "PAID", "INVALID", "REVERSED");

    private final AffiliateOrderMapper orderMapper;
    private final AffiliatePlatformMapper platformMapper;
    private final UserRebateMapper rebateMapper;
    private final UserWalletMapper walletMapper;
    private final UserWalletLogMapper walletLogMapper;
    private final SysUserMapper userMapper;
    private final AdminStatsMapper statsMapper;
    private final AuditService auditService;

    public AdminAffiliateService(AffiliateOrderMapper orderMapper,
                                 AffiliatePlatformMapper platformMapper,
                                 UserRebateMapper rebateMapper,
                                 UserWalletMapper walletMapper,
                                 UserWalletLogMapper walletLogMapper,
                                 SysUserMapper userMapper,
                                 AdminStatsMapper statsMapper,
                                 AuditService auditService) {
        this.orderMapper = orderMapper;
        this.platformMapper = platformMapper;
        this.rebateMapper = rebateMapper;
        this.walletMapper = walletMapper;
        this.walletLogMapper = walletLogMapper;
        this.userMapper = userMapper;
        this.statsMapper = statsMapper;
        this.auditService = auditService;
    }

    public PageResult<OrderRow> orders(String platformCode, String status, String q, int page, int pageSize) {
        Map<Long, AffiliatePlatform> platforms = platformMap();
        var query = Wrappers.<AffiliateOrder>lambdaQuery()
                .orderByDesc(AffiliateOrder::getOrderedAt)
                .orderByDesc(AffiliateOrder::getId);
        if (platformCode != null && !platformCode.isBlank() && !"ALL".equalsIgnoreCase(platformCode)) {
            AffiliatePlatform platform = platformMapper.selectOne(Wrappers.<AffiliatePlatform>lambdaQuery()
                    .eq(AffiliatePlatform::getCode, platformCode.trim().toUpperCase()));
            if (platform == null) {
                return PageResult.of(List.of(), page, pageSize, 0);
            }
            query.eq(AffiliateOrder::getPlatformId, platform.getId());
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            query.eq(AffiliateOrder::getStatus, status.trim().toUpperCase());
        }
        if (q != null && !q.isBlank()) {
            String keyword = q.trim();
            query.and(wrapper -> wrapper.like(AffiliateOrder::getPlatformOrderId, keyword)
                    .or().like(AffiliateOrder::getTitle, keyword));
        }
        IPage<AffiliateOrder> result = orderMapper.selectPage(new Page<>(page, pageSize), query);
        List<AffiliateOrder> records = result.getRecords();
        Map<Long, SysUser> users = usersOf(records);
        Map<String, UserRebate> rebates = rebatesOf(records);
        List<OrderRow> rows = records.stream()
                .map(order -> toOrderRow(order, platforms.get(order.getPlatformId()),
                        order.getUserId() == null ? null : users.get(order.getUserId()),
                        rebates.get(order.getPlatformOrderId())))
                .toList();
        return PageResult.of(rows, result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public OrderRow attribute(long orderId, long userId, BigDecimal rebateAmount) {
        AffiliateOrder order = requireOrder(orderId);
        if (order.getUserId() != null && order.getUserId() != 0) {
            throw BizException.conflict("订单已完成归因，如需调整请走冲正流程");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.badRequest("用户不存在");
        }
        if (!Set.of("PENDING", "CONFIRMED").contains(order.getStatus())) {
            throw BizException.conflict("当前订单状态不允许人工匹配");
        }
        order.setUserId(userId);
        orderMapper.updateById(order);

        BigDecimal amount = rebateAmount == null
                ? nz(order.getCommissionAmount()).abs().setScale(2, RoundingMode.HALF_UP)
                : rebateAmount.setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw BizException.badRequest("返利金额需大于 0");
        }
        UserRebate rebate = new UserRebate();
        rebate.setUserId(userId);
        rebate.setOrderId(order.getId());
        rebate.setPlatformOrderId(order.getPlatformOrderId());
        rebate.setTitle(order.getTitle());
        rebate.setAmount(amount);
        rebate.setStatus("PENDING");
        rebateMapper.insert(rebate);

        UserWallet wallet = lockWallet(userId);
        wallet.setPendingAmount(nz(wallet.getPendingAmount()).add(amount).setScale(2, RoundingMode.HALF_UP));
        walletMapper.updateById(wallet);
        writeLog(userId, order.getPlatformOrderId(), "REBATE_ATTRIBUTED", amount,
                wallet, "人工匹配订单，返利计入待确认");
        auditService.record(CurrentAdmin.id(), "ORDER_ATTRIBUTE", "affiliate_order",
                String.valueOf(orderId), "userId=" + userId + "; amount=" + amount.toPlainString());
        return toOrderRow(order, platformMapper.selectById(order.getPlatformId()), user, rebate);
    }

    @Transactional
    public OrderRow reverse(long orderId, String reason) {
        AffiliateOrder order = requireOrder(orderId);
        if (Set.of("REVERSED", "INVALID").contains(order.getStatus())) {
            throw BizException.conflict("订单已冲正或失效，无需重复操作");
        }
        UserRebate rebate = rebateMapper.selectOne(Wrappers.<UserRebate>lambdaQuery()
                .eq(UserRebate::getOrderId, orderId)
                .last("LIMIT 1"));
        if (rebate != null && !Set.of("ESTIMATED", "PENDING", "CONFIRMED").contains(rebate.getStatus())) {
            throw BizException.conflict("已结算或提现中的返利请走财务冲正流程");
        }
        if (rebate != null) {
            rebate.setStatus("REVERSED");
            rebateMapper.updateById(rebate);
            BigDecimal amount = nz(rebate.getAmount());
            if (amount.compareTo(BigDecimal.ZERO) > 0) {
                UserWallet wallet = lockWallet(rebate.getUserId());
                BigDecimal pending = nz(wallet.getPendingAmount()).subtract(amount).max(BigDecimal.ZERO);
                wallet.setPendingAmount(pending.setScale(2, RoundingMode.HALF_UP));
                walletMapper.updateById(wallet);
                writeLog(rebate.getUserId(), order.getPlatformOrderId(), "REBATE_REVERSE",
                        amount.negate(), wallet, "订单冲正，返利扣回");
            }
        }
        order.setStatus("REVERSED");
        orderMapper.updateById(order);
        auditService.record(CurrentAdmin.id(), "ORDER_REVERSE", "affiliate_order",
                String.valueOf(orderId), "reason=" + (reason == null ? "" : reason));
        SysUser user = order.getUserId() == null ? null : userMapper.selectById(order.getUserId());
        return toOrderRow(order, platformMapper.selectById(order.getPlatformId()), user, rebate);
    }

    public PageResult<RebateRow> rebates(String status, String q, int page, int pageSize) {
        var query = Wrappers.<UserRebate>lambdaQuery()
                .orderByDesc(UserRebate::getCreatedAt)
                .orderByDesc(UserRebate::getId);
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            String normalized = status.trim().toUpperCase();
            if (!REBATE_STATUSES.contains(normalized)) {
                throw BizException.badRequest("返利状态不合法");
            }
            query.eq(UserRebate::getStatus, normalized);
        }
        if (q != null && !q.isBlank()) {
            String keyword = q.trim();
            query.and(wrapper -> wrapper.like(UserRebate::getTitle, keyword)
                    .or().like(UserRebate::getPlatformOrderId, keyword));
        }
        IPage<UserRebate> result = rebateMapper.selectPage(new Page<>(page, pageSize), query);
        List<UserRebate> records = result.getRecords();
        List<Long> userIds = records.stream()
                .map(UserRebate::getUserId).filter(Objects::nonNull).distinct().toList();
        Map<Long, SysUser> users = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        List<RebateRow> rows = records.stream().map(rebate -> {
            SysUser user = rebate.getUserId() == null ? null : users.get(rebate.getUserId());
            String platformCode = rebate.getOrderId() == null ? null
                    : rebateMapper.selectPlatformCode(rebate.getOrderId());
            BigDecimal orderAmount = rebate.getOrderId() == null ? null
                    : rebateMapper.selectOrderAmount(rebate.getOrderId());
            return new RebateRow(rebate.getId(), rebate.getUserId(),
                    user == null ? null : user.getNickname(), platformCode,
                    rebate.getPlatformOrderId(), rebate.getTitle(), orderAmount, rebate.getAmount(),
                    rebate.getStatus(), rebate.getAvailableAt(), rebate.getCreatedAt());
        }).toList();
        return PageResult.of(rows, result.getCurrent(), result.getSize(), result.getTotal());
    }

    public List<StatusAmount> rebateSummary() {
        return statsMapper.selectRebateDistribution();
    }

    private Map<Long, AffiliatePlatform> platformMap() {
        return platformMapper.selectList(null).stream()
                .collect(Collectors.toMap(AffiliatePlatform::getId, Function.identity()));
    }

    private Map<Long, SysUser> usersOf(List<AffiliateOrder> orders) {
        List<Long> ids = orders.stream().map(AffiliateOrder::getUserId)
                .filter(id -> id != null && id > 0).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
    }

    private Map<String, UserRebate> rebatesOf(List<AffiliateOrder> orders) {
        List<String> ids = orders.stream().map(AffiliateOrder::getPlatformOrderId)
                .filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return rebateMapper.selectList(Wrappers.<UserRebate>lambdaQuery()
                        .in(UserRebate::getPlatformOrderId, ids))
                .stream().collect(Collectors.toMap(UserRebate::getPlatformOrderId,
                        Function.identity(), (first, ignored) -> first));
    }

    private OrderRow toOrderRow(AffiliateOrder order, AffiliatePlatform platform,
                                SysUser user, UserRebate rebate) {
        boolean unattributed = order.getUserId() == null || order.getUserId() == 0;
        return new OrderRow(order.getId(), order.getPlatformOrderId(),
                platform == null ? null : platform.getCode(),
                platform == null ? null : platform.getName(),
                order.getTitle(), order.getUserId(), user == null ? null : user.getNickname(),
                order.getOrderAmount(), order.getCommissionAmount(),
                rebate == null ? null : rebate.getAmount(), rebate == null ? null : rebate.getStatus(),
                order.getClickId(), order.getStatus(), unattributed,
                order.getOrderedAt(), order.getConfirmedAt(), order.getSettledAt());
    }

    private AffiliateOrder requireOrder(long orderId) {
        AffiliateOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BizException.notFound("联盟订单不存在");
        }
        return order;
    }

    private UserWallet lockWallet(long userId) {
        UserWallet wallet = walletMapper.selectOne(Wrappers.<UserWallet>lambdaQuery()
                .eq(UserWallet::getUserId, userId)
                .last("FOR UPDATE"));
        if (wallet == null) {
            UserWallet created = new UserWallet();
            created.setUserId(userId);
            created.setSettledAmount(BigDecimal.ZERO);
            created.setPendingAmount(BigDecimal.ZERO);
            created.setWithdrawingAmount(BigDecimal.ZERO);
            walletMapper.insert(created);
            wallet = walletMapper.selectOne(Wrappers.<UserWallet>lambdaQuery()
                    .eq(UserWallet::getUserId, userId)
                    .last("FOR UPDATE"));
        }
        return wallet;
    }

    private void writeLog(long userId, String bizNo, String bizType, BigDecimal amount,
                          UserWallet wallet, String remark) {
        UserWalletLog log = new UserWalletLog();
        log.setUserId(userId);
        log.setBizNo(bizNo);
        log.setBizType(bizType);
        log.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        BigDecimal balance = nz(wallet.getSettledAmount()).add(nz(wallet.getPendingAmount()))
                .subtract(nz(wallet.getWithdrawingAmount())).setScale(2, RoundingMode.HALF_UP);
        log.setBalanceAfter(balance);
        log.setRemark(remark);
        walletLogMapper.insert(log);
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public record OrderRow(Long id, String platformOrderId, String platformCode, String platformName,
                           String title, Long userId, String userNickname, BigDecimal orderAmount,
                           BigDecimal commissionAmount, BigDecimal rebateAmount, String rebateStatus,
                           String clickId, String status, boolean unattributed,
                           LocalDateTime orderedAt, LocalDateTime confirmedAt, LocalDateTime settledAt) {
    }

    public record RebateRow(Long id, Long userId, String userNickname, String platformCode,
                            String platformOrderId, String title, BigDecimal orderAmount,
                            BigDecimal amount, String status, LocalDateTime availableAt,
                            LocalDateTime createdAt) {
    }
}
