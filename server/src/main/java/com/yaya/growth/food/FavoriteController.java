package com.yaya.growth.food;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @PostMapping
    public ApiResponse<FavoriteResult> add(@Valid @RequestBody FavoriteRequest request) {
        long id = favoriteService.add(CurrentUser.id(), request.targetType(), request.targetId());
        return ApiResponse.ok(new FavoriteResult(id, true));
    }

    @GetMapping
    public ApiResponse<List<FavoriteService.FavoriteItem>> list(@RequestParam String targetType) {
        return ApiResponse.ok(favoriteService.list(CurrentUser.id(), targetType));
    }

    @DeleteMapping
    public ApiResponse<Void> removeByTarget(@RequestParam String targetType, @RequestParam long targetId) {
        favoriteService.removeByTarget(CurrentUser.id(), targetType, targetId);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{favoriteId}")
    public ApiResponse<Void> remove(@PathVariable long favoriteId) {
        favoriteService.remove(CurrentUser.id(), favoriteId);
        return ApiResponse.ok();
    }

    public record FavoriteRequest(@NotBlank(message = "收藏类型不能为空") String targetType,
                                  @NotNull(message = "收藏对象不能为空") Long targetId) {
    }

    public record FavoriteResult(Long favoriteId, boolean favorited) {
    }
}
