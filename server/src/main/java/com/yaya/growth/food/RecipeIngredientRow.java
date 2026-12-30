package com.yaya.growth.food;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 食谱食材联表查询行。
 */
@Data
public class RecipeIngredientRow {

    private String name;
    private BigDecimal amount;
    private String unit;
    private Integer sort;
}
