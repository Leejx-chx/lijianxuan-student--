package com.scm.supplier.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class SupplierPerformanceFeedbackResponse {

    private Long supplierId;

    private String supplierName;

    private String riskLevel;

    private BigDecimal riskScore;

    private String riskStatusText;

    private BigDecimal performanceScore;

    private String summary;

    private String problemDescription;

    private String improvementAdvice;

    private List<SupplierPerformanceFeedbackItem> items = new ArrayList<>();

    private List<SupplierPerformanceFeedbackItem> declinedItems = new ArrayList<>();

    public boolean hasDeclinedItems() {
        return declinedItems != null && !declinedItems.isEmpty();
    }
}
