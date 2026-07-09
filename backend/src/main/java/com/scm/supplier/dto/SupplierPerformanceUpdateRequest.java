package com.scm.supplier.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class SupplierPerformanceUpdateRequest {

    @NotNull(message = "供应商ID不能为空")
    private Long supplierId;

    private BigDecimal score;

    private String performanceLevel;

    private String evaluationDimension;

    private String evaluationRemark;

    private String deductionReason;

    private String improvementDirection;

    private String evaluator;

    private LocalDateTime evaluationTime;
}
