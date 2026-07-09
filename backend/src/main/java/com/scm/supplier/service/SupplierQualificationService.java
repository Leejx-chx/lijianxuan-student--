package com.scm.supplier.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.supplier.dto.SupplierQualificationCreateRequest;
import com.scm.supplier.dto.SupplierQualificationUpdateRequest;
import com.scm.supplier.entity.SupplierQualification;

public interface SupplierQualificationService extends IService<SupplierQualification> {

    SupplierQualification createQualification(SupplierQualificationCreateRequest request);

    SupplierQualification updateQualification(Long id, SupplierQualificationUpdateRequest request);

    boolean deleteQualification(Long id);

    IPage<SupplierQualification> pageQualifications(long current, long size, String keyword, Long supplierId);
}
