package com.scm.contract.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.common.auth.CurrentUser;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.contract.dto.ContractCreateRequest;
import com.scm.contract.dto.ContractQueryRequest;
import com.scm.contract.dto.ContractUpdateRequest;
import com.scm.contract.entity.Contract;
import com.scm.contract.mapper.ContractMapper;
import com.scm.contract.service.ContractService;
import com.scm.supplier.entity.Supplier;
import com.scm.supplier.service.SupplierService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ContractServiceImpl extends ServiceImpl<ContractMapper, Contract> implements ContractService {

    private final SupplierService supplierService;

    public ContractServiceImpl(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @Override
    public Contract createContract(ContractCreateRequest request) {
        if (supplierService.getById(request.getSupplierId()) == null) {
            throw new BusinessException(ResultCode.CONTRACT_SUPPLIER_REQUIRED);
        }

        String contractNo = request.getContractNo().trim();
        boolean existed = lambdaQuery().eq(Contract::getContractNo, contractNo).count() > 0;
        if (existed) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该合同编号已存在");
        }

        Contract entity = new Contract();
        entity.setContractNo(contractNo);
        entity.setContractName(request.getContractName());
        entity.setContractType(request.getContractType());
        entity.setSupplierId(request.getSupplierId());
        entity.setContractAmount(request.getContractAmount());
        entity.setSigningDate(request.getSigningDate());
        entity.setEffectiveDate(request.getEffectiveDate());
        entity.setExpiryDate(request.getExpiryDate());
        entity.setFileUrl(request.getFileUrl());
        entity.setContractStatus("DRAFT");
        entity.setReviewStatus("PENDING");
        save(entity);
        return entity;
    }

    @Override
    public Contract updateContract(Long id, ContractUpdateRequest request) {
        Contract entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }

        if (supplierService.getById(request.getSupplierId()) == null) {
            throw new BusinessException(ResultCode.CONTRACT_SUPPLIER_REQUIRED);
        }

        String contractNo = request.getContractNo().trim();
        boolean existed = lambdaQuery()
                .eq(Contract::getContractNo, contractNo)
                .ne(Contract::getId, id)
                .count() > 0;
        if (existed) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该合同编号已存在");
        }

        entity.setContractNo(contractNo);
        entity.setContractName(request.getContractName());
        entity.setContractType(request.getContractType());
        entity.setSupplierId(request.getSupplierId());
        entity.setContractAmount(request.getContractAmount());
        entity.setSigningDate(request.getSigningDate());
        entity.setEffectiveDate(request.getEffectiveDate());
        entity.setExpiryDate(request.getExpiryDate());
        entity.setContractStatus(request.getContractStatus());
        entity.setReviewStatus(request.getReviewStatus());
        entity.setFileUrl(request.getFileUrl());
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deleteContract(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return removeById(id);
    }

    @Override
    public Contract getContractById(Long id, CurrentUser currentUser) {
        Contract contract = getById(id);
        if (contract == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (currentUser != null && currentUser.isSupplier()) {
            if (currentUser.getSupplierId() == null) {
                throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "当前供应商账号未绑定供应商档案");
            }
            if (!currentUser.getSupplierId().equals(contract.getSupplierId())) {
                throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "当前供应商账号无权查看该合同");
            }
        }
        return contract;
    }

    @Override
    public IPage<Contract> pageContracts(long current, long size, ContractQueryRequest query, CurrentUser currentUser) {
        Page<Contract> page = new Page<>(current, size);
        Long supplierId = resolveSupplierId(query, currentUser);
        List<Long> supplierIdsByName = resolveSupplierIdsByName(query.getSupplierName());
        String riskLevel = query.getRiskLevel();
        String reviewStatus = query.getReviewStatus();
        String keyword = query.getKeyword();
        if (StringUtils.hasText(riskLevel) && !StringUtils.hasText(reviewStatus)) {
            reviewStatus = mapReviewStatusByRiskLevel(riskLevel);
        }

        return page(page, Wrappers.<Contract>lambdaQuery()
                .eq(supplierId != null, Contract::getSupplierId, supplierId)
                .in(ObjectUtils.isNotEmpty(supplierIdsByName), Contract::getSupplierId, supplierIdsByName)
                .ge(query.getMinAmount() != null, Contract::getContractAmount, query.getMinAmount())
                .le(query.getMaxAmount() != null, Contract::getContractAmount, query.getMaxAmount())
                .eq(StringUtils.hasText(query.getContractStatus()), Contract::getContractStatus, query.getContractStatus())
                .eq(StringUtils.hasText(reviewStatus), Contract::getReviewStatus, reviewStatus)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(Contract::getContractNo, keyword)
                        .or()
                        .like(Contract::getContractName, keyword))
                .orderByDesc(Contract::getId));
    }

    private Long resolveSupplierId(ContractQueryRequest query, CurrentUser currentUser) {
        if (currentUser != null && currentUser.isSupplier()) {
            if (currentUser.getSupplierId() == null) {
                throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "当前供应商账号未绑定供应商档案");
            }
            return currentUser.getSupplierId();
        }
        return query.getSupplierId();
    }

    private List<Long> resolveSupplierIdsByName(String supplierName) {
        if (!StringUtils.hasText(supplierName)) {
            return Collections.emptyList();
        }
        List<Supplier> suppliers = supplierService.lambdaQuery()
                .like(Supplier::getSupplierName, supplierName.trim())
                .list();
        if (suppliers.isEmpty()) {
            return List.of(-1L);
        }
        return suppliers.stream().map(Supplier::getId).collect(Collectors.toList());
    }

    private String mapReviewStatusByRiskLevel(String riskLevel) {
        return switch (riskLevel.toUpperCase()) {
            case "HIGH" -> "MANUAL_REVIEW";
            case "MEDIUM" -> "AI_REVIEWED";
            case "LOW" -> "APPROVED";
            default -> null;
        };
    }
}
