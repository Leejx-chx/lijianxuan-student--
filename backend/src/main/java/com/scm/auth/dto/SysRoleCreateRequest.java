package com.scm.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 创建角色请求。
 */
@Data
public class SysRoleCreateRequest {

    @NotBlank(message = "角色编码不能为空")
    private String roleCode;

    @NotBlank(message = "角色名称不能为空")
    private String roleName;

    private String roleStatus;

    private String remark;
}
