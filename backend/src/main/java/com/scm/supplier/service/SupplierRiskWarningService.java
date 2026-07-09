package com.scm.supplier.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.supplier.dto.SupplierRiskWarningCreateRequest;
import com.scm.supplier.dto.SupplierRiskWarningUpdateRequest;
import com.scm.supplier.entity.SupplierRiskWarning;

public interface SupplierRiskWarningService extends IService<SupplierRiskWarning> {

    SupplierRiskWarning createWarning(SupplierRiskWarningCreateRequest request);

    SupplierRiskWarning updateWarning(Long id, SupplierRiskWarningUpdateRequest request);

    boolean deleteWarning(Long id);

    IPage<SupplierRiskWarning> pageWarnings(long current, long size, Long supplierId);
}
