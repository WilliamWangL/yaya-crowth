package com.yaya.growth.product;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("affiliate_click")
public class AffiliateClick {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String clickId;
    private Long userId;
    private Long productId;
    private Long platformId;
    private String source;
    private String scene;
    private String clientRequestId;
    private String status;
    private String trackingType;
    private String trackingValue;
    private String jumpType;
    private String miniAppId;
    private String miniPath;
    private String redirectUrl;
    private String copyText;
    private String errorMsg;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
}
