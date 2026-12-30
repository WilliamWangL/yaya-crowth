package com.yaya.growth.product;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product_info")
public class ProductInfo {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long platformId;
    private String title;
    private String subtitle;
    private String imageUrl;
    private BigDecimal price;
    private BigDecimal originPrice;
    private BigDecimal commissionRate;
    private String category;
    private String tags;
    /** 京东 skuId / 拼多多 goods_sign，真实转链必填 */
    private String externalId;
    /** 商品链接或优惠券链接（京东转链可用） */
    private String externalUrl;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
