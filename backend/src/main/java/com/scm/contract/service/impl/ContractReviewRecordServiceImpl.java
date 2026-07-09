package com.scm.contract.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.contract.dto.ContractReviewRecordCreateRequest;
import com.scm.contract.dto.ContractReviewRecordUpdateRequest;
import com.scm.contract.entity.Contract;
import com.scm.contract.entity.ContractReviewRecord;
import com.scm.contract.mapper.ContractReviewRecordMapper;
import com.scm.contract.service.ContractReviewRecordService;
import com.scm.contract.service.ContractService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ContractReviewRecordServiceImpl extends ServiceImpl<ContractReviewRecordMapper, ContractReviewRecord>
        implements ContractReviewRecordService {

    private final ContractService contractService;

    public ContractReviewRecordServiceImpl(ContractService contractService) {
        this.contractService = contractService;
    }

    @Override
    public ContractReviewRecord createReviewRecord(ContractReviewRecordCreateRequest request) {
        validateContract(request.getContractId());
        ContractReviewRecord entity = new ContractReviewRecord();
        fillEntity(entity, request);
        if (!StringUtils.hasText(entity.getReviewStatus())) {
            entity.setReviewStatus("PENDING");
        }
        save(entity);
        return entity;
    }

    @Override
    public ContractReviewRecord updateReviewRecord(Long id, ContractReviewRecordUpdateRequest request) {
        ContractReviewRecord entity = getOrThrow(id);
        validateContract(request.getContractId());
        fillEntity(entity, request);
        updateById(entity);
        if ("APPROVED".equals(request.getReviewStatus()) || "MANUAL_REVIEW".equals(request.getReviewStatus())) {
            Contract contract = contractService.getById(request.getContractId());
            contract.setReviewStatus(request.getReviewStatus());
            contractService.updateById(contract);
        }
        return entity;
    }

    @Override
    public boolean deleteReviewRecord(Long id) {
        getOrThrow(id);
        return removeById(id);
    }

    @Override
    public IPage<ContractReviewRecord> pageReviewRecords(long current, long size, Long contractId) {
        return page(new Page<>(current, size), lambdaQuery()
                .eq(contractId != null, ContractReviewRecord::getContractId, contractId)
                .orderByDesc(ContractReviewRecord::getId)
                .getWrapper());
    }

    private void fillEntity(ContractReviewRecord entity, ContractReviewRecordCreateRequest request) {
        entity.setContractId(request.getContractId());
        entity.setReviewType(request.getReviewType());
        entity.setReviewStatus(request.getReviewStatus());
        entity.setRiskLevel(request.getRiskLevel());
        entity.setReviewSummary(request.getReviewSummary());
        entity.setRiskPoints(request.getRiskPoints());
        entity.setReviewerId(request.getReviewerId());
        entity.setReviewedTime(request.getReviewedTime());
    }

    private void fillEntity(ContractReviewRecord entity, ContractReviewRecordUpdateRequest request) {
        entity.setContractId(request.getContractId());
        entity.setReviewType(request.getReviewType());
        entity.setReviewStatus(request.getReviewStatus());
        entity.setRiskLevel(request.getRiskLevel());
        entity.setReviewSummary(request.getReviewSummary());
        entity.setRiskPoints(request.getRiskPoints());
        entity.setReviewerId(request.getReviewerId());
        entity.setReviewedTime(request.getReviewedTime());
    }

    private void validateContract(Long contractId) {
        if (contractService.getById(contractId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联合同不存在");
        }
    }

    private ContractReviewRecord getOrThrow(Long id) {
        ContractReviewRecord entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return entity;
    }
}
