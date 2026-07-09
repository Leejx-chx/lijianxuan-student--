package com.scm.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 供应商绩效评估记录实体。
 */
@Data
@TableName("supplier_performance")
@EqualsAndHashCode(callSuper = true)
public class SupplierPerformance extends BaseEntity {

    @TableField("supplier_id")
    private Long supplierId;

    private BigDecimal score;

    @TableField("performance_level")
    private String performanceLevel;

    @TableField("evaluation_dimension")
    private String evaluationDimension;

    @TableField("evaluation_remark")
    private String evaluationRemark;

    @TableField("deduction_reason")
    private String deductionReason;

    @TableField("improvement_direction")
    private String improvementDirection;

    private String evaluator;

    @TableField("evaluation_time")
    private LocalDateTime evaluationTime;
}
