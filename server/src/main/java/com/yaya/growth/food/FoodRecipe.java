package com.yaya.growth.food;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("food_recipe")
public class FoodRecipe {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String subtitle;
    private String coverUrl;
    private Integer monthsMin;
    private Integer minutes;
    private String difficulty;
    private String tags;
    private String summary;
    private String tip;
    private String videoUrl;
    private String status;
    private LocalDateTime createdAt;
}
