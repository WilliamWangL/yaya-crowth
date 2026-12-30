package com.yaya.growth.admin;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.common.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminSystemController {

    private final AdminSystemService systemService;

    public AdminSystemController(AdminSystemService systemService) {
        this.systemService = systemService;
    }

    @GetMapping("/standards")
    public ApiResponse<List<GrowthStandard>> standards() {
        return ApiResponse.ok(systemService.standards());
    }

    @PatchMapping("/standards/{standardId}")
    public ApiResponse<GrowthStandard> updateStandard(@PathVariable long standardId,
                                                      @RequestBody StatusRequest request) {
        return ApiResponse.ok(systemService.updateStandardStatus(standardId, request.status()));
    }

    @GetMapping("/configs")
    public ApiResponse<List<SysConfig>> configs() {
        return ApiResponse.ok(systemService.configs());
    }

    @PutMapping("/configs/{key}")
    public ApiResponse<SysConfig> updateConfig(@PathVariable String key,
                                               @RequestBody ConfigRequest request) {
        return ApiResponse.ok(systemService.updateConfig(key, request.value()));
    }

    @GetMapping("/audit-logs")
    public ApiResponse<PageResult<AdminSystemService.AuditRow>> auditLogs(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(systemService.auditLogs(q, action, Math.max(1, page),
                Math.min(Math.max(1, pageSize), 100)));
    }

    public record StatusRequest(String status) {
    }

    public record ConfigRequest(String value) {
    }
}
