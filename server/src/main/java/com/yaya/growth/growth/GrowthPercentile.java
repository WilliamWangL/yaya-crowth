package com.yaya.growth.growth;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("baby_growth_percentile")
public class GrowthPercentile {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long recordId;
    private String indicator;
    private BigDecimal value;
    private BigDecimal zScore;
    private BigDecimal percentile;
    private String standardVersion;
    private String method;
    private String status;
    private LocalDateTime createdAt;
}
