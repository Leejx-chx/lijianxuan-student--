package com.scm.supplier.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.supplier.dto.SupplierPerformanceCreateRequest;
import com.scm.supplier.dto.SupplierPerformanceUpdateRequest;
import com.scm.supplier.entity.SupplierPerformance;
import com.scm.supplier.mapper.SupplierPerformanceMapper;
import com.scm.supplier.service.SupplierPerformanceService;
import com.scm.supplier.service.SupplierService;
import org.springframework.stereotype.Service;

@Service
public class SupplierPerformanceServiceImpl extends ServiceImpl<SupplierPerformanceMapper, SupplierPerformance>
        implements SupplierPerformanceService {

    private final SupplierService supplierService;

    public SupplierPerformanceServiceImpl(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @Override
    public SupplierPerformance createPerformance(SupplierPerformanceCreateRequest request) {
        validateSupplier(request.getSupplierId());
        SupplierPerformance entity = new SupplierPerformance();
        fillEntity(entity, request);
        save(entity);
        return entity;
    }

    @Override
    public SupplierPerformance updatePerformance(Long id, SupplierPerformanceUpdateRequest request) {
        SupplierPerformance entity = getOrThrow(id);
        validateSupplier(request.getSupplierId());
        fillEntity(entity, request);
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deletePerformance(Long id) {
        getOrThrow(id);
        return removeById(id);
    }

    @Override
    public IPage<SupplierPerformance> pagePerformances(long current, long size, Long supplierId) {
        return page(new Page<>(current, size), lambdaQuery()
                .eq(supplierId != null, SupplierPerformance::getSupplierId, supplierId)
                .orderByDesc(SupplierPerformance::getId)
                .getWrapper());
    }

    private void fillEntity(SupplierPerformance entity, SupplierPerformanceCreateRequest request) {
        entity.setSupplierId(request.getSupplierId());
        entity.setScore(request.getScore());
        entity.setPerformanceLevel(request.getPerformanceLevel());
        entity.setEvaluationDimension(request.getEvaluationDimension());
        entity.setEvaluationRemark(request.getEvaluationRemark());
        entity.setDeductionReason(request.getDeductionReason());
        entity.setImprovementDirection(request.getImprovementDirection());
        entity.setEvaluator(request.getEvaluator());
        entity.setEvaluationTime(request.getEvaluationTime());
    }

    private void fillEntity(SupplierPerformance entity, SupplierPerformanceUpdateRequest request) {
        entity.setSupplierId(request.getSupplierId());
        entity.setScore(request.getScore());
        entity.setPerformanceLevel(request.getPerformanceLevel());
        entity.setEvaluationDimension(request.getEvaluationDimension());
        entity.setEvaluationRemark(request.getEvaluationRemark());
        entity.setDeductionReason(request.getDeductionReason());
        entity.setImprovementDirection(request.getImprovementDirection());
        entity.setEvaluator(request.getEvaluator());
        entity.setEvaluationTime(request.getEvaluationTime());
    }

    private void validateSupplier(Long supplierId) {
        if (supplierService.getById(supplierId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联供应商不存在");
        }
    }

    private SupplierPerformance getOrThrow(Long id) {
        SupplierPerformance entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return entity;
    }
}
