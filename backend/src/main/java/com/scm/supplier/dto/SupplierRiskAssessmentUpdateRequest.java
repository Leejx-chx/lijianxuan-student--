package com.scm.supplier.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SupplierRiskAssessmentUpdateRequest {

    @NotNull(message = "供应商ID不能为空")
    private Long supplierId;

    private BigDecimal riskScore;

    private String riskLevel;

    private String riskBasis;

    private String qualificationStatusSnapshot;

    private String performanceSnapshot;

    private String contractFulfillmentSnapshot;
}
