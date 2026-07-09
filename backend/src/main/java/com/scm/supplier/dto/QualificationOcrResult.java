package com.scm.supplier.dto;

import lombok.Data;

/**
 * 资质「上传识别并入库」的返回结果（驼峰命名，直接给前端）。
 * 含 AI 识别字段 + 一致性比对 + 到期预警 + 本次入库生成的资质记录 ID/状态。
 */
@Data
public class QualificationOcrResult {

    /** 本次入库的资质记录 ID（后续人工审核用） */
    private String qualificationId;

    /** 资质状态：PENDING 待审核 / VALID 有效 / EXPIRING 即将过期 / EXPIRED 已过期 */
    private String qualificationStatus;

    // —— AI 识别字段 ——
    private String companyName;
    private String unifiedSocialCreditCode;
    private String expiryDate;
    private Double confidence;
    private String fileName;
    private String fileType;
    private String ocrMode;

    // —— 与供应商主档一致性比对（null 表示未比对）——
    private Boolean matchSupplierName;
    private Boolean matchCreditCode;

    // —— 预警 ——
    private String warningStatus;
    private String warningMessage;
    private Boolean manualReviewRequired;
}
