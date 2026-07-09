package com.scm.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 供应商风险评估记录实体。
 */
@Data
@TableName("supplier_risk_assessment")
@EqualsAndHashCode(callSuper = true)
public class SupplierRiskAssessment extends BaseEntity {

    @TableField("supplier_id")
    private Long supplierId;

    @TableField("risk_score")
    private BigDecimal riskScore;

    @TableField("risk_level")
    private String riskLevel;

    @TableField("risk_basis")
    private String riskBasis;

    @TableField("qualification_status_snapshot")
    private String qualificationStatusSnapshot;

    @TableField("performance_snapshot")
    private String performanceSnapshot;

    @TableField("contract_fulfillment_snapshot")
    private String contractFulfillmentSnapshot;
}
