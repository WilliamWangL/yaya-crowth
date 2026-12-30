package com.yaya.growth.baby;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.ErrorCode;
import com.yaya.growth.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/babies")
public class BabyController {

    private final BabyService babyService;

    public BabyController(BabyService babyService) {
        this.babyService = babyService;
    }

    @PostMapping
    public ApiResponse<BabyService.BabyView> create(@Valid @RequestBody BabyRequest request) {
        return ApiResponse.ok(BabyService.toView(babyService.create(CurrentUser.id(), request.toCommand())));
    }

    @GetMapping
    public ApiResponse<List<BabyService.BabyView>> list() {
        List<BabyService.BabyView> list = babyService.listOwned(CurrentUser.id()).stream()
                .map(BabyService::toView)
                .toList();
        return ApiResponse.ok(list);
    }

    @GetMapping("/{babyId}")
    public ApiResponse<BabyService.BabyView> detail(@PathVariable long babyId) {
        return ApiResponse.ok(BabyService.toView(babyService.requireOwned(babyId, CurrentUser.id())));
    }

    @PatchMapping("/{babyId}")
    public ApiResponse<BabyService.BabyView> update(@PathVariable long babyId,
                                                    @Valid @RequestBody BabyRequest request) {
        return ApiResponse.ok(BabyService.toView(babyService.update(babyId, CurrentUser.id(), request.toCommand())));
    }

    public record BabyRequest(
            @NotBlank(message = "小名不能为空") @Size(max = 32, message = "小名过长") String nickname,
            @NotBlank(message = "性别不能为空")
            @Pattern(regexp = "GIRL|BOY", message = "性别仅支持 GIRL/BOY") String gender,
            @NotNull(message = "生日不能为空") LocalDate birthday,
            @DecimalMin(value = "20.0", message = "出生身长应在 20-70cm")
            @DecimalMax(value = "70.0", message = "出生身长应在 20-70cm") BigDecimal birthHeightCm,
            @DecimalMin(value = "0.5", message = "出生体重应在 0.5-10kg")
            @DecimalMax(value = "10.0", message = "出生体重应在 0.5-10kg") BigDecimal birthWeightKg,
            @DecimalMin(value = "120.0", message = "父亲身高应在 120-220cm")
            @DecimalMax(value = "220.0", message = "父亲身高应在 120-220cm") BigDecimal fatherHeightCm,
            @DecimalMin(value = "120.0", message = "母亲身高应在 120-220cm")
            @DecimalMax(value = "220.0", message = "母亲身高应在 120-220cm") BigDecimal motherHeightCm,
            String relation,
            String avatarUrl) {

        public BabyService.BabyCommand toCommand() {
            if (birthday.isAfter(LocalDate.now())) {
                throw new BizException(ErrorCode.OUT_OF_RANGE, "生日不能晚于今天");
            }
            return new BabyService.BabyCommand(nickname, gender, birthday, birthHeightCm,
                    birthWeightKg, fatherHeightCm, motherHeightCm, relation, avatarUrl);
        }
    }
}
