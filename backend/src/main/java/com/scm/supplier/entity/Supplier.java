package com.scm.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 供应商档案实体。
 */
@Data
@TableName("supplier")
@EqualsAndHashCode(callSuper = true)
public class Supplier extends BaseEntity {

    @TableField("supplier_code")
    private String supplierCode;

    @TableField("supplier_name")
    private String supplierName;

    @TableField("credit_code")
    private String creditCode;

    @TableField("contact_person")
    private String contactPerson;

    @TableField("contact_phone")
    private String contactPhone;

    @TableField("contact_email")
    private String contactEmail;

    @TableField("main_products")
    private String mainProducts;

    @TableField("legal_representative")
    private String legalRepresentative;

    @TableField("registered_capital")
    private BigDecimal registeredCapital;

    private String address;

    @TableField("supplier_status")
    private String supplierStatus;

    @TableField("risk_level")
    private String riskLevel;

    @TableField("risk_score")
    private BigDecimal riskScore;

    @TableField("qualification_status")
    private String qualificationStatus;
}
