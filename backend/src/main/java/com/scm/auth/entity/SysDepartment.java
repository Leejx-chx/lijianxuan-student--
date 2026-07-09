package com.scm.auth.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 部门实体。
 */
@Data
@TableName("sys_department")
@EqualsAndHashCode(callSuper = true)
public class SysDepartment extends BaseEntity {

    @TableField("dept_code")
    private String deptCode;

    @TableField("dept_name")
    private String deptName;

    @TableField("parent_id")
    private Long parentId;

    private Integer sort;

    @TableField("dept_status")
    private String deptStatus;
}
