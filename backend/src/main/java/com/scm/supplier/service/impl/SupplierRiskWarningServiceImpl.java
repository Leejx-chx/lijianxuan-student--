package com.scm.supplier.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.supplier.dto.SupplierRiskWarningCreateRequest;
import com.scm.supplier.dto.SupplierRiskWarningUpdateRequest;
import com.scm.supplier.entity.SupplierRiskWarning;
import com.scm.supplier.mapper.SupplierRiskWarningMapper;
import com.scm.supplier.service.SupplierRiskWarningService;
import com.scm.supplier.service.SupplierService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class SupplierRiskWarningServiceImpl extends ServiceImpl<SupplierRiskWarningMapper, SupplierRiskWarning>
        implements SupplierRiskWarningService {

    private final SupplierService supplierService;

    public SupplierRiskWarningServiceImpl(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @Override
    public SupplierRiskWarning createWarning(SupplierRiskWarningCreateRequest request) {
        validateSupplierIfPresent(request.getSupplierId());
        SupplierRiskWarning entity = new SupplierRiskWarning();
        fillEntity(entity, request);
        if (!StringUtils.hasText(entity.getWarningStatus())) {
            entity.setWarningStatus("PENDING");
        }
        if (entity.getTriggerTime() == null) {
            entity.setTriggerTime(LocalDateTime.now());
        }
        save(entity);
        return entity;
    }

    @Override
    public SupplierRiskWarning updateWarning(Long id, SupplierRiskWarningUpdateRequest request) {
        SupplierRiskWarning entity = getOrThrow(id);
        validateSupplierIfPresent(request.getSupplierId());
        fillEntity(entity, request);
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deleteWarning(Long id) {
        getOrThrow(id);
        return removeById(id);
    }

    @Override
    public IPage<SupplierRiskWarning> pageWarnings(long current, long size, Long supplierId) {
        return page(new Page<>(current, size), lambdaQuery()
                .eq(supplierId != null, SupplierRiskWarning::getSupplierId, supplierId)
                .orderByDesc(SupplierRiskWarning::getId)
                .getWrapper());
    }

    private void fillEntity(SupplierRiskWarning entity, SupplierRiskWarningCreateRequest request) {
        entity.setSupplierId(request.getSupplierId());
        entity.setBizType(request.getBizType());
        entity.setBizId(request.getBizId());
        entity.setWarningType(request.getWarningType());
        entity.setWarningLevel(request.getWarningLevel());
        entity.setWarningContent(request.getWarningContent());
        entity.setWarningStatus(request.getWarningStatus());
        entity.setTriggerTime(request.getTriggerTime());
        entity.setProcessedBy(request.getProcessedBy());
        entity.setProcessedTime(request.getProcessedTime());
    }

    private void fillEntity(SupplierRiskWarning entity, SupplierRiskWarningUpdateRequest request) {
        entity.setSupplierId(request.getSupplierId());
        entity.setBizType(request.getBizType());
        entity.setBizId(request.getBizId());
        entity.setWarningType(request.getWarningType());
        entity.setWarningLevel(request.getWarningLevel());
        entity.setWarningContent(request.getWarningContent());
        entity.setWarningStatus(request.getWarningStatus());
        entity.setTriggerTime(request.getTriggerTime());
        entity.setProcessedBy(request.getProcessedBy());
        entity.setProcessedTime(request.getProcessedTime());
    }

    private void validateSupplierIfPresent(Long supplierId) {
        if (supplierId != null && supplierService.getById(supplierId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联供应商不存在");
        }
    }

    private SupplierRiskWarning getOrThrow(Long id) {
        SupplierRiskWarning entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return entity;
    }
}
