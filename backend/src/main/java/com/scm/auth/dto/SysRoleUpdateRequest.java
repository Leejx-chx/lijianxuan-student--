package com.scm.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 更新角色请求。
 */
@Data
public class SysRoleUpdateRequest {

    @NotBlank(message = "角色编码不能为空")
    private String roleCode;

    @NotBlank(message = "角色名称不能为空")
    private String roleName;

    @NotBlank(message = "角色状态不能为空")
    private String roleStatus;

    private String remark;
}
