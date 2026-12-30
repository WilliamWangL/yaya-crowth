package com.yaya.sync.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 各平台订单同步水位线（上次成功拉取窗口结束时间） */
@Data
@TableName("affiliate_sync_state")
public class SyncState {

    @TableId(value = "platform_code", type = IdType.INPUT)
    private String platformCode;
    private LocalDateTime lastEnd;
    private LocalDateTime updatedAt;
}