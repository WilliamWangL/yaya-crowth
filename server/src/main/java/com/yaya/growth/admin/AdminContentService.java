package com.yaya.growth.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yaya.growth.audit.AuditService;
import com.yaya.growth.audit.SysAuditLog;
import com.yaya.growth.audit.mapper.SysAuditLogMapper;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.food.FoodRecipe;
import com.yaya.growth.food.FoodService;
import com.yaya.growth.food.mapper.FoodRecipeMapper;
import com.yaya.growth.security.CurrentAdmin;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
public class AdminContentService {

    private static final Set<String> REVIEW_ACTIONS = Set.of("APPROVE", "REJECT", "NEEDS_INFO");
    private static final Set<String> REVIEWABLE = Set.of("PENDING_REVIEW", "NEEDS_INFO");

    private final FoodRecipeMapper recipeMapper;
    private final SysAuditLogMapper auditLogMapper;
    private final AuditService auditService;

    public AdminContentService(FoodRecipeMapper recipeMapper,
                               SysAuditLogMapper auditLogMapper,
                               AuditService auditService) {
        this.recipeMapper = recipeMapper;
        this.auditLogMapper = auditLogMapper;
        this.auditService = auditService;
    }

    public PageResult<RecipeRow> list(String status, String q, int page, int pageSize) {
        var query = Wrappers.<FoodRecipe>lambdaQuery()
                .orderByDesc(FoodRecipe::getCreatedAt)
                .orderByDesc(FoodRecipe::getId);
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            query.eq(FoodRecipe::getStatus, status.trim().toUpperCase());
        }
        if (q != null && !q.isBlank()) {
            query.like(FoodRecipe::getTitle, q.trim());
        }
        IPage<FoodRecipe> result = recipeMapper.selectPage(new Page<>(page, pageSize), query);
        List<RecipeRow> rows = result.getRecords().stream().map(this::toRow).toList();
        return PageResult.of(rows, result.getCurrent(), result.getSize(), result.getTotal());
    }

    public RecipeDetail detail(long recipeId) {
        FoodRecipe recipe = requireRecipe(recipeId);
        List<FoodService.Ingredient> ingredients = recipeMapper.selectIngredients(recipeId).stream()
                .map(row -> new FoodService.Ingredient(row.getName(), amountText(row.getAmount(), row.getUnit())))
                .toList();
        List<FoodService.Step> steps = recipeMapper.selectSteps(recipeId).stream()
                .map(row -> new FoodService.Step(row.getStepNo(), row.getContent()))
                .toList();
        List<TimelineItem> timeline = auditLogMapper.selectList(Wrappers.<SysAuditLog>lambdaQuery()
                        .eq(SysAuditLog::getResource, "food_recipe")
                        .eq(SysAuditLog::getResourceId, String.valueOf(recipeId))
                        .orderByDesc(SysAuditLog::getCreatedAt)
                        .last("LIMIT 20"))
                .stream()
                .map(log -> new TimelineItem(log.getAction(), log.getDetail(), log.getUserId(), log.getCreatedAt()))
                .toList();
        return new RecipeDetail(recipe.getId(), recipe.getTitle(), recipe.getSubtitle(), recipe.getMonthsMin(),
                recipe.getMinutes(), recipe.getDifficulty(), splitTags(recipe.getTags()),
                recipeMapper.selectAllergens(recipeId), recipe.getStatus(), recipe.getSummary(), recipe.getTip(),
                recipe.getCoverUrl(), recipe.getVideoUrl(), recipe.getCreatedAt(), ingredients, steps, timeline);
    }

    @Transactional
    public RecipeRow review(long recipeId, String action, String comment) {
        return review(recipeId, CurrentAdmin.id(), action, comment);
    }

    @Transactional
    public int batchApprove(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw BizException.badRequest("请选择要审核的食谱");
        }
        int approved = 0;
        long adminId = CurrentAdmin.id();
        for (Long id : ids) {
            FoodRecipe recipe = recipeMapper.selectById(id);
            if (recipe != null && "PENDING_REVIEW".equals(recipe.getStatus())) {
                review(id, adminId, "APPROVE", "批量通过");
                approved++;
            }
        }
        return approved;
    }

    private RecipeRow review(long recipeId, long adminId, String action, String comment) {
        String normalized = action == null ? "" : action.trim().toUpperCase();
        if (!REVIEW_ACTIONS.contains(normalized)) {
            throw BizException.badRequest("审核动作不合法");
        }
        FoodRecipe recipe = requireRecipe(recipeId);
        if (!REVIEWABLE.contains(recipe.getStatus())) {
            throw BizException.conflict("当前状态不允许审核");
        }
        if ("NEEDS_INFO".equals(normalized) && !"PENDING_REVIEW".equals(recipe.getStatus())) {
            throw BizException.conflict("仅待审核食谱可标记为需补充");
        }
        String nextStatus = switch (normalized) {
            case "APPROVE" -> "PUBLISHED";
            case "REJECT" -> "REJECTED";
            default -> "NEEDS_INFO";
        };
        recipe.setStatus(nextStatus);
        recipeMapper.updateById(recipe);
        auditService.record(adminId, "FOOD_RECIPE_" + normalized, "food_recipe",
                String.valueOf(recipeId), "status=" + nextStatus + "; comment=" + safe(comment));
        return toRow(recipe);
    }

    private FoodRecipe requireRecipe(long recipeId) {
        FoodRecipe recipe = recipeMapper.selectById(recipeId);
        if (recipe == null) {
            throw BizException.notFound("食谱不存在");
        }
        return recipe;
    }

    private RecipeRow toRow(FoodRecipe recipe) {
        return new RecipeRow(recipe.getId(), recipe.getTitle(), recipe.getSubtitle(), recipe.getMonthsMin(),
                recipe.getMinutes(), recipe.getDifficulty(), splitTags(recipe.getTags()),
                recipeMapper.selectAllergens(recipe.getId()), recipe.getStatus(), recipe.getSummary(),
                recipe.getCoverUrl(), recipe.getCreatedAt());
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

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public record RecipeRow(Long id, String title, String subtitle, Integer monthsMin, Integer minutes,
                            String difficulty, List<String> tags, List<String> allergens, String status,
                            String summary, String coverUrl, LocalDateTime createdAt) {
    }

    public record RecipeDetail(Long id, String title, String subtitle, Integer monthsMin, Integer minutes,
                               String difficulty, List<String> tags, List<String> allergens, String status,
                               String summary, String tip, String coverUrl, String videoUrl,
                               LocalDateTime createdAt, List<FoodService.Ingredient> ingredients,
                               List<FoodService.Step> steps, List<TimelineItem> timeline) {
    }

    public record TimelineItem(String action, String detail, Long adminId, LocalDateTime createdAt) {
    }
}
