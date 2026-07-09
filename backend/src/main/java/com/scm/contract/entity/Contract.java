package com.scm.contract.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 合同主实体。
 */
@Data
@TableName("contract")
@EqualsAndHashCode(callSuper = true)
public class Contract extends BaseEntity {

    @TableField("contract_no")
    private String contractNo;

    @TableField("contract_name")
    private String contractName;

    @TableField("contract_type")
    private String contractType;

    @TableField("supplier_id")
    private Long supplierId;

    @TableField("contract_amount")
    private BigDecimal contractAmount;

    @TableField("signing_date")
    private LocalDate signingDate;

    @TableField("effective_date")
    private LocalDate effectiveDate;

    @TableField("expiry_date")
    private LocalDate expiryDate;

    @TableField("contract_status")
    private String contractStatus;

    @TableField("review_status")
    private String reviewStatus;

    @TableField("file_url")
    private String fileUrl;
}
