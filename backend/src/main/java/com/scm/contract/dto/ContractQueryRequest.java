package com.scm.contract.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ContractQueryRequest {

    private String keyword;

    private Long supplierId;

    private String supplierName;

    private BigDecimal minAmount;

    private BigDecimal maxAmount;

    private String contractStatus;

    private String reviewStatus;

    private String riskLevel;
}
