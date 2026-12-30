package com.yaya.growth.product;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("affiliate_order")
public class AffiliateOrder {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long platformId;
    private String platformOrderId;
    private Long userId;
    private Long productId;
    private String clickId;
    private String title;
    private BigDecimal orderAmount;
    private BigDecimal commissionAmount;
    private String status;
    private LocalDateTime orderedAt;
    private LocalDateTime confirmedAt;
    private LocalDateTime settledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
