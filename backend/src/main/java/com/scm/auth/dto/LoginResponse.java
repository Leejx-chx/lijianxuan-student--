package com.scm.auth.dto;

import lombok.Data;

/**
 * 登录响应。返回前端用于保存登录态与按角色跳转。
 */
@Data
public class LoginResponse {

    /** 访问令牌（迭代一为简单令牌，后续可替换为 JWT） */
    private String token;

    private String username;

    /** 显示名（取用户真实姓名） */
    private String displayName;

    /** 角色：PURCHASER / ADMIN / SUPPLIER，对应 sys_user.user_type */
    private String role;

    /** 供应商账号关联的供应商 ID（非供应商为空），用于后续数据隔离 */
    private Long supplierId;
}
