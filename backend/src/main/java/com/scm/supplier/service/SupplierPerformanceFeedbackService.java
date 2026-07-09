package com.scm.supplier.service;

import com.scm.supplier.dto.SupplierPerformanceFeedbackResponse;

public interface SupplierPerformanceFeedbackService {

    SupplierPerformanceFeedbackResponse getMine(Long currentUserId, String currentUsername);

    SupplierPerformanceFeedbackResponse getBySupplierId(Long currentUserId, String currentUsername, Long supplierId);
}
