package com.scm.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建部门请求。
 */
@Data
public class SysDepartmentCreateRequest {

    @NotBlank(message = "部门编码不能为空")
    private String deptCode;

    @NotBlank(message = "部门名称不能为空")
    private String deptName;

    private Long parentId;

    @NotNull(message = "排序不能为空")
    private Integer sort;

    private String deptStatus;
}
