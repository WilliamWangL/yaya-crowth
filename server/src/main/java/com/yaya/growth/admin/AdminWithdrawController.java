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

@RestController
@RequestMapping("/api/v1/admin/withdrawals")
public class AdminWithdrawController {

    private final AdminWithdrawService withdrawService;

    public AdminWithdrawController(AdminWithdrawService withdrawService) {
        this.withdrawService = withdrawService;
    }

    @GetMapping
    public ApiResponse<PageResult<AdminWithdrawService.WithdrawRow>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.ok(withdrawService.list(status, q, Math.max(1, page),
                Math.min(Math.max(1, pageSize), 100)));
    }

    @PostMapping("/{withdrawId}/first-review")
    public ApiResponse<AdminWithdrawService.WithdrawRow> firstReview(
            @PathVariable long withdrawId, @RequestBody ReviewRequest request) {
        return ApiResponse.ok(withdrawService.firstReview(withdrawId, request.approve(), request.comment()));
    }

    @PostMapping("/{withdrawId}/second-review")
    public ApiResponse<AdminWithdrawService.WithdrawRow> secondReview(
            @PathVariable long withdrawId, @RequestBody ReviewRequest request) {
        return ApiResponse.ok(withdrawService.secondReview(withdrawId, request.approve(), request.comment()));
    }

    @PostMapping("/{withdrawId}/payout")
    public ApiResponse<AdminWithdrawService.WithdrawRow> payout(
            @PathVariable long withdrawId, @RequestBody PayoutRequest request) {
        return ApiResponse.ok(withdrawService.payout(withdrawId, request.success(), request.remark()));
    }

    public record ReviewRequest(boolean approve, String comment) {
    }

    public record PayoutRequest(boolean success, String remark) {
    }
}
