package com.scm.supplier.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.common.auth.CurrentUser;
import com.scm.supplier.dto.SupplierCreateRequest;
import com.scm.supplier.dto.SupplierUpdateRequest;
import com.scm.supplier.entity.Supplier;

/**
 * 供应商服务。
 */
public interface SupplierService extends IService<Supplier> {

    Supplier createSupplier(SupplierCreateRequest request);

    Supplier updateSupplier(Long id, SupplierUpdateRequest request);

    /**
     * 仅更新供应商账号状态（启用/冻结）。
     * 权限校验（仅系统管理员可操作）在 Controller 层完成，这里只负责落库。
     */
    Supplier updateSupplierStatus(Long id, String supplierStatus);

    Supplier updateSupplierStatus(Long id, String supplierStatus, CurrentUser operator);

    boolean deleteSupplier(Long id);

    IPage<Supplier> pageSuppliers(long current,
                                  long size,
                                  String keyword,
                                  String riskLevel,
                                  String qualificationStatus,
                                  String supplierStatus);
}
