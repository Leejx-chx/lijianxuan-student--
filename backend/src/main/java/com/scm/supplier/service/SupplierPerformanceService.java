package com.scm.supplier.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.supplier.dto.SupplierPerformanceCreateRequest;
import com.scm.supplier.dto.SupplierPerformanceUpdateRequest;
import com.scm.supplier.entity.SupplierPerformance;

public interface SupplierPerformanceService extends IService<SupplierPerformance> {

    SupplierPerformance createPerformance(SupplierPerformanceCreateRequest request);

    SupplierPerformance updatePerformance(Long id, SupplierPerformanceUpdateRequest request);

    boolean deletePerformance(Long id);

    IPage<SupplierPerformance> pagePerformances(long current, long size, Long supplierId);
}
