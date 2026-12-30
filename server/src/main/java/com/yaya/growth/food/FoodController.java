package com.yaya.growth.food;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.security.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recipes")
public class FoodController {

    private final FoodService foodService;

    public FoodController(FoodService foodService) {
        this.foodService = foodService;
    }

    @GetMapping
    public ApiResponse<PageResult<FoodService.RecipeCard>> list(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(foodService.list(optionalUserId(), month,
                q, Math.max(1, page), Math.min(Math.max(1, pageSize), 100)));
    }

    @GetMapping("/{recipeId}")
    public ApiResponse<FoodService.RecipeDetail> detail(@PathVariable long recipeId) {
        return ApiResponse.ok(foodService.detail(optionalUserId(), recipeId));
    }

    /** 公开内容页允许游客访问：未登录时用 0 表示无收藏态。 */
    private long optionalUserId() {
        Long id = CurrentUser.idOrNull();
        return id == null ? 0L : id;
    }
}
