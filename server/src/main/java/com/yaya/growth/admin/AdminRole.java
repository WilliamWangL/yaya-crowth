package com.yaya.growth.admin;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("admin_role")
public class AdminRole {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String remark;
    private Boolean builtin;
    /** 逗号分隔权限键，* 表示全部权限 */
    private String permissions;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}