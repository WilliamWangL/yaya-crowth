package com.yaya.growth.admin;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.product.AffiliatePlatform;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminCatalogController {

    private final AdminCatalogService catalogService;

    public AdminCatalogController(AdminCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/products")
    public ApiResponse<PageResult<AdminCatalogService.ProductRow>> list(
            @RequestParam(required = false) String platform,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.ok(catalogService.list(platform, status, q, Math.max(1, page),
                Math.min(Math.max(1, pageSize), 100)));
    }

    @GetMapping("/platforms")
    public ApiResponse<List<AffiliatePlatform>> platforms() {
        return ApiResponse.ok(catalogService.platforms());
    }

    @PatchMapping("/products/{productId}/status")
    public ApiResponse<AdminCatalogService.ProductRow> updateStatus(@PathVariable long productId,
                                                                    @RequestBody StatusRequest request) {
        return ApiResponse.ok(catalogService.updateStatus(productId, request.status()));
    }

    @PostMapping("/products")
    public ApiResponse<AdminCatalogService.ProductRow> create(
            @RequestBody AdminCatalogService.ProductRequest request) {
        return ApiResponse.ok(catalogService.create(request));
    }

    @PutMapping("/products/{productId}")
    public ApiResponse<AdminCatalogService.ProductRow> update(@PathVariable long productId,
                                                             @RequestBody AdminCatalogService.ProductRequest request) {
        return ApiResponse.ok(catalogService.update(productId, request));
    }

    public record StatusRequest(String status) {
    }
}
