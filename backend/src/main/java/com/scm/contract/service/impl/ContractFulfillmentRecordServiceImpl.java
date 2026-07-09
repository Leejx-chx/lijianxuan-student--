package com.scm.contract.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.contract.dto.ContractFulfillmentRecordCreateRequest;
import com.scm.contract.dto.ContractFulfillmentRecordUpdateRequest;
import com.scm.contract.entity.Contract;
import com.scm.contract.entity.ContractFulfillmentRecord;
import com.scm.contract.mapper.ContractFulfillmentRecordMapper;
import com.scm.contract.service.ContractFulfillmentRecordService;
import com.scm.contract.service.ContractService;
import com.scm.supplier.entity.SupplierRiskWarning;
import com.scm.supplier.mapper.SupplierRiskWarningMapper;
import com.scm.supplier.service.RiskScoreService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ContractFulfillmentRecordServiceImpl
        extends ServiceImpl<ContractFulfillmentRecordMapper, ContractFulfillmentRecord>
        implements ContractFulfillmentRecordService {

    private static final long CONTRACT_EXPIRY_WARNING_DAYS = 30;

    private final ContractService contractService;
    private final SupplierRiskWarningMapper riskWarningMapper;
    private final RiskScoreService riskScoreService;

    public ContractFulfillmentRecordServiceImpl(ContractService contractService,
                                                SupplierRiskWarningMapper riskWarningMapper,
                                                RiskScoreService riskScoreService) {
        this.contractService = contractService;
        this.riskWarningMapper = riskWarningMapper;
        this.riskScoreService = riskScoreService;
    }

    @Override
    public ContractFulfillmentRecord createFulfillmentRecord(ContractFulfillmentRecordCreateRequest request) {
        Contract contract = validateContract(request.getContractId());
        ContractFulfillmentRecord entity = new ContractFulfillmentRecord();
        fillEntity(entity, request);
        save(entity);
        refreshContractRiskSignals(contract);
        return entity;
    }

    @Override
    public ContractFulfillmentRecord updateFulfillmentRecord(Long id, ContractFulfillmentRecordUpdateRequest request) {
        ContractFulfillmentRecord entity = getOrThrow(id);
        Long oldContractId = entity.getContractId();
        Contract targetContract = validateContract(request.getContractId());
        fillEntity(entity, request);
        updateById(entity);
        refreshContractRiskSignals(targetContract);
        if (oldContractId != null && !oldContractId.equals(targetContract.getId())) {
            Contract oldContract = contractService.getById(oldContractId);
            if (oldContract != null) {
                refreshContractRiskSignals(oldContract);
            }
        }
        return entity;
    }

    @Override
    public boolean deleteFulfillmentRecord(Long id) {
        ContractFulfillmentRecord entity = getOrThrow(id);
        Contract contract = contractService.getById(entity.getContractId());
        boolean removed = removeById(id);
        if (removed && contract != null) {
            refreshContractRiskSignals(contract);
        }
        return removed;
    }

    @Override
    public IPage<ContractFulfillmentRecord> pageFulfillmentRecords(long current, long size, Long contractId) {
        return page(new Page<>(current, size), lambdaQuery()
                .eq(contractId != null, ContractFulfillmentRecord::getContractId, contractId)
                .orderByDesc(ContractFulfillmentRecord::getId)
                .getWrapper());
    }

    private void fillEntity(ContractFulfillmentRecord entity, ContractFulfillmentRecordCreateRequest request) {
        entity.setContractId(request.getContractId());
        entity.setFulfillmentStatus(request.getFulfillmentStatus());
        entity.setPlannedDate(request.getPlannedDate());
        entity.setActualDate(request.getActualDate());
        entity.setFulfillmentRemark(request.getFulfillmentRemark());
    }

    private void fillEntity(ContractFulfillmentRecord entity, ContractFulfillmentRecordUpdateRequest request) {
        entity.setContractId(request.getContractId());
        entity.setFulfillmentStatus(request.getFulfillmentStatus());
        entity.setPlannedDate(request.getPlannedDate());
        entity.setActualDate(request.getActualDate());
        entity.setFulfillmentRemark(request.getFulfillmentRemark());
    }

    private Contract validateContract(Long contractId) {
        Contract contract = contractService.getById(contractId);
        if (contract == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联合同不存在");
        }
        return contract;
    }

    private ContractFulfillmentRecord getOrThrow(Long id) {
        ContractFulfillmentRecord entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return entity;
    }

    private void refreshContractRiskSignals(Contract contract) {
        if (contract.getId() == null || contract.getSupplierId() == null) {
            return;
        }
        clearContractWarnings(contract.getId());
        createExpiryWarningIfNeeded(contract);
        createFulfillmentWarningIfNeeded(contract);
        riskScoreService.evaluate(contract.getSupplierId());
    }

    private void clearContractWarnings(Long contractId) {
        riskWarningMapper.delete(Wrappers.<SupplierRiskWarning>lambdaQuery()
                .eq(SupplierRiskWarning::getBizType, "CONTRACT")
                .eq(SupplierRiskWarning::getBizId, contractId)
                .eq(SupplierRiskWarning::getWarningStatus, "PENDING"));
    }

    private void createExpiryWarningIfNeeded(Contract contract) {
        LocalDate expiryDate = contract.getExpiryDate();
        if (expiryDate == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        if (expiryDate.isBefore(today)) {
            insertWarning(contract, "CONTRACT_EXPIRED", "HIGH",
                    "合同《" + contract.getContractName() + "》已到期，到期日为 " + expiryDate + "。");
            return;
        }
        long daysLeft = ChronoUnit.DAYS.between(today, expiryDate);
        if (daysLeft <= CONTRACT_EXPIRY_WARNING_DAYS) {
            insertWarning(contract, "CONTRACT_EXPIRING", "MEDIUM",
                    "合同《" + contract.getContractName() + "》将在 " + daysLeft + " 天后到期，请提前跟进履约与续签。");
        }
    }

    private void createFulfillmentWarningIfNeeded(Contract contract) {
        List<ContractFulfillmentRecord> records = list(lambdaQuery()
                .eq(ContractFulfillmentRecord::getContractId, contract.getId())
                .orderByDesc(ContractFulfillmentRecord::getId)
                .getWrapper());
        if (records.isEmpty()) {
            return;
        }

        LocalDate today = LocalDate.now();
        boolean hasDelayedStatus = records.stream()
                .anyMatch(item -> "DELAYED".equalsIgnoreCase(item.getFulfillmentStatus()));
        boolean hasOverdueNode = records.stream().anyMatch(item ->
                item.getPlannedDate() != null
                        && item.getPlannedDate().isBefore(today)
                        && !"COMPLETED".equalsIgnoreCase(item.getFulfillmentStatus()));
        boolean hasLateCompletion = records.stream().anyMatch(item ->
                item.getPlannedDate() != null
                        && item.getActualDate() != null
                        && item.getActualDate().isAfter(item.getPlannedDate()));

        if (hasDelayedStatus || hasOverdueNode || hasLateCompletion) {
            String content;
            if (hasDelayedStatus) {
                content = "合同《" + contract.getContractName() + "》存在已标记为延期的履约节点，请尽快处理。";
            } else if (hasOverdueNode) {
                content = "合同《" + contract.getContractName() + "》存在已超过计划日期但未完成的履约节点。";
            } else {
                content = "合同《" + contract.getContractName() + "》存在晚于计划日期完成的履约节点，请关注履约稳定性。";
            }
            insertWarning(contract, "FULFILLMENT_EXCEPTION", "HIGH", content);
        }
    }

    private void insertWarning(Contract contract, String warningType, String warningLevel, String content) {
        SupplierRiskWarning warning = new SupplierRiskWarning();
        warning.setSupplierId(contract.getSupplierId());
        warning.setBizType("CONTRACT");
        warning.setBizId(contract.getId());
        warning.setWarningType(warningType);
        warning.setWarningLevel(warningLevel);
        warning.setWarningContent(content);
        warning.setWarningStatus("PENDING");
        warning.setTriggerTime(LocalDateTime.now());
        riskWarningMapper.insert(warning);
    }
}
