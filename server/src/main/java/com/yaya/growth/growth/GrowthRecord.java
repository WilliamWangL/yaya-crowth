package com.yaya.growth.growth;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("baby_growth_record")
public class GrowthRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long babyId;
    private LocalDate measuredAt;
    private String measurementType;
    private BigDecimal heightCm;
    private BigDecimal weightKg;
    private BigDecimal headCircumferenceCm;
    private String remark;
    private String recorder;
    private String source;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
