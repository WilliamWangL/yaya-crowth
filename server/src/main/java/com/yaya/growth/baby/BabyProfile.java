package com.yaya.growth.baby;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("baby_profile")
public class BabyProfile {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String nickname;
    private String gender;
    private LocalDate birthday;
    private BigDecimal birthHeightCm;
    private BigDecimal birthWeightKg;
    private BigDecimal fatherHeightCm;
    private BigDecimal motherHeightCm;
    private String avatarUrl;
    private String relation;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
