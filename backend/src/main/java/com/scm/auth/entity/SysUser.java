package com.scm.auth.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 系统用户实体。
 */
@Data
@TableName("sys_user")
@EqualsAndHashCode(callSuper = true)
public class SysUser extends BaseEntity {

    private String username;

    private String password;

    @TableField("real_name")
    private String realName;

    private String phone;

    private String email;

    @TableField("user_type")
    private String userType;

    @TableField("account_status")
    private String accountStatus;

    @TableField("supplier_id")
    private Long supplierId;

    @TableField("last_login_time")
    private LocalDateTime lastLoginTime;
}
