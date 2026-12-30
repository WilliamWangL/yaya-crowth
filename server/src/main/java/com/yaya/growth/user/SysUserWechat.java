package com.yaya.growth.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user_wechat")
public class SysUserWechat {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String openid;
    private String unionid;
    private LocalDateTime createdAt;
}
