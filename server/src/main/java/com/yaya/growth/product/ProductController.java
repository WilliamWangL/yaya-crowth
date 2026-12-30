package com.yaya.growth.product;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ApiResponse<PageResult<ProductService.ProductCard>> list(
            @RequestParam(required = false) String platform,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(productService.list(platform, q, Math.max(1, page),
                Math.min(Math.max(1, pageSize), 100)));
    }

    @GetMapping("/{productId}")
    public ApiResponse<ProductService.ProductCard> detail(@PathVariable long productId) {
        return ApiResponse.ok(productService.detail(productId));
    }

    @PostMapping("/{productId}/promotion-click")
    public ApiResponse<ProductService.Promotion> promotionClick(@PathVariable long productId,
                                                                @Valid @RequestBody PromotionRequest request) {
        return ApiResponse.ok(productService.promotionClick(CurrentUser.id(), productId,
                request.source(), request.scene(), request.clientRequestId()));
    }

    public record PromotionRequest(@Size(max = 32, message = "来源过长") String source,
                                   @Size(max = 64, message = "场景过长") String scene,
                                   @Size(max = 64, message = "请求编号过长") String clientRequestId) {
    }
}
