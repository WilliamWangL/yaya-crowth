package com.yaya.growth.member;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaya.growth.common.BizException;
import com.yaya.growth.member.mapper.MemberOrderMapper;
import com.yaya.growth.member.mapper.MemberPlanMapper;
import com.yaya.growth.member.mapper.UserMemberMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class MembershipService {

    private final MemberPlanMapper planMapper;
    private final UserMemberMapper userMemberMapper;
    private final MemberOrderMapper orderMapper;
    private final ObjectMapper objectMapper;

    public MembershipService(MemberPlanMapper planMapper,
                             UserMemberMapper userMemberMapper,
                             MemberOrderMapper orderMapper,
                             ObjectMapper objectMapper) {
        this.planMapper = planMapper;
        this.userMemberMapper = userMemberMapper;
        this.orderMapper = orderMapper;
        this.objectMapper = objectMapper;
    }

    public List<PlanView> plans() {
        return planMapper.selectList(Wrappers.<MemberPlan>lambdaQuery()
                        .eq(MemberPlan::getStatus, "ON_SALE")
                        .orderByAsc(MemberPlan::getSort))
                .stream().map(this::toPlanView).toList();
    }

    public MembershipView me(long userId) {
        UserMember member = userMemberMapper.selectOne(Wrappers.<UserMember>lambdaQuery()
                .eq(UserMember::getUserId, userId)
                .eq(UserMember::getStatus, "ACTIVE")
                .gt(UserMember::getEndAt, LocalDateTime.now())
                .orderByDesc(UserMember::getEndAt)
                .last("LIMIT 1"));
        if (member == null) {
            return new MembershipView(false, null, null);
        }
        MemberPlan plan = planMapper.selectById(member.getPlanId());
        return new MembershipView(true, plan == null ? null : toPlanView(plan), member.getEndAt());
    }

    /**
     * 创建会员订单。V1.0 仅返回待支付订单，支付回调与权益发放在接入微信支付后实现。
     */
    @Transactional
    public OrderView createOrder(long userId, long planId) {
        MemberPlan plan = planMapper.selectById(planId);
        if (plan == null || !"ON_SALE".equals(plan.getStatus())) {
            throw BizException.notFound("会员套餐不存在或已下架");
        }
        MemberOrder order = new MemberOrder();
        order.setOrderNo(nextOrderNo());
        order.setUserId(userId);
        order.setPlanId(planId);
        order.setAmount(plan.getPrice());
        order.setStatus("PENDING_PAYMENT");
        orderMapper.insert(order);
        return new OrderView(order.getOrderNo(), order.getAmount(), order.getStatus(), null);
    }

    private PlanView toPlanView(MemberPlan plan) {
        return new PlanView(plan.getId(), plan.getCode(), plan.getName(), plan.getPrice(),
                plan.getPeriodMonths(), parseBenefits(plan.getBenefits()));
    }

    private List<String> parseBenefits(String benefits) {
        if (benefits == null || benefits.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(benefits, new TypeReference<List<String>>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String nextOrderNo() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "MO" + time + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    public record PlanView(Long id, String code, String name, java.math.BigDecimal price,
                           Integer periodMonths, List<String> benefits) {
    }

    public record MembershipView(boolean active, PlanView plan, LocalDateTime expiresAt) {
    }

    public record OrderView(String orderNo, java.math.BigDecimal amount, String status, String prepayId) {
    }
}
