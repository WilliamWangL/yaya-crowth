package com.yaya.sync.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yaya.sync.client.RemoteOrder;
import com.yaya.sync.entity.AffiliateClick;
import com.yaya.sync.entity.AffiliateOrder;
import com.yaya.sync.entity.AffiliatePlatform;
import com.yaya.sync.entity.ProductInfo;
import com.yaya.sync.entity.UserRebate;
import com.yaya.sync.entity.UserWallet;
import com.yaya.sync.entity.UserWalletLog;
import com.yaya.sync.mapper.AffiliateClickMapper;
import com.yaya.sync.mapper.AffiliateOrderMapper;
import com.yaya.sync.mapper.AffiliatePlatformMapper;
import com.yaya.sync.mapper.ProductInfoMapper;
import com.yaya.sync.mapper.UserRebateMapper;
import com.yaya.sync.mapper.UserWalletLogMapper;
import com.yaya.sync.mapper.UserWalletMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * 订单落库与归因：
 * - 新订单按 subUnionId / custom_parameters.click_id 匹配点击自动归因；
 *   匹配不到记 user_id=0，交由管理端人工匹配；
 * - 归因成功即生成 PENDING 返利并计入钱包待确认（与管理端人工匹配口径一致）；
 * - 状态推进：CONFIRMED 同步返利确认；SETTLED 待确认转可提现；
 *   INVALID 冲正未结算返利（已结算返利不自动冲正，走财务流程）。
 */
@Service
public class OrderSyncService {

    private static final Logger log = LoggerFactory.getLogger(OrderSyncService.class);
    private static final Set<String> REVERSABLE = Set.of("ESTIMATED", "PENDING", "CONFIRMED");

    private final AffiliatePlatformMapper platformMapper;
    private final AffiliateClickMapper clickMapper;
    private final AffiliateOrderMapper orderMapper;
    private final ProductInfoMapper productMapper;
    private final UserRebateMapper rebateMapper;
    private final UserWalletMapper walletMapper;
    private final UserWalletLogMapper walletLogMapper;

    public OrderSyncService(AffiliatePlatformMapper platformMapper,
                            AffiliateClickMapper clickMapper,
                            AffiliateOrderMapper orderMapper,
                            ProductInfoMapper productMapper,
                            UserRebateMapper rebateMapper,
                            UserWalletMapper walletMapper,
                            UserWalletLogMapper walletLogMapper) {
        this.platformMapper = platformMapper;
        this.clickMapper = clickMapper;
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
        this.rebateMapper = rebateMapper;
        this.walletMapper = walletMapper;
        this.walletLogMapper = walletLogMapper;
    }

    @Transactional
    public void apply(String platformCode, RemoteOrder remote) {
        AffiliatePlatform platform = platformMapper.selectOne(Wrappers.<AffiliatePlatform>lambdaQuery()
                .eq(AffiliatePlatform::getCode, platformCode));
        if (platform == null) {
            throw new IllegalStateException("联盟平台未配置：" + platformCode);
        }
        AffiliateClick click = remote.trackingValue() == null || remote.trackingValue().isBlank()
                ? null
                : clickMapper.selectOne(Wrappers.<AffiliateClick>lambdaQuery()
                        .eq(AffiliateClick::getClickId, remote.trackingValue())
                        .last("LIMIT 1"));

        AffiliateOrder existing = orderMapper.selectOne(Wrappers.<AffiliateOrder>lambdaQuery()
                .eq(AffiliateOrder::getPlatformId, platform.getId())
                .eq(AffiliateOrder::getPlatformOrderId, remote.platformOrderId())
                .last("LIMIT 1"));
        if (existing == null) {
            insert(platform, remote, click);
        } else {
            update(existing, remote, click);
        }
    }

    private void insert(AffiliatePlatform platform, RemoteOrder remote, AffiliateClick click) {
        AffiliateOrder order = new AffiliateOrder();
        order.setPlatformId(platform.getId());
        order.setPlatformOrderId(remote.platformOrderId());
        order.setUserId(click == null ? 0L : click.getUserId());
        order.setProductId(click == null ? null : click.getProductId());
        order.setClickId(click == null ? null : click.getClickId());
        order.setTitle(resolveTitle(remote, click));
        order.setOrderAmount(nz(remote.orderAmount()));
        order.setCommissionAmount(nz(remote.commissionAmount()));
        order.setStatus(remote.status());
        order.setOrderedAt(remote.orderedAt());
        order.setConfirmedAt(remote.confirmedAt());
        order.setSettledAt(remote.settledAt());
        orderMapper.insert(order);

        if (order.getUserId() > 0 && !"INVALID".equals(order.getStatus())
                && nz(order.getCommissionAmount()).compareTo(BigDecimal.ZERO) > 0) {
            grantRebate(order, "订单同步自动归因，返利计入待确认");
        }
        log.info("订单入库 platform={}, orderNo={}, status={}, userId={}",
                platform.getCode(), order.getPlatformOrderId(), order.getStatus(), order.getUserId());
    }

    private void update(AffiliateOrder order, RemoteOrder remote, AffiliateClick click) {
        // 迟归因：此前未匹配到点击，本次增量带回且订单仍可归因
        if ((order.getUserId() == null || order.getUserId() == 0)
                && click != null && Set.of("PENDING", "CONFIRMED").contains(remote.status())) {
            order.setUserId(click.getUserId());
            order.setProductId(click.getProductId());
            order.setClickId(click.getClickId());
            if (nz(remote.commissionAmount()).compareTo(BigDecimal.ZERO) > 0) {
                order.setCommissionAmount(nz(remote.commissionAmount()));
                orderMapper.updateById(order);
                grantRebate(order, "订单同步迟归因，返利计入待确认");
            }
        }

        String previous = order.getStatus();
        order.setOrderAmount(nz(remote.orderAmount()));
        order.setCommissionAmount(nz(remote.commissionAmount()));
        order.setStatus(remote.status());
        if (remote.confirmedAt() != null) {
            order.setConfirmedAt(remote.confirmedAt());
        }
        if (remote.settledAt() != null) {
            order.setSettledAt(remote.settledAt());
        }
        orderMapper.updateById(order);

        if (previous.equals(remote.status())) {
            return;
        }
        UserRebate rebate = rebateMapper.selectOne(Wrappers.<UserRebate>lambdaQuery()
                .eq(UserRebate::getOrderId, order.getId())
                .last("LIMIT 1"));
        if (rebate == null) {
            return;
        }
        switch (remote.status()) {
            case "CONFIRMED" -> {
                if ("PENDING".equals(rebate.getStatus())) {
                    rebate.setStatus("CONFIRMED");
                    rebateMapper.updateById(rebate);
                }
            }
            case "SETTLED" -> settle(order, rebate);
            case "INVALID" -> reverse(order, rebate);
            default -> {
            }
        }
    }

    /** 结算：待确认转可提现 */
    private void settle(AffiliateOrder order, UserRebate rebate) {
        if (!Set.of("PENDING", "CONFIRMED").contains(rebate.getStatus())) {
            return;
        }
        BigDecimal amount = nz(rebate.getAmount());
        rebate.setStatus("SETTLED");
        rebate.setAvailableAt(LocalDateTime.now());
        rebateMapper.updateById(rebate);

        UserWallet wallet = lockWallet(rebate.getUserId());
        wallet.setPendingAmount(nz(wallet.getPendingAmount()).subtract(amount).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP));
        wallet.setSettledAmount(nz(wallet.getSettledAmount()).add(amount).setScale(2, RoundingMode.HALF_UP));
        walletMapper.updateById(wallet);
        writeLog(rebate.getUserId(), order.getPlatformOrderId(), "REBATE_SETTLED", amount,
                wallet, "联盟订单结算，返利转为可提现");
    }

    /** 冲正：仅限未结算返利；已结算/提现中的走财务流程 */
    private void reverse(AffiliateOrder order, UserRebate rebate) {
        if (!REVERSABLE.contains(rebate.getStatus())) {
            log.warn("订单失效但返利已结算/提现中，需财务处理 orderId={}, rebateStatus={}",
                    order.getId(), rebate.getStatus());
            return;
        }
        BigDecimal amount = nz(rebate.getAmount());
        rebate.setStatus("REVERSED");
        rebateMapper.updateById(rebate);
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
            UserWallet wallet = lockWallet(rebate.getUserId());
            wallet.setPendingAmount(nz(wallet.getPendingAmount()).subtract(amount).max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP));
            walletMapper.updateById(wallet);
            writeLog(rebate.getUserId(), order.getPlatformOrderId(), "REBATE_REVERSE", amount.negate(),
                    wallet, "联盟订单失效，返利扣回");
        }
    }

    private void grantRebate(AffiliateOrder order, String remark) {
        BigDecimal amount = nz(order.getCommissionAmount()).setScale(2, RoundingMode.HALF_UP);
        UserRebate rebate = new UserRebate();
        rebate.setUserId(order.getUserId());
        rebate.setOrderId(order.getId());
        rebate.setPlatformOrderId(order.getPlatformOrderId());
        rebate.setTitle(order.getTitle());
        rebate.setAmount(amount);
        rebate.setStatus("PENDING");
        rebateMapper.insert(rebate);

        UserWallet wallet = lockWallet(order.getUserId());
        wallet.setPendingAmount(nz(wallet.getPendingAmount()).add(amount).setScale(2, RoundingMode.HALF_UP));
        walletMapper.updateById(wallet);
        writeLog(order.getUserId(), order.getPlatformOrderId(), "REBATE_ATTRIBUTED", amount, wallet, remark);
    }

    private String resolveTitle(RemoteOrder remote, AffiliateClick click) {
        if (remote.title() != null && !remote.title().isBlank()) {
            return truncate(remote.title());
        }
        if (click != null && click.getProductId() != null) {
            ProductInfo product = productMapper.selectById(click.getProductId());
            if (product != null) {
                return truncate(product.getTitle());
            }
        }
        return "联盟订单";
    }

    private String truncate(String title) {
        return title.length() <= 128 ? title : title.substring(0, 128);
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
        UserWalletLog walletLog = new UserWalletLog();
        walletLog.setUserId(userId);
        walletLog.setBizNo(bizNo);
        walletLog.setBizType(bizType);
        walletLog.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        BigDecimal balance = nz(wallet.getSettledAmount()).add(nz(wallet.getPendingAmount()))
                .subtract(nz(wallet.getWithdrawingAmount())).setScale(2, RoundingMode.HALF_UP);
        walletLog.setBalanceAfter(balance);
        walletLog.setRemark(remark);
        walletLogMapper.insert(walletLog);
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}