package com.yaya.growth.rebate;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("user_wallet")
public class UserWallet {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private BigDecimal settledAmount;
    private BigDecimal pendingAmount;
    private BigDecimal withdrawingAmount;
    private LocalDateTime updatedAt;
}
