package com.scm.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建权限请求。
 */
@Data
public class SysPermissionCreateRequest {

    private Long parentId;

    @NotBlank(message = "权限编码不能为空")
    private String permissionCode;

    @NotBlank(message = "权限名称不能为空")
    private String permissionName;

    @NotBlank(message = "权限类型不能为空")
    private String permissionType;

    private String resourceScope;

    private String actionScope;

    private String path;

    @NotNull(message = "排序不能为空")
    private Integer sort;
}
