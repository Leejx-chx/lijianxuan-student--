package com.scm.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 更新部门请求。
 */
@Data
public class SysDepartmentUpdateRequest {

    @NotBlank(message = "部门编码不能为空")
    private String deptCode;

    @NotBlank(message = "部门名称不能为空")
    private String deptName;

    private Long parentId;

    @NotNull(message = "排序不能为空")
    private Integer sort;

    @NotBlank(message = "部门状态不能为空")
    private String deptStatus;
}
