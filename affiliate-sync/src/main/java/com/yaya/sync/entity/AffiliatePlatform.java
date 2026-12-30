package com.yaya.sync.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("affiliate_platform")
public class AffiliatePlatform {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String status;
}