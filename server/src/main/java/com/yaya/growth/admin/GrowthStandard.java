package com.yaya.growth.admin;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("growth_standard")
public class GrowthStandard {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String indicator;
    private String version;
    private String gender;
    private Integer ageMin;
    private Integer ageMax;
    private String measureMethod;
    private String source;
    private String checksum;
    private LocalDate effectiveDate;
    private String status;
    private LocalDateTime createdAt;
}
