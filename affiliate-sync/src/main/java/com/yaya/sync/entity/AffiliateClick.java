package com.yaya.sync.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 点击记录（只读，归因匹配用） */
@Data
@TableName("affiliate_click")
public class AffiliateClick {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String clickId;
    private Long userId;
    private Long productId;
    private Long platformId;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
}