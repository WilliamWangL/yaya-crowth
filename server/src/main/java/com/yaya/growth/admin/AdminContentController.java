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

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/recipes")
public class AdminContentController {

    private final AdminContentService contentService;

    public AdminContentController(AdminContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping
    public ApiResponse<PageResult<AdminContentService.RecipeRow>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.ok(contentService.list(status, q, Math.max(1, page),
                Math.min(Math.max(1, pageSize), 100)));
    }

    @GetMapping("/{recipeId}")
    public ApiResponse<AdminContentService.RecipeDetail> detail(@PathVariable long recipeId) {
        return ApiResponse.ok(contentService.detail(recipeId));
    }

    @PostMapping("/{recipeId}/review")
    public ApiResponse<AdminContentService.RecipeRow> review(@PathVariable long recipeId,
                                                             @RequestBody ReviewRequest request) {
        return ApiResponse.ok(contentService.review(recipeId, request.action(), request.comment()));
    }

    @PostMapping("/batch-approve")
    public ApiResponse<Integer> batchApprove(@RequestBody BatchRequest request) {
        return ApiResponse.ok(contentService.batchApprove(request.ids()));
    }

    public record ReviewRequest(String action, String comment) {
    }

    public record BatchRequest(List<Long> ids) {
    }
}
