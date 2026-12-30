package com.yaya.growth.rebate;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1")
public class RebateController {

    private final RebateService rebateService;

    public RebateController(RebateService rebateService) {
        this.rebateService = rebateService;
    }

    @GetMapping("/rebates/summary")
    public ApiResponse<RebateService.WalletSummary> summary() {
        return ApiResponse.ok(rebateService.summary(CurrentUser.id()));
    }

    @GetMapping("/rebates")
    public ApiResponse<PageResult<RebateService.RebateView>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(rebateService.list(CurrentUser.id(), status,
                Math.max(1, page), Math.min(Math.max(1, pageSize), 100)));
    }

    @GetMapping("/withdrawals")
    public ApiResponse<PageResult<RebateService.WithdrawView>> withdrawals(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(rebateService.listWithdrawals(CurrentUser.id(),
                Math.max(1, page), Math.min(Math.max(1, pageSize), 100)));
    }

    @PostMapping("/withdrawals")
    public ApiResponse<RebateService.WithdrawView> createWithdraw(
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody WithdrawRequest request) {
        return ApiResponse.ok(rebateService.createWithdraw(CurrentUser.id(), request.amount(),
                request.method(), request.accountToken(), idempotencyKey));
    }

    public record WithdrawRequest(
            @NotNull(message = "提现金额不能为空")
            @DecimalMin(value = "1.00", message = "单次提现最低 1 元") BigDecimal amount,
            String method,
            String accountToken) {
    }
}
