package com.scm.supplier.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.supplier.dto.SupplierQualificationCreateRequest;
import com.scm.supplier.dto.SupplierQualificationUpdateRequest;
import com.scm.supplier.entity.SupplierQualification;
import com.scm.supplier.mapper.SupplierQualificationMapper;
import com.scm.supplier.service.SupplierQualificationService;
import com.scm.supplier.service.SupplierService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SupplierQualificationServiceImpl extends ServiceImpl<SupplierQualificationMapper, SupplierQualification>
        implements SupplierQualificationService {

    private final SupplierService supplierService;

    public SupplierQualificationServiceImpl(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @Override
    public SupplierQualification createQualification(SupplierQualificationCreateRequest request) {
        validateSupplier(request.getSupplierId());
        SupplierQualification entity = new SupplierQualification();
        fillEntity(entity, request);
        if (!StringUtils.hasText(entity.getQualificationStatus())) {
            entity.setQualificationStatus("PENDING");
        }
        save(entity);
        return entity;
    }

    @Override
    public SupplierQualification updateQualification(Long id, SupplierQualificationUpdateRequest request) {
        SupplierQualification entity = getOrThrow(id);
        validateSupplier(request.getSupplierId());
        fillEntity(entity, request);
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deleteQualification(Long id) {
        getOrThrow(id);
        return removeById(id);
    }

    @Override
    public IPage<SupplierQualification> pageQualifications(long current, long size, String keyword, Long supplierId) {
        return page(new Page<>(current, size), Wrappers.<SupplierQualification>lambdaQuery()
                .eq(supplierId != null, SupplierQualification::getSupplierId, supplierId)
                .and(StringUtils.hasText(keyword), w -> w.like(SupplierQualification::getQualificationName, keyword)
                        .or().like(SupplierQualification::getCertificateNo, keyword))
                .orderByDesc(SupplierQualification::getId));
    }

    private void fillEntity(SupplierQualification entity, SupplierQualificationCreateRequest request) {
        entity.setSupplierId(request.getSupplierId());
        entity.setQualificationType(request.getQualificationType());
        entity.setQualificationName(request.getQualificationName());
        entity.setCertificateNo(request.getCertificateNo());
        entity.setValidFrom(request.getValidFrom());
        entity.setValidTo(request.getValidTo());
        entity.setQualificationStatus(request.getQualificationStatus());
        entity.setFileUrl(request.getFileUrl());
        entity.setFileType(request.getFileType());
        entity.setExtractedData(request.getExtractedData());
        entity.setAuditBy(request.getAuditBy());
        entity.setAuditTime(request.getAuditTime());
        entity.setAuditRemark(request.getAuditRemark());
    }

    private void fillEntity(SupplierQualification entity, SupplierQualificationUpdateRequest request) {
        entity.setSupplierId(request.getSupplierId());
        entity.setQualificationType(request.getQualificationType());
        entity.setQualificationName(request.getQualificationName());
        entity.setCertificateNo(request.getCertificateNo());
        entity.setValidFrom(request.getValidFrom());
        entity.setValidTo(request.getValidTo());
        entity.setQualificationStatus(request.getQualificationStatus());
        entity.setFileUrl(request.getFileUrl());
        entity.setFileType(request.getFileType());
        entity.setExtractedData(request.getExtractedData());
        entity.setAuditBy(request.getAuditBy());
        entity.setAuditTime(request.getAuditTime());
        entity.setAuditRemark(request.getAuditRemark());
    }

    private void validateSupplier(Long supplierId) {
        if (supplierService.getById(supplierId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联供应商不存在");
        }
    }

    private SupplierQualification getOrThrow(Long id) {
        SupplierQualification entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return entity;
    }
}
