package com.yaya.growth.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yaya.growth.admin.mapper.AdminUserMapper;
import com.yaya.growth.audit.AuditService;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.rebate.UserWallet;
import com.yaya.growth.rebate.UserWalletLog;
import com.yaya.growth.rebate.UserWithdraw;
import com.yaya.growth.rebate.mapper.UserWalletLogMapper;
import com.yaya.growth.rebate.mapper.UserWalletMapper;
import com.yaya.growth.rebate.mapper.UserWithdrawMapper;
import com.yaya.growth.security.CurrentAdmin;
import com.yaya.growth.user.SysUser;
import com.yaya.growth.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class AdminWithdrawService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final UserWithdrawMapper withdrawMapper;
    private final UserWalletMapper walletMapper;
    private final UserWalletLogMapper walletLogMapper;
    private final SysUserMapper userMapper;
    private final AdminUserMapper adminMapper;
    private final AuditService auditService;

    public AdminWithdrawService(UserWithdrawMapper withdrawMapper,
                                UserWalletMapper walletMapper,
                                UserWalletLogMapper walletLogMapper,
                                SysUserMapper userMapper,
                                AdminUserMapper adminMapper,
                                AuditService auditService) {
        this.withdrawMapper = withdrawMapper;
        this.walletMapper = walletMapper;
        this.walletLogMapper = walletLogMapper;
        this.userMapper = userMapper;
        this.adminMapper = adminMapper;
        this.auditService = auditService;
    }

    public PageResult<WithdrawRow> list(String status, String q, int page, int pageSize) {
        var query = Wrappers.<UserWithdraw>lambdaQuery()
                .orderByDesc(UserWithdraw::getCreatedAt)
                .orderByDesc(UserWithdraw::getId);
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            query.eq(UserWithdraw::getStatus, status.trim().toUpperCase());
        }
        if (q != null && !q.isBlank()) {
            query.like(UserWithdraw::getWithdrawNo, q.trim());
        }
        IPage<UserWithdraw> result = withdrawMapper.selectPage(new Page<>(page, pageSize), query);
        List<UserWithdraw> records = result.getRecords();
        List<Long> userIds = records.stream().map(UserWithdraw::getUserId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, SysUser> users = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        List<Long> adminIds = records.stream()
                .flatMap(withdraw -> Stream.of(withdraw.getFirstReviewBy(), withdraw.getSecondReviewBy()))
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, AdminUser> admins = adminIds.isEmpty() ? Map.of()
                : adminMapper.selectBatchIds(adminIds).stream()
                .collect(Collectors.toMap(AdminUser::getId, Function.identity()));
        List<WithdrawRow> rows = records.stream().map(withdraw -> {
            SysUser user = withdraw.getUserId() == null ? null : users.get(withdraw.getUserId());
            AdminUser first = withdraw.getFirstReviewBy() == null ? null
                    : admins.get(withdraw.getFirstReviewBy());
            AdminUser second = withdraw.getSecondReviewBy() == null ? null
                    : admins.get(withdraw.getSecondReviewBy());
            String risk = nz(withdraw.getAmount()).compareTo(BigDecimal.valueOf(100)) >= 0
                    ? "ATTENTION" : "PASS";
            return new WithdrawRow(withdraw.getId(), withdraw.getWithdrawNo(), withdraw.getUserId(),
                    user == null ? null : user.getNickname(), withdraw.getAmount(), withdraw.getStatus(),
                    withdraw.getMethod(), withdraw.getAccountToken(), withdraw.getRemark(),
                    withdraw.getFirstReviewBy(), first == null ? null : first.getDisplayName(),
                    withdraw.getFirstReviewAt(), withdraw.getSecondReviewBy(),
                    second == null ? null : second.getDisplayName(), withdraw.getSecondReviewAt(),
                    withdraw.getPaidAt(), withdraw.getCreatedAt(), risk);
        }).toList();
        return PageResult.of(rows, result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public WithdrawRow firstReview(long withdrawId, boolean approve, String comment) {
        UserWithdraw withdraw = requireWithdraw(withdrawId);
        if (!"REVIEWING".equals(withdraw.getStatus())) {
            throw BizException.conflict("当前提现单不在待初审状态");
        }
        long adminId = CurrentAdmin.id();
        if (approve) {
            withdraw.setStatus("REVIEWED");
            withdraw.setFirstReviewBy(adminId);
            withdraw.setFirstReviewAt(LocalDateTime.now(ZONE));
            withdraw.setRemark(appendRemark(withdraw.getRemark(), "初审通过", comment));
            withdrawMapper.updateById(withdraw);
            auditService.record(adminId, "WITHDRAW_FIRST_APPROVE", "user_withdraw",
                    withdraw.getWithdrawNo(), "amount=" + withdraw.getAmount().toPlainString());
        } else {
            reject(withdraw, adminId, "初审驳回", comment, "WITHDRAW_FIRST_REJECT");
        }
        return rowOf(withdraw);
    }

    @Transactional
    public WithdrawRow secondReview(long withdrawId, boolean approve, String comment) {
        UserWithdraw withdraw = requireWithdraw(withdrawId);
        if (!"REVIEWED".equals(withdraw.getStatus())) {
            throw BizException.conflict("当前提现单不在待复核状态");
        }
        long adminId = CurrentAdmin.id();
        if (withdraw.getFirstReviewBy() != null && withdraw.getFirstReviewBy() == adminId) {
            throw BizException.conflict("初审与复核需由不同审核员完成");
        }
        if (approve) {
            withdraw.setStatus("APPROVED");
            withdraw.setSecondReviewBy(adminId);
            withdraw.setSecondReviewAt(LocalDateTime.now(ZONE));
            withdraw.setRemark(appendRemark(withdraw.getRemark(), "复核通过", comment));
            withdrawMapper.updateById(withdraw);
            auditService.record(adminId, "WITHDRAW_SECOND_APPROVE", "user_withdraw",
                    withdraw.getWithdrawNo(), "amount=" + withdraw.getAmount().toPlainString());
        } else {
            reject(withdraw, adminId, "复核驳回", comment, "WITHDRAW_SECOND_REJECT");
        }
        return rowOf(withdraw);
    }

    @Transactional
    public WithdrawRow payout(long withdrawId, boolean success, String remark) {
        UserWithdraw withdraw = requireWithdraw(withdrawId);
        if (!"APPROVED".equals(withdraw.getStatus())) {
            throw BizException.conflict("当前提现单不在待打款状态");
        }
        long adminId = CurrentAdmin.id();
        BigDecimal amount = nz(withdraw.getAmount());
        UserWallet wallet = lockWallet(withdraw.getUserId());
        wallet.setWithdrawingAmount(nz(wallet.getWithdrawingAmount()).subtract(amount)
                .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
        if (success) {
            wallet.setSettledAmount(nz(wallet.getSettledAmount()).subtract(amount)
                    .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
            withdraw.setStatus("PAID");
            withdraw.setPaidAt(LocalDateTime.now(ZONE));
            withdraw.setRemark(appendRemark(withdraw.getRemark(), "已打款", remark));
            walletMapper.updateById(wallet);
            writeLog(wallet, withdraw.getWithdrawNo(), "WITHDRAW_PAID", amount.negate(), "提现打款成功");
            auditService.record(adminId, "WITHDRAW_PAID", "user_withdraw", withdraw.getWithdrawNo(),
                    "amount=" + amount.toPlainString());
        } else {
            walletMapper.updateById(wallet);
            writeLog(wallet, withdraw.getWithdrawNo(), "WITHDRAW_UNFREEZE", amount,
                    "打款失败，余额解冻退回");
            withdraw.setStatus("FAILED");
            withdraw.setRemark(appendRemark(withdraw.getRemark(), "打款失败已解冻",
                    remark == null ? "支付渠道返回失败" : remark));
            auditService.record(adminId, "WITHDRAW_PAY_FAIL", "user_withdraw", withdraw.getWithdrawNo(),
                    "amount=" + amount.toPlainString());
        }
        withdrawMapper.updateById(withdraw);
        return rowOf(withdraw);
    }

    private void reject(UserWithdraw withdraw, long adminId, String action, String comment, String auditAction) {
        UserWallet wallet = lockWallet(withdraw.getUserId());
        wallet.setWithdrawingAmount(nz(wallet.getWithdrawingAmount()).subtract(nz(withdraw.getAmount()))
                .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
        walletMapper.updateById(wallet);
        writeLog(wallet, withdraw.getWithdrawNo(), "WITHDRAW_UNFREEZE", nz(withdraw.getAmount()),
                action + "，余额解冻退回");
        withdraw.setStatus("REJECTED");
        withdraw.setRemark(appendRemark(withdraw.getRemark(), action, comment));
        if ("初审驳回".equals(action)) {
            withdraw.setFirstReviewBy(adminId);
            withdraw.setFirstReviewAt(LocalDateTime.now(ZONE));
        } else {
            withdraw.setSecondReviewBy(adminId);
            withdraw.setSecondReviewAt(LocalDateTime.now(ZONE));
        }
        withdrawMapper.updateById(withdraw);
        auditService.record(adminId, auditAction, "user_withdraw", withdraw.getWithdrawNo(),
                "amount=" + withdraw.getAmount().toPlainString() + "; comment=" + (comment == null ? "" : comment));
    }

    private WithdrawRow rowOf(UserWithdraw withdraw) {
        SysUser user = userMapper.selectById(withdraw.getUserId());
        AdminUser first = withdraw.getFirstReviewBy() == null ? null
                : adminMapper.selectById(withdraw.getFirstReviewBy());
        AdminUser second = withdraw.getSecondReviewBy() == null ? null
                : adminMapper.selectById(withdraw.getSecondReviewBy());
        String risk = nz(withdraw.getAmount()).compareTo(BigDecimal.valueOf(100)) >= 0
                ? "ATTENTION" : "PASS";
        return new WithdrawRow(withdraw.getId(), withdraw.getWithdrawNo(), withdraw.getUserId(),
                user == null ? null : user.getNickname(), withdraw.getAmount(), withdraw.getStatus(),
                withdraw.getMethod(), withdraw.getAccountToken(), withdraw.getRemark(),
                withdraw.getFirstReviewBy(), first == null ? null : first.getDisplayName(),
                withdraw.getFirstReviewAt(), withdraw.getSecondReviewBy(),
                second == null ? null : second.getDisplayName(), withdraw.getSecondReviewAt(),
                withdraw.getPaidAt(), withdraw.getCreatedAt(), risk);
    }

    private UserWithdraw requireWithdraw(long withdrawId) {
        UserWithdraw withdraw = withdrawMapper.selectById(withdrawId);
        if (withdraw == null) {
            throw BizException.notFound("提现单不存在");
        }
        return withdraw;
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

    private void writeLog(UserWallet wallet, String bizNo, String bizType,
                          BigDecimal amount, String remark) {
        UserWalletLog log = new UserWalletLog();
        log.setUserId(wallet.getUserId());
        log.setBizNo(bizNo);
        log.setBizType(bizType);
        log.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        log.setBalanceAfter(nz(wallet.getSettledAmount()).subtract(nz(wallet.getWithdrawingAmount()))
                .setScale(2, RoundingMode.HALF_UP));
        log.setRemark(remark);
        walletLogMapper.insert(log);
    }

    private String appendRemark(String origin, String action, String comment) {
        String base = origin == null || origin.isBlank() ? "" : origin + "；";
        return base + action + (comment == null || comment.isBlank() ? "" : "：" + comment);
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public record WithdrawRow(Long id, String withdrawNo, Long userId, String userNickname,
                              BigDecimal amount, String status, String method, String accountToken,
                              String remark, Long firstReviewBy, String firstReviewName,
                              LocalDateTime firstReviewAt, Long secondReviewBy, String secondReviewName,
                              LocalDateTime secondReviewAt, LocalDateTime paidAt,
                              LocalDateTime createdAt, String risk) {
    }
}
