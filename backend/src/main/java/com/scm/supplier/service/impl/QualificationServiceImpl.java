package com.scm.supplier.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scm.ai.client.OcrClient;
import com.scm.ai.dto.AiOcrResponse;
import com.scm.ai.mq.QualificationOcrMessage;
import com.scm.audit.service.AuditLogHelper;
import com.scm.common.config.RabbitConfig;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.supplier.dto.QualificationOcrResult;
import com.scm.supplier.entity.Supplier;
import com.scm.supplier.entity.SupplierQualification;
import com.scm.supplier.entity.SupplierRiskWarning;
import com.scm.supplier.mapper.SupplierMapper;
import com.scm.supplier.mapper.SupplierQualificationMapper;
import com.scm.supplier.mapper.SupplierRiskWarningMapper;
import com.scm.supplier.service.QualificationService;
import com.scm.supplier.service.RiskScoreService;
import com.scm.system.service.SystemConfigRuntimeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 资质服务实现。
 *
 * 上传链路：存文件到本地 → 调 ai-service OCR（mock/paddle 由 AI 服务侧决定）→
 * 与供应商主档一致性比对 → 入库（待审核）→ 即将/已过期则写入风险预警。
 * AI 服务不可用时降级为「需人工复核」，仍保留上传记录（对应 SRS RR-001/010）。
 */
@Slf4j
@Service
public class QualificationServiceImpl implements QualificationService {

    private final SupplierMapper supplierMapper;
    private final SupplierQualificationMapper qualificationMapper;
    private final SupplierRiskWarningMapper riskWarningMapper;
    private final OcrClient ocrClient;
    private final ObjectMapper objectMapper;
    private final RiskScoreService riskScoreService;
    private final SystemConfigRuntimeService systemConfigRuntimeService;
    private final AuditLogHelper auditLogHelper;
    private final RabbitTemplate rabbitTemplate;

    public QualificationServiceImpl(SupplierMapper supplierMapper,
                                    SupplierQualificationMapper qualificationMapper,
                                    SupplierRiskWarningMapper riskWarningMapper,
                                    OcrClient ocrClient,
                                    ObjectMapper objectMapper,
                                    RiskScoreService riskScoreService,
                                    SystemConfigRuntimeService systemConfigRuntimeService,
                                    AuditLogHelper auditLogHelper,
                                    RabbitTemplate rabbitTemplate) {
        this.supplierMapper = supplierMapper;
        this.qualificationMapper = qualificationMapper;
        this.riskWarningMapper = riskWarningMapper;
        this.ocrClient = ocrClient;
        this.objectMapper = objectMapper;
        this.riskScoreService = riskScoreService;
        this.systemConfigRuntimeService = systemConfigRuntimeService;
        this.auditLogHelper = auditLogHelper;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public QualificationOcrResult recognizeAndSave(Long supplierId, MultipartFile file) {
        Supplier supplier = supplierMapper.selectById(supplierId);
        if (supplier == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "关联供应商不存在");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请上传资质文件");
        }
        validateFile(file);

        String originalName = file.getOriginalFilename() == null ? "qualification" : file.getOriginalFilename();
        String fileType = originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase()
                : "";

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR.getCode(), "读取上传文件失败");
        }

        // 1. 先存文件到磁盘（消费者稍后从磁盘读回，无需在消息里传字节）
        String fileUrl = storeFile(bytes, originalName);

        // 2. 先落一条「解析中」的资质记录，OCR 相关字段留空，稍后由消费者回填
        SupplierQualification q = new SupplierQualification();
        q.setSupplierId(supplierId);
        q.setQualificationType("营业执照");
        q.setQualificationName("营业执照");
        q.setQualificationStatus("PARSING");   // 新增状态：解析中
        q.setFileUrl(fileUrl);
        q.setFileType(fileType);
        qualificationMapper.insert(q);          // 雪花 id 回填到 q

        // 3. 发消息，交给后台消费者异步解析；发失败则当场同步兜底
        try {
            rabbitTemplate.convertAndSend(
                    RabbitConfig.EXCHANGE,
                    RabbitConfig.QUALIFICATION_OCR_ROUTING_KEY,
                    new QualificationOcrMessage(q.getId()));
        } catch (Exception mqDown) {
            // 没装/没启 RabbitMQ 时不报错：直接在当前线程同步处理，保证功能可用
            log.warn("消息发送失败，回落同步解析: qualificationId={}, err={}", q.getId(), mqDown.getMessage());
            processOcr(q.getId());
        }

        // 4. 立即返回「解析中」，前端轮询 getResult 获取最终结果
        QualificationOcrResult r = new QualificationOcrResult();
        r.setQualificationId(String.valueOf(q.getId()));
        // 同步回落后记录可能已变为 PENDING，这里重查一次取最新状态
        SupplierQualification latest = qualificationMapper.selectById(q.getId());
        r.setQualificationStatus(latest == null ? "PARSING" : latest.getQualificationStatus());
        r.setWarningStatus("parsing");
        r.setWarningMessage("资质已提交，正在后台识别，请稍后查看结果。");
        return r;
    }

    @Override
    public void processOcr(Long qualificationId) {
        SupplierQualification q = qualificationMapper.selectById(qualificationId);
        if (q == null) {
            return; // 记录不存在（极端情况），直接返回
        }
        Supplier supplier = supplierMapper.selectById(q.getSupplierId());
        int warningDays = systemConfigRuntimeService.getWarningDays();

        // 从磁盘读回上传时存的文件（读不到会抛异常 → 触发重试/进死信）
        byte[] bytes = readStoredFile(q.getFileUrl());
        String filename = filenameFromUrl(q.getFileUrl());

        // 调 OCR（失败/人工模式 → 降级，语义同原同步实现）
        AiOcrResponse ocr = null;
        boolean manualModeEnabled = systemConfigRuntimeService.isAiManualModeEnabled();
        if (!manualModeEnabled && bytes != null && supplier != null) {
            try {
                ocr = ocrClient.recognize(bytes, filename, supplier.getSupplierName(),
                        supplier.getCreditCode(), warningDays);
            } catch (Exception ignored) {
                // AI 不可用 → 降级人工复核
            }
        }

        LocalDate validTo = parseDate(ocr == null ? null : ocr.getExpiryDate());
        String expiryStatus = expiryStatus(validTo, warningDays);

        // 更新（而非插入）这条 PARSING 记录
        q.setCertificateNo(ocr == null ? null : ocr.getUnifiedSocialCreditCode());
        q.setValidTo(validTo);
        q.setExtractedData(toJson(ocr));
        q.setQualificationStatus("PENDING");   // 解析完成 → 待人工审核（与原流程一致）
        qualificationMapper.updateById(q);

        // 预警入库：即将/已过期 → 写风险预警
        if ("EXPIRED".equals(expiryStatus) || "EXPIRING".equals(expiryStatus)) {
            saveExpiryWarning(q.getSupplierId(), q.getId(), expiryStatus, q.getQualificationName(), validTo);
        }
        // 资质变动 → 自动重算并回写供应商风险评分（US-1.3 实时评估）
        riskScoreService.evaluate(q.getSupplierId());
    }

    @Override
    public QualificationOcrResult getResult(Long qualificationId) {
        SupplierQualification q = qualificationMapper.selectById(qualificationId);
        if (q == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "资质记录不存在");
        }
        String status = q.getQualificationStatus();

        // 解析中：返回占位结果，前端继续轮询
        if ("PARSING".equals(status)) {
            QualificationOcrResult r = new QualificationOcrResult();
            r.setQualificationId(String.valueOf(q.getId()));
            r.setQualificationStatus(status);
            r.setWarningStatus("parsing");
            r.setWarningMessage("资质识别中，请稍候…");
            return r;
        }
        // 解析失败：返回失败状态，前端提示重试
        if ("PARSE_FAILED".equals(status)) {
            QualificationOcrResult r = new QualificationOcrResult();
            r.setQualificationId(String.valueOf(q.getId()));
            r.setQualificationStatus(status);
            r.setWarningStatus("parse_failed");
            r.setWarningMessage("资质识别失败，请重新上传。");
            r.setManualReviewRequired(true);
            return r;
        }

        // 已完成：由存储的 OCR 原文（extractedData）还原识别结果，复用 buildResult
        AiOcrResponse ocr = parseStoredOcr(q.getExtractedData());
        int warningDays = systemConfigRuntimeService.getWarningDays();
        String expiryStatus = expiryStatus(q.getValidTo(), warningDays);
        boolean manualModeEnabled = systemConfigRuntimeService.isAiManualModeEnabled();
        return buildResult(q, ocr, expiryStatus, warningDays, manualModeEnabled);
    }

    @Override
    public List<SupplierQualification> listBySupplier(Long supplierId) {
        return qualificationMapper.selectList(Wrappers.<SupplierQualification>lambdaQuery()
                .eq(SupplierQualification::getSupplierId, supplierId)
                .orderByDesc(SupplierQualification::getId));
    }

    @Override
    public SupplierQualification audit(Long qualificationId, boolean pass, String remark) {
        SupplierQualification q = qualificationMapper.selectById(qualificationId);
        if (q == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }

        String beforeStatus = q.getQualificationStatus();       // 审核前状态，如 PENDING
        String action = pass ? "APPROVE" : "REJECT";
        String afterStatus = pass ? expiryStatusOrValid(q.getValidTo()) : "PENDING";

        try {
            q.setQualificationStatus(afterStatus);
            q.setAuditTime(LocalDateTime.now());
            q.setAuditRemark(remark);
            qualificationMapper.updateById(q);
            // 审核改变资质状态 → 重算供应商风险评分
            riskScoreService.evaluate(q.getSupplierId());

            auditLogHelper.auditSuccess(
                    "QUALIFICATION_AUDIT", "QUALIFICATION", qualificationId,
                    "status=" + beforeStatus,
                    "status=" + afterStatus + ";action=" + action
                            + (remark != null && !remark.isBlank() ? ";remark=" + remark : ""));

            return q;
        } catch (Exception e) {
            auditLogHelper.auditFailure(
                    "QUALIFICATION_AUDIT", "QUALIFICATION", qualificationId,
                    "status=" + beforeStatus,
                    "action=" + action,
                    e.getMessage());
            throw e;
        }
    }

    // ====== 私有辅助 ======

    private String storeFile(byte[] bytes, String originalName) {
        try {
            String stored = UUID.randomUUID().toString().replace("-", "") + "_" + originalName;
            Path dir = Paths.get(System.getProperty("user.dir"), "uploads", "qualifications");
            Files.createDirectories(dir);
            Files.write(dir.resolve(stored), bytes);
            return "/uploads/qualifications/" + stored;
        } catch (IOException e) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR.getCode(), "保存上传文件失败");
        }
    }

    /** 按 fileUrl（形如 /uploads/qualifications/xxx）从本地磁盘读回文件字节 */
    private byte[] readStoredFile(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) {
            return null;
        }
        try {
            String rel = fileUrl.startsWith("/") ? fileUrl.substring(1) : fileUrl;
            Path path = Paths.get(System.getProperty("user.dir"), rel.split("/"));
            return Files.readAllBytes(path);
        } catch (IOException e) {
            // 读不到文件属于基础设施异常，抛出让消费者重试/进死信
            throw new BusinessException(ResultCode.SYSTEM_ERROR.getCode(), "读取已存储资质文件失败");
        }
    }

    /** 从存储路径还原原始文件名：stored 形如「{uuid}_{原始名}」，取首个下划线之后部分 */
    private String filenameFromUrl(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) {
            return "qualification";
        }
        String storedName = fileUrl.substring(fileUrl.lastIndexOf('/') + 1);
        int underscore = storedName.indexOf('_');
        return underscore >= 0 && underscore < storedName.length() - 1
                ? storedName.substring(underscore + 1)
                : storedName;
    }

    /** 把入库时存的 OCR 原文（extractedData JSON）还原为对象；空或异常返回 null（视作降级人工） */
    private AiOcrResponse parseStoredOcr(String extractedData) {
        if (extractedData == null || extractedData.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(extractedData, AiOcrResponse.class);
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    /** 到期状态：null（无有效期）/ EXPIRED / EXPIRING / VALID */
    private String expiryStatus(LocalDate validTo, int warningDays) {
        if (validTo == null) {
            return null;
        }
        LocalDate today = LocalDate.now();
        if (validTo.isBefore(today)) {
            return "EXPIRED";
        }
        if (validTo.isBefore(today.plusDays(warningDays))) {
            return "EXPIRING";
        }
        return "VALID";
    }

    /** 审核通过时的状态：到期则 EXPIRED / 即将到期 EXPIRING / 否则 VALID */
    private String expiryStatusOrValid(LocalDate validTo) {
        String s = expiryStatus(validTo, systemConfigRuntimeService.getWarningDays());
        return s == null ? "VALID" : s;
    }

    private void saveExpiryWarning(Long supplierId, Long qualId, String expiryStatus,
                                   String qualName, LocalDate validTo) {
        SupplierRiskWarning w = new SupplierRiskWarning();
        w.setSupplierId(supplierId);
        w.setBizType("QUALIFICATION");
        w.setBizId(qualId);
        w.setWarningType(expiryStatus);
        w.setWarningLevel("EXPIRED".equals(expiryStatus) ? "HIGH" : "MEDIUM");
        w.setWarningContent("资质「" + qualName + "」"
                + ("EXPIRED".equals(expiryStatus) ? "已过期" : "即将到期")
                + (validTo != null ? "，到期日 " + validTo : ""));
        w.setWarningStatus("PENDING");
        w.setTriggerTime(LocalDateTime.now());
        riskWarningMapper.insert(w);
    }

    private String toJson(AiOcrResponse ocr) {
        if (ocr == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(ocr);
        } catch (Exception e) {
            return null;
        }
    }

    private QualificationOcrResult buildResult(SupplierQualification q,
                                               AiOcrResponse ocr,
                                               String expiryStatus,
                                               int warningDays,
                                               boolean manualModeEnabled) {
        QualificationOcrResult r = new QualificationOcrResult();
        r.setQualificationId(String.valueOf(q.getId()));
        r.setQualificationStatus(q.getQualificationStatus());

        if (ocr != null) {
            r.setCompanyName(ocr.getCompanyName());
            r.setUnifiedSocialCreditCode(ocr.getUnifiedSocialCreditCode());
            r.setExpiryDate(ocr.getExpiryDate());
            r.setConfidence(ocr.getConfidence());
            r.setFileName(ocr.getFileName());
            r.setFileType(ocr.getFileType());
            r.setOcrMode(ocr.getOcrMode());
            r.setMatchSupplierName(ocr.getMatchSupplierName());
            r.setMatchCreditCode(ocr.getMatchCreditCode());
        }

        boolean mismatch = ocr != null
                && (Boolean.FALSE.equals(ocr.getMatchSupplierName())
                || Boolean.FALSE.equals(ocr.getMatchCreditCode()));

        if (ocr == null && manualModeEnabled) {
            r.setWarningStatus("manual_mode");
            r.setWarningMessage("当前已开启人工审核模式，资质识别已转为人工处理，业务可继续办理。");
            r.setManualReviewRequired(true);
        } else if (ocr == null) {
            r.setWarningStatus("ai_unavailable");
            r.setWarningMessage("AI 服务暂不可用，已转人工复核。");
            r.setManualReviewRequired(true);
        } else if ("EXPIRED".equals(expiryStatus)) {
            r.setWarningStatus("expired");
            r.setWarningMessage("资质已过期，请要求供应商立即更新。");
            r.setManualReviewRequired(true);
        } else if ("EXPIRING".equals(expiryStatus)) {
            r.setWarningStatus("expiring");
            r.setWarningMessage("资质将在 " + warningDays + " 天内到期，建议提醒供应商换证。");
            r.setManualReviewRequired(true);
        } else if (mismatch) {
            r.setWarningStatus("mismatch");
            r.setWarningMessage(ocr.getWarningMessage() != null
                    ? ocr.getWarningMessage() : "识别信息与供应商档案不一致，请人工复核。");
            r.setManualReviewRequired(true);
        } else {
            r.setWarningStatus("ok");
            r.setWarningMessage("资质有效，未发现近期风险。");
            r.setManualReviewRequired(Boolean.TRUE.equals(ocr.getManualReviewRequired()));
        }
        return r;
    }

    private void validateFile(MultipartFile file) {
        if (file.getSize() > systemConfigRuntimeService.getMaxUploadSizeBytes()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "资质文件大小不能超过 " + systemConfigRuntimeService.getMaxUploadSizeMb() + "MB");
        }

        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = "";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0 && dot < originalName.length() - 1) {
            extension = originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        if (!systemConfigRuntimeService.getQualificationUploadFormats().contains(extension)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "资质文件格式不支持，请上传 " + String.join("、", systemConfigRuntimeService.getQualificationUploadFormats()) + " 文件");
        }
    }
}
