package com.yaya.growth.food.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yaya.growth.food.FoodRecipe;
import com.yaya.growth.food.RecipeIngredientRow;
import com.yaya.growth.food.RecipeStepRow;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface FoodRecipeMapper extends BaseMapper<FoodRecipe> {

    @Select("""
            SELECT i.name AS name, ri.amount AS amount, ri.unit AS unit, ri.sort AS sort
            FROM food_recipe_ingredient ri
            JOIN food_ingredient i ON i.id = ri.ingredient_id
            WHERE ri.recipe_id = #{recipeId}
            ORDER BY ri.sort
            """)
    List<RecipeIngredientRow> selectIngredients(@Param("recipeId") long recipeId);

    @Select("""
            SELECT step_no AS stepNo, content AS content
            FROM food_recipe_step
            WHERE recipe_id = #{recipeId}
            ORDER BY step_no
            """)
    List<RecipeStepRow> selectSteps(@Param("recipeId") long recipeId);

    @Select("""
            SELECT a.name
            FROM food_recipe_allergen ra
            JOIN food_allergen a ON a.id = ra.allergen_id
            WHERE ra.recipe_id = #{recipeId}
            ORDER BY a.id
            """)
    List<String> selectAllergens(@Param("recipeId") long recipeId);
}
