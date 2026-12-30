package com.yaya.growth.food;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.food.mapper.FoodRecipeMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
public class FoodService {

    private final FoodRecipeMapper recipeMapper;
    private final FavoriteService favoriteService;

    public FoodService(FoodRecipeMapper recipeMapper, FavoriteService favoriteService) {
        this.recipeMapper = recipeMapper;
        this.favoriteService = favoriteService;
    }

    public PageResult<RecipeCard> list(long userId, Integer month, String q, int page, int pageSize) {
        var query = Wrappers.<FoodRecipe>lambdaQuery()
                .eq(FoodRecipe::getStatus, "PUBLISHED")
                .orderByAsc(FoodRecipe::getId);
        if (month != null && month > 0) {
            query.le(FoodRecipe::getMonthsMin, month);
        }
        if (q != null && !q.isBlank()) {
            query.like(FoodRecipe::getTitle, q.trim());
        }
        IPage<FoodRecipe> result = recipeMapper.selectPage(new Page<>(page, pageSize), query);
        Set<Long> favorited = favoriteService.favoritedIds(userId, "RECIPE");
        List<RecipeCard> cards = result.getRecords().stream()
                .map(recipe -> toCard(recipe, favorited.contains(recipe.getId())))
                .toList();
        return PageResult.of(cards, result.getCurrent(), result.getSize(), result.getTotal());
    }

    public RecipeDetail detail(long userId, long recipeId) {
        FoodRecipe recipe = recipeMapper.selectById(recipeId);
        if (recipe == null || !"PUBLISHED".equals(recipe.getStatus())) {
            throw BizException.notFound("食谱不存在或已下架");
        }
        List<Ingredient> ingredients = recipeMapper.selectIngredients(recipeId).stream()
                .map(row -> new Ingredient(row.getName(), amountText(row.getAmount(), row.getUnit())))
                .toList();
        List<Step> steps = recipeMapper.selectSteps(recipeId).stream()
                .map(row -> new Step(row.getStepNo(), row.getContent()))
                .toList();
        List<String> allergens = recipeMapper.selectAllergens(recipeId);
        boolean favorited = favoriteService.isFavorited(userId, "RECIPE", recipeId);
        return new RecipeDetail(recipe.getId(), recipe.getTitle(), recipe.getSubtitle(), recipe.getMonthsMin(),
                recipe.getMinutes(), recipe.getDifficulty(), splitTags(recipe.getTags()), allergens,
                favorited, recipe.getSummary(), recipe.getTip(), recipe.getCoverUrl(), recipe.getVideoUrl(),
                ingredients, steps);
    }

    private RecipeCard toCard(FoodRecipe recipe, boolean favorited) {
        return new RecipeCard(recipe.getId(), recipe.getTitle(), recipe.getSubtitle(), recipe.getMonthsMin(),
                recipe.getMinutes(), recipe.getDifficulty(), splitTags(recipe.getTags()),
                recipeMapper.selectAllergens(recipe.getId()), favorited, recipe.getSummary(),
                recipe.getCoverUrl(), recipe.getVideoUrl());
    }

    private List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private String amountText(BigDecimal amount, String unit) {
        if (amount == null) {
            return unit == null ? "" : unit;
        }
        String number = amount.stripTrailingZeros().toPlainString();
        return unit == null ? number : number + unit;
    }

    public record Ingredient(String name, String amount) {
    }

    public record Step(Integer stepNo, String content) {
    }

    public record RecipeCard(Long id, String title, String subtitle, Integer monthsMin, Integer minutes,
                             String difficulty, List<String> tags, List<String> allergens, boolean favorited,
                             String summary, String coverUrl, String videoUrl) {
    }

    public record RecipeDetail(Long id, String title, String subtitle, Integer monthsMin, Integer minutes,
                               String difficulty, List<String> tags, List<String> allergens, boolean favorited,
                               String summary, String tip, String coverUrl, String videoUrl,
                               List<Ingredient> ingredients, List<Step> steps) {
    }
}
