package com.scm.supplier.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.supplier.dto.SupplierRiskAssessmentCreateRequest;
import com.scm.supplier.dto.SupplierRiskAssessmentUpdateRequest;
import com.scm.supplier.entity.SupplierRiskAssessment;

public interface SupplierRiskAssessmentService extends IService<SupplierRiskAssessment> {

    SupplierRiskAssessment createAssessment(SupplierRiskAssessmentCreateRequest request);

    SupplierRiskAssessment updateAssessment(Long id, SupplierRiskAssessmentUpdateRequest request);

    boolean deleteAssessment(Long id);

    IPage<SupplierRiskAssessment> pageAssessments(long current, long size, Long supplierId);
}
