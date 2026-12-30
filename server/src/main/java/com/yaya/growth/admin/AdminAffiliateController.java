package com.yaya.growth.admin;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.common.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminAffiliateController {

    private final AdminAffiliateService affiliateService;

    public AdminAffiliateController(AdminAffiliateService affiliateService) {
        this.affiliateService = affiliateService;
    }

    @GetMapping("/affiliate-orders")
    public ApiResponse<PageResult<AdminAffiliateService.OrderRow>> orders(
            @RequestParam(required = false) String platform,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.ok(affiliateService.orders(platform, status, q, Math.max(1, page),
                Math.min(Math.max(1, pageSize), 100)));
    }

    @PostMapping("/affiliate-orders/{orderId}/attribute")
    public ApiResponse<AdminAffiliateService.OrderRow> attribute(
            @PathVariable long orderId, @RequestBody AttributeRequest request) {
        return ApiResponse.ok(affiliateService.attribute(orderId, request.userId(), request.amount()));
    }

    @PostMapping("/affiliate-orders/{orderId}/reverse")
    public ApiResponse<AdminAffiliateService.OrderRow> reverse(
            @PathVariable long orderId, @RequestBody ReverseRequest request) {
        return ApiResponse.ok(affiliateService.reverse(orderId, request.reason()));
    }

    @GetMapping("/rebates")
    public ApiResponse<PageResult<AdminAffiliateService.RebateRow>> rebates(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.ok(affiliateService.rebates(status, q, Math.max(1, page),
                Math.min(Math.max(1, pageSize), 100)));
    }

    @GetMapping("/rebates/summary")
    public ApiResponse<List<StatusAmount>> rebateSummary() {
        return ApiResponse.ok(affiliateService.rebateSummary());
    }

    public record AttributeRequest(long userId, BigDecimal amount) {
    }

    public record ReverseRequest(String reason) {
    }
}
