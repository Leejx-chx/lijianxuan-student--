package com.scm.supplier.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.supplier.dto.SupplierRiskAssessmentCreateRequest;
import com.scm.supplier.dto.SupplierRiskAssessmentUpdateRequest;
import com.scm.supplier.entity.SupplierRiskAssessment;
import com.scm.supplier.mapper.SupplierRiskAssessmentMapper;
import com.scm.supplier.service.SupplierRiskAssessmentService;
import com.scm.supplier.service.SupplierService;
import org.springframework.stereotype.Service;

@Service
public class SupplierRiskAssessmentServiceImpl
        extends ServiceImpl<SupplierRiskAssessmentMapper, SupplierRiskAssessment>
        implements SupplierRiskAssessmentService {

    private final SupplierService supplierService;

    public SupplierRiskAssessmentServiceImpl(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @Override
    public SupplierRiskAssessment createAssessment(SupplierRiskAssessmentCreateRequest request) {
        validateSupplier(request.getSupplierId());
        SupplierRiskAssessment entity = new SupplierRiskAssessment();
        fillEntity(entity, request);
        save(entity);
        return entity;
    }

    @Override
    public SupplierRiskAssessment updateAssessment(Long id, SupplierRiskAssessmentUpdateRequest request) {
        SupplierRiskAssessment entity = getOrThrow(id);
        validateSupplier(request.getSupplierId());
        fillEntity(entity, request);
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deleteAssessment(Long id) {
        getOrThrow(id);
        return removeById(id);
    }

    @Override
    public IPage<SupplierRiskAssessment> pageAssessments(long current, long size, Long supplierId) {
        return page(new Page<>(current, size), lambdaQuery()
                .eq(supplierId != null, SupplierRiskAssessment::getSupplierId, supplierId)
                .orderByDesc(SupplierRiskAssessment::getId)
                .getWrapper());
    }

    private void fillEntity(SupplierRiskAssessment entity, SupplierRiskAssessmentCreateRequest request) {
        entity.setSupplierId(request.getSupplierId());
        entity.setRiskScore(request.getRiskScore());
        entity.setRiskLevel(request.getRiskLevel());
        entity.setRiskBasis(request.getRiskBasis());
        entity.setQualificationStatusSnapshot(request.getQualificationStatusSnapshot());
        entity.setPerformanceSnapshot(request.getPerformanceSnapshot());
        entity.setContractFulfillmentSnapshot(request.getContractFulfillmentSnapshot());
    }

    private void fillEntity(SupplierRiskAssessment entity, SupplierRiskAssessmentUpdateRequest request) {
        entity.setSupplierId(request.getSupplierId());
        entity.setRiskScore(request.getRiskScore());
        entity.setRiskLevel(request.getRiskLevel());
        entity.setRiskBasis(request.getRiskBasis());
        entity.setQualificationStatusSnapshot(request.getQualificationStatusSnapshot());
        entity.setPerformanceSnapshot(request.getPerformanceSnapshot());
        entity.setContractFulfillmentSnapshot(request.getContractFulfillmentSnapshot());
    }

    private void validateSupplier(Long supplierId) {
        if (supplierService.getById(supplierId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联供应商不存在");
        }
    }

    private SupplierRiskAssessment getOrThrow(Long id) {
        SupplierRiskAssessment entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return entity;
    }
}
