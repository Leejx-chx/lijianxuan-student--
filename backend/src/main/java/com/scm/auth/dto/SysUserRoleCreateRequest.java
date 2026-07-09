package com.scm.auth.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建用户角色关联请求。
 */
@Data
public class SysUserRoleCreateRequest {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "角色ID不能为空")
    private Long roleId;
}
