package com.yaya.growth.rebate;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("user_withdraw")
public class UserWithdraw {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String withdrawNo;
    private Long userId;
    private BigDecimal amount;
    private String status;
    private String method;
    private String accountToken;
    private String idempotencyKey;
    private Long firstReviewBy;
    private LocalDateTime firstReviewAt;
    private Long secondReviewBy;
    private LocalDateTime secondReviewAt;
    private LocalDateTime paidAt;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
