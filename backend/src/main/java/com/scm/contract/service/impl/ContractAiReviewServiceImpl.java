package com.scm.contract.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scm.ai.client.ContractParseClient;
import com.scm.ai.dto.AiContractParseResponse;
import com.scm.ai.mq.ContractReviewMessage;
import com.scm.audit.service.AuditLogHelper;
import com.scm.common.config.RabbitConfig;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.contract.dto.ContractParseRequest;
import com.scm.contract.entity.Contract;
import com.scm.contract.entity.ContractReviewRecord;
import com.scm.contract.service.ContractAiReviewService;
import com.scm.contract.service.ContractReviewRecordService;
import com.scm.contract.service.ContractService;
import com.scm.contract.service.ContractTextExtractor;
import com.scm.supplier.entity.Supplier;
import com.scm.supplier.service.SupplierService;
import com.scm.system.service.SystemConfigRuntimeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class ContractAiReviewServiceImpl implements ContractAiReviewService {

    private final ContractService contractService;
    private final ContractReviewRecordService contractReviewRecordService;
    private final ContractParseClient contractParseClient;
    private final ObjectMapper objectMapper;
    private final SupplierService supplierService;
    private final ContractTextExtractor contractTextExtractor;
    private final SystemConfigRuntimeService systemConfigRuntimeService;
    private final AuditLogHelper auditLogHelper;
    private final RabbitTemplate rabbitTemplate;

    public ContractAiReviewServiceImpl(ContractService contractService,
                                       ContractReviewRecordService contractReviewRecordService,
                                       ContractParseClient contractParseClient,
                                       ObjectMapper objectMapper,
                                       SupplierService supplierService,
                                       ContractTextExtractor contractTextExtractor,
                                       SystemConfigRuntimeService systemConfigRuntimeService,
                                       AuditLogHelper auditLogHelper,
                                       RabbitTemplate rabbitTemplate) {
        this.contractService = contractService;
        this.contractReviewRecordService = contractReviewRecordService;
        this.contractParseClient = contractParseClient;
        this.objectMapper = objectMapper;
        this.supplierService = supplierService;
        this.contractTextExtractor = contractTextExtractor;
        this.systemConfigRuntimeService = systemConfigRuntimeService;
        this.auditLogHelper = auditLogHelper;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public ContractReviewRecord parseAndSave(ContractParseRequest request) {
        Contract contract = contractService.getById(request.getContractId());
        if (contract == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联合同不存在");
        }

        // 1. 先把合同置为「审查中」
        contract.setReviewStatus("REVIEWING");
        contractService.updateById(contract);

        // 2. 发消息交后台异步审查；发失败则当场同步兜底
        try {
            rabbitTemplate.convertAndSend(
                    RabbitConfig.EXCHANGE,
                    RabbitConfig.CONTRACT_REVIEW_ROUTING_KEY,
                    new ContractReviewMessage(request.getContractId(), request.getText()));
        } catch (Exception mqDown) {
            log.warn("消息发送失败，回落同步审查: contractId={}, err={}",
                    request.getContractId(), mqDown.getMessage());
            processReview(request.getContractId(), request.getText());
        }

        // 3. 立即返回占位结果，前端轮询 getReviewResult 获取最终结果
        Contract latest = contractService.getById(request.getContractId());
        ContractReviewRecord placeholder = new ContractReviewRecord();
        placeholder.setContractId(request.getContractId());
        placeholder.setReviewType("AI");
        placeholder.setReviewStatus(latest == null ? "REVIEWING" : latest.getReviewStatus());
        placeholder.setReviewSummary("合同已提交，正在后台 AI 审查，请稍后查看结果。");
        placeholder.setRiskPoints("[]");
        return placeholder;
    }

    @Override
    public void processReview(Long contractId, String text) {
        Contract contract = contractService.getById(contractId);
        if (contract == null) {
            return; // 合同不存在（极端情况），直接返回
        }

        String beforeStatus = "REVIEWING";
        Supplier supplier = supplierService.getById(contract.getSupplierId());
        String supplierName = supplier == null ? null : supplier.getSupplierName();
        String contractAmount = contract.getContractAmount() == null ? null : contract.getContractAmount().toPlainString();
        String reviewText = StringUtils.hasText(text) ? text.trim()
                : contractTextExtractor.extractText(contract.getFileUrl());

        // 人工审核模式：直接转人工
        if (systemConfigRuntimeService.isAiManualModeEnabled()) {
            createManualReviewRecord(contract,
                    "当前已开启人工审核模式，合同审查已切换为人工处理流程，业务可继续办理。");
            // 异步消费者线程无 HTTP 请求上下文，用显式操作人重载（SYSTEM）写审计，避免读取请求报错
            auditLogHelper.auditSuccess(
                    null, "SYSTEM", "CONTRACT_REVIEW", "CONTRACT", contract.getId(),
                    "reviewStatus=" + beforeStatus,
                    "reviewStatus=MANUAL_REVIEW;reason=manual_mode_enabled");
            return;
        }

        // AI 审查（失败则降级人工，不抛异常——避免把「正常降级」也送进死信）
        try {
            AiContractParseResponse response = contractParseClient.parse(
                    reviewText,
                    supplierName,
                    contractAmount,
                    contract.getContractNo(),
                    contract.getContractName());

            ContractReviewRecord entity = new ContractReviewRecord();
            entity.setContractId(contractId);
            entity.setReviewType("AI");
            entity.setReviewStatus("AI_REVIEWED");
            String riskLevel = resolveRiskLevel(response);
            entity.setRiskLevel(riskLevel);
            String summary = resolveSummary(response);
            entity.setReviewSummary(summary);
            List<AiContractParseResponse.AiContractRiskPoint> riskPoints = response.getRiskPoints();
            int riskPointCount = riskPoints != null ? riskPoints.size() : 0;
            entity.setRiskPoints(writeRiskPoints(riskPoints));
            entity.setReviewedTime(LocalDateTime.now());
            contractReviewRecordService.save(entity);

            contract.setReviewStatus("AI_REVIEWED");
            contractService.updateById(contract);

            String summaryExcerpt = summary != null && summary.length() > 50
                    ? summary.substring(0, 50) + "..." : summary;
            auditLogHelper.auditSuccess(
                    null, "SYSTEM", "CONTRACT_REVIEW", "CONTRACT", contract.getId(),
                    "reviewStatus=" + beforeStatus,
                    "riskLevel=" + riskLevel
                            + ";reviewStatus=AI_REVIEWED"
                            + ";riskPointCount=" + riskPointCount
                            + (summaryExcerpt != null ? ";summary=" + summaryExcerpt : ""));
        } catch (Exception ex) {
            // AI 失败 → 降级为人工审查记录（终态，不抛异常）
            createManualReviewRecord(contract,
                    "AI合同审查失败，已转入人工处理流程。请人工复核合同关键条款、乙方名称、金额、签章、付款方式与违约责任。");
            auditLogHelper.auditFailure(
                    null, "SYSTEM", "CONTRACT_REVIEW", "CONTRACT", contract.getId(),
                    "reviewStatus=" + beforeStatus,
                    "reviewStatus=MANUAL_REVIEW;reason=ai_service_unavailable",
                    ex.getMessage());
        }
    }

    @Override
    public ContractReviewRecord getReviewResult(Long contractId) {
        Contract contract = contractService.getById(contractId);
        if (contract == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联合同不存在");
        }
        String status = contract.getReviewStatus();

        if ("REVIEWING".equals(status)) {
            ContractReviewRecord r = new ContractReviewRecord();
            r.setContractId(contractId);
            r.setReviewStatus(status);
            r.setReviewSummary("AI 审查中，请稍候…");
            r.setRiskPoints("[]");
            return r;
        }
        if ("REVIEW_FAILED".equals(status)) {
            ContractReviewRecord r = new ContractReviewRecord();
            r.setContractId(contractId);
            r.setReviewStatus(status);
            r.setReviewSummary("AI 审查失败，请重新触发审查。");
            r.setRiskPoints("[]");
            return r;
        }

        // 终态：返回最新一条审查记录（按 id 倒序取第一条）
        IPage<ContractReviewRecord> page = contractReviewRecordService.pageReviewRecords(1, 1, contractId);
        if (page.getRecords().isEmpty()) {
            ContractReviewRecord r = new ContractReviewRecord();
            r.setContractId(contractId);
            r.setReviewStatus(status);
            r.setRiskPoints("[]");
            return r;
        }
        return page.getRecords().get(0);
    }

    private ContractReviewRecord createManualReviewRecord(Contract contract, String summary) {
        ContractReviewRecord fallback = new ContractReviewRecord();
        fallback.setContractId(contract.getId());
        fallback.setReviewType("MANUAL");
        fallback.setReviewStatus("MANUAL_REVIEW");
        fallback.setRiskLevel(null);
        fallback.setReviewSummary(summary);
        fallback.setRiskPoints(buildManualScreeningPoints(contract));
        fallback.setReviewedTime(LocalDateTime.now());
        contractReviewRecordService.save(fallback);

        contract.setReviewStatus("MANUAL_REVIEW");
        contractService.updateById(contract);
        return fallback;
    }

    private String buildManualScreeningPoints(Contract contract) {
        List<String> items = new ArrayList<>();
        items.add("""
                {"level":"INFO","type":"人工初筛","title":"合同主体一致性待核验","description":"请人工核对合同乙方名称、统一社会信用代码与关联供应商档案是否一致。","suggestion":"优先核验合同相对方主体信息。"}""");
        items.add("""
                {"level":"INFO","type":"人工初筛","title":"关键商务条款待人工确认","description":"请人工确认合同金额、付款节点、交付要求、违约责任等关键条款是否完整明确。","suggestion":"按业务模板逐项勾检付款、交付、验收、违约条款。"}""");
        if (!StringUtils.hasText(contract.getFileUrl())) {
            items.add("""
                    {"level":"INFO","type":"人工初筛","title":"合同附件待补充","description":"当前合同未关联可读取的合同文件，请人工补充附件后再完成审核。","suggestion":"补充合同原文或扫描件后继续人工审核。"}""");
        } else {
            items.add("""
                    {"level":"INFO","type":"人工初筛","title":"合同文本与附件待复核","description":"请人工结合合同原文、盖章页及补充协议核对条款完整性。","suggestion":"重点检查盖章页、补充协议与正文版本是否一致。"}""");
        }
        return "[" + String.join(",", items) + "]";
    }

    private String resolveReviewText(ContractParseRequest request, Contract contract) {
        if (StringUtils.hasText(request.getText())) {
            return request.getText().trim();
        }
        return contractTextExtractor.extractText(contract.getFileUrl());
    }

    private String resolveRiskLevel(AiContractParseResponse response) {
        if (StringUtils.hasText(response.getRiskLevel())) {
            return response.getRiskLevel().toUpperCase();
        }
        List<AiContractParseResponse.AiContractRiskPoint> points = response.getRiskPoints();
        if (points == null || points.isEmpty()) {
            return "LOW";
        }
        if (points.stream().anyMatch(item -> "HIGH".equalsIgnoreCase(item.getLevel()))) {
            return "HIGH";
        }
        if (points.stream().anyMatch(item -> "MEDIUM".equalsIgnoreCase(item.getLevel()))) {
            return "MEDIUM";
        }
        return "LOW";
    }

    private String resolveSummary(AiContractParseResponse response) {
        if (StringUtils.hasText(response.getReviewSummary())) {
            return response.getReviewSummary();
        }
        StringBuilder builder = new StringBuilder("AI已完成合同关键条款抽取。");
        if (StringUtils.hasText(response.getPartyB())) {
            builder.append(" 乙方：").append(response.getPartyB()).append("。");
        }
        if (StringUtils.hasText(response.getAmount())) {
            builder.append(" 金额：").append(response.getAmount()).append("。");
        }
        if (StringUtils.hasText(response.getPaymentMethod())) {
            builder.append(" 付款方式：").append(response.getPaymentMethod()).append("。");
        }
        if (StringUtils.hasText(response.getLiability())) {
            builder.append(" 违约责任：").append(response.getLiability()).append("。");
        }
        return builder.toString();
    }

    private String writeRiskPoints(List<AiContractParseResponse.AiContractRiskPoint> riskPoints) {
        if (riskPoints == null || riskPoints.isEmpty()) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(riskPoints);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }
}
