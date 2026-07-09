package com.scm.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * ai-service `/ocr/recognize` 的响应（字段为下划线命名，用 @JsonProperty 映射）。
 * 仅用于后端读取 AI 服务返回，不直接返回给前端。
 */
@Data
public class AiOcrResponse {

    @JsonProperty("company_name")
    private String companyName;

    @JsonProperty("unified_social_credit_code")
    private String unifiedSocialCreditCode;

    @JsonProperty("expiry_date")
    private String expiryDate;

    private Double confidence;

    @JsonProperty("file_name")
    private String fileName;

    @JsonProperty("file_type")
    private String fileType;

    @JsonProperty("ocr_mode")
    private String ocrMode;

    @JsonProperty("match_supplier_name")
    private Boolean matchSupplierName;

    @JsonProperty("match_credit_code")
    private Boolean matchCreditCode;

    @JsonProperty("warning_status")
    private String warningStatus;

    @JsonProperty("warning_message")
    private String warningMessage;

    @JsonProperty("manual_review_required")
    private Boolean manualReviewRequired;
}
