package com.yaya.growth.member;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/membership")
public class MembershipController {

    private final MembershipService membershipService;

    public MembershipController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping("/plans")
    public ApiResponse<List<MembershipService.PlanView>> plans() {
        return ApiResponse.ok(membershipService.plans());
    }

    @GetMapping("/me")
    public ApiResponse<MembershipService.MembershipView> me() {
        return ApiResponse.ok(membershipService.me(CurrentUser.id()));
    }

    @PostMapping("/orders")
    public ApiResponse<MembershipService.OrderView> createOrder(@Valid @RequestBody OrderRequest request) {
        return ApiResponse.ok(membershipService.createOrder(CurrentUser.id(), request.planId()));
    }

    public record OrderRequest(@NotNull(message = "套餐不能为空") Long planId) {
    }
}
