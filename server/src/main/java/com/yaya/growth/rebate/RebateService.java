package com.yaya.growth.rebate;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yaya.growth.audit.AuditService;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.ErrorCode;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.rebate.mapper.UserRebateMapper;
import com.yaya.growth.rebate.mapper.UserWalletLogMapper;
import com.yaya.growth.rebate.mapper.UserWalletMapper;
import com.yaya.growth.rebate.mapper.UserWithdrawMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class RebateService {

    private static final BigDecimal MIN_WITHDRAW = new BigDecimal("1.00");
    private static final Set<String> REBATE_STATUSES = Set.of(
            "ESTIMATED", "PENDING", "CONFIRMED", "SETTLED", "WITHDRAWING", "PAID", "INVALID", "REVERSED");

    private final UserRebateMapper rebateMapper;
    private final UserWalletMapper walletMapper;
    private final UserWalletLogMapper walletLogMapper;
    private final UserWithdrawMapper withdrawMapper;
    private final AuditService auditService;

    public RebateService(UserRebateMapper rebateMapper,
                         UserWalletMapper walletMapper,
                         UserWalletLogMapper walletLogMapper,
                         UserWithdrawMapper withdrawMapper,
                         AuditService auditService) {
        this.rebateMapper = rebateMapper;
        this.walletMapper = walletMapper;
        this.walletLogMapper = walletLogMapper;
        this.withdrawMapper = withdrawMapper;
        this.auditService = auditService;
    }

    public WalletSummary summary(long userId) {
        UserWallet wallet = walletMapper.selectOne(Wrappers.<UserWallet>lambdaQuery()
                .eq(UserWallet::getUserId, userId));
        BigDecimal settled = wallet == null ? BigDecimal.ZERO : nz(wallet.getSettledAmount());
        BigDecimal pending = wallet == null ? BigDecimal.ZERO : nz(wallet.getPendingAmount());
        BigDecimal withdrawing = wallet == null ? BigDecimal.ZERO : nz(wallet.getWithdrawingAmount());
        BigDecimal estimated = rebateMapper.selectList(Wrappers.<UserRebate>lambdaQuery()
                        .eq(UserRebate::getUserId, userId)
                        .eq(UserRebate::getStatus, "ESTIMATED"))
                .stream().map(UserRebate::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new WalletSummary(settled, pending, withdrawing,
                settled.subtract(withdrawing).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                estimated.setScale(2, RoundingMode.HALF_UP), MIN_WITHDRAW);
    }

    public PageResult<RebateView> list(long userId, String status, int page, int pageSize) {
        var query = Wrappers.<UserRebate>lambdaQuery()
                .eq(UserRebate::getUserId, userId)
                .orderByDesc(UserRebate::getCreatedAt)
                .orderByDesc(UserRebate::getId);
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            String normalized = status.trim().toUpperCase();
            if (!REBATE_STATUSES.contains(normalized)) {
                throw BizException.badRequest("返利状态不合法");
            }
            query.eq(UserRebate::getStatus, normalized);
        }
        IPage<UserRebate> result = rebateMapper.selectPage(new Page<>(page, pageSize), query);
        var views = result.getRecords().stream().map(this::toView).toList();
        return PageResult.of(views, result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public WithdrawView createWithdraw(long userId, BigDecimal amount, String method,
                                       String accountToken, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw BizException.badRequest("缺少 Idempotency-Key");
        }
        UserWithdraw existing = withdrawMapper.selectOne(Wrappers.<UserWithdraw>lambdaQuery()
                .eq(UserWithdraw::getUserId, userId)
                .eq(UserWithdraw::getIdempotencyKey, idempotencyKey.trim()));
        if (existing != null) {
            return toWithdrawView(existing);
        }
        if (amount == null || amount.compareTo(MIN_WITHDRAW) < 0) {
            throw new BizException(ErrorCode.OUT_OF_RANGE, "单次提现最低 1 元");
        }
        if (amount.scale() > 2) {
            throw BizException.badRequest("提现金额最多两位小数");
        }
        UserWallet wallet = lockWallet(userId);
        BigDecimal withdrawable = nz(wallet.getSettledAmount()).subtract(nz(wallet.getWithdrawingAmount()));
        if (amount.compareTo(withdrawable) > 0) {
            throw new BizException(ErrorCode.OUT_OF_RANGE, "超出可提现余额");
        }
        BigDecimal withdrawing = nz(wallet.getWithdrawingAmount()).add(amount);
        wallet.setWithdrawingAmount(withdrawing);
        walletMapper.updateById(wallet);

        UserWithdraw withdraw = new UserWithdraw();
        withdraw.setWithdrawNo(nextWithdrawNo());
        withdraw.setUserId(userId);
        withdraw.setAmount(amount);
        withdraw.setStatus("REVIEWING");
        withdraw.setMethod(method == null || method.isBlank() ? "WECHAT" : method);
        withdraw.setAccountToken(accountToken);
        withdraw.setIdempotencyKey(idempotencyKey.trim());
        withdrawMapper.insert(withdraw);

        UserWalletLog log = new UserWalletLog();
        log.setUserId(userId);
        log.setBizNo(withdraw.getWithdrawNo());
        log.setBizType("WITHDRAW_FREEZE");
        log.setAmount(amount.negate());
        log.setBalanceAfter(withdrawable.subtract(amount).setScale(2, RoundingMode.HALF_UP));
        log.setRemark("提交提现申请，金额冻结");
        walletLogMapper.insert(log);

        auditService.record(userId, "WITHDRAW_CREATE", "user_withdraw", withdraw.getWithdrawNo(),
                "amount=" + amount.toPlainString());
        return toWithdrawView(withdraw);
    }

    public PageResult<WithdrawView> listWithdrawals(long userId, int page, int pageSize) {
        IPage<UserWithdraw> result = withdrawMapper.selectPage(new Page<>(page, pageSize),
                Wrappers.<UserWithdraw>lambdaQuery()
                        .eq(UserWithdraw::getUserId, userId)
                        .orderByDesc(UserWithdraw::getCreatedAt)
                        .orderByDesc(UserWithdraw::getId));
        return PageResult.of(result.getRecords().stream().map(this::toWithdrawView).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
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

    private RebateView toView(UserRebate rebate) {
        String platform = null;
        BigDecimal orderAmount = null;
        if (rebate.getOrderId() != null) {
            platform = rebateMapper.selectPlatformCode(rebate.getOrderId());
            orderAmount = rebateMapper.selectOrderAmount(rebate.getOrderId());
        }
        return new RebateView(rebate.getId(), platform, rebate.getPlatformOrderId(), rebate.getTitle(),
                orderAmount, rebate.getAmount(), rebate.getStatus(), rebate.getAvailableAt(), rebate.getCreatedAt());
    }

    private WithdrawView toWithdrawView(UserWithdraw withdraw) {
        return new WithdrawView(withdraw.getWithdrawNo(), withdraw.getAmount(), withdraw.getStatus(),
                withdraw.getMethod(), withdraw.getCreatedAt());
    }

    private String nextWithdrawNo() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = ThreadLocalRandom.current().nextInt(1000, 10000);
        return "WD" + time + random;
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public record WalletSummary(BigDecimal settledAmount, BigDecimal pendingAmount,
                                BigDecimal withdrawingAmount, BigDecimal withdrawableAmount,
                                BigDecimal estimatedAmount, BigDecimal minWithdrawAmount) {
    }

    public record RebateView(Long id, String platformCode, String platformOrderId, String title,
                             BigDecimal orderAmount, BigDecimal amount, String status, LocalDateTime availableAt,
                             LocalDateTime createdAt) {
    }

    public record WithdrawView(String withdrawalNo, BigDecimal amount, String status, String method,
                               LocalDateTime createdAt) {
    }
}
