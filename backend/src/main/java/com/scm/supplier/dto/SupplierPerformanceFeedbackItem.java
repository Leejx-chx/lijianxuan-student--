package com.scm.supplier.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class SupplierPerformanceFeedbackItem {

    private Long id;

    private String evaluationDimension;

    private BigDecimal score;

    private String performanceLevel;

    private Boolean declined;

    private String deductionReason;

    private String improvementDirection;

    private String evaluator;

    private LocalDateTime evaluationTime;
}
