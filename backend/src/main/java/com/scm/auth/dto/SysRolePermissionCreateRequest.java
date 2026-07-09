package com.scm.auth.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建角色权限关联请求。
 */
@Data
public class SysRolePermissionCreateRequest {

    @NotNull(message = "角色ID不能为空")
    private Long roleId;

    @NotNull(message = "权限ID不能为空")
    private Long permissionId;
}
