package com.yaya.growth.rebate;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("user_wallet_log")
public class UserWalletLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String bizNo;
    private String bizType;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private String remark;
    private LocalDateTime createdAt;
}
