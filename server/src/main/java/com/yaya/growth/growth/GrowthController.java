package com.yaya.growth.growth;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1")
public class GrowthController {

    private final GrowthService growthService;

    public GrowthController(GrowthService growthService) {
        this.growthService = growthService;
    }

    @PostMapping("/babies/{babyId}/growth-records")
    public ApiResponse<GrowthService.CreateResult> create(@PathVariable long babyId,
                                                          @Valid @RequestBody GrowthRequest request) {
        return ApiResponse.ok(growthService.create(babyId, CurrentUser.id(), request.toCommand()));
    }

    @GetMapping("/babies/{babyId}/growth-records")
    public ApiResponse<PageResult<GrowthService.RecordView>> list(
            @PathVariable long babyId,
            @RequestParam(required = false) String indicator,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(growthService.list(babyId, CurrentUser.id(), indicator,
                Math.max(1, page), Math.min(Math.max(1, pageSize), 100)));
    }

    @PatchMapping("/growth-records/{recordId}")
    public ApiResponse<GrowthService.RecordView> update(@PathVariable long recordId,
                                                        @Valid @RequestBody GrowthRequest request) {
        return ApiResponse.ok(growthService.update(recordId, CurrentUser.id(), request.toCommand()));
    }

    @DeleteMapping("/growth-records/{recordId}")
    public ApiResponse<Void> delete(@PathVariable long recordId) {
        growthService.delete(recordId, CurrentUser.id());
        return ApiResponse.ok();
    }

    @GetMapping("/babies/{babyId}/growth/percentiles")
    public ApiResponse<GrowthService.PercentileView> percentiles(
            @PathVariable long babyId,
            @RequestParam String indicator,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate measuredAt) {
        return ApiResponse.ok(growthService.percentile(babyId, CurrentUser.id(), indicator, measuredAt));
    }

    @GetMapping("/babies/{babyId}/growth/chart")
    public ApiResponse<GrowthService.ChartView> chart(
            @PathVariable long babyId,
            @RequestParam(defaultValue = "HEIGHT") String indicator,
            @RequestParam(defaultValue = "12") int months) {
        return ApiResponse.ok(growthService.chart(babyId, CurrentUser.id(), indicator,
                Math.min(Math.max(1, months), 24)));
    }

    public record GrowthRequest(
            @NotNull(message = "测量日期不能为空") LocalDate measuredAt,
            String measurementType,
            @DecimalMin(value = "20.0", message = "身高应在 20-120cm")
            @DecimalMax(value = "120.0", message = "身高应在 20-120cm") BigDecimal heightCm,
            @DecimalMin(value = "1.0", message = "体重应在 1-40kg")
            @DecimalMax(value = "40.0", message = "体重应在 1-40kg") BigDecimal weightKg,
            @DecimalMin(value = "20.0", message = "头围应在 20-60cm")
            @DecimalMax(value = "60.0", message = "头围应在 20-60cm") BigDecimal headCircumferenceCm,
            String remark,
            String recorder,
            String source) {

        GrowthService.Command toCommand() {
            return new GrowthService.Command(measuredAt, measurementType, heightCm, weightKg,
                    headCircumferenceCm, remark, recorder, source);
        }
    }
}
