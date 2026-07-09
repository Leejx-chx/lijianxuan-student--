package com.scm.contract.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ContractReviewRecordUpdateRequest {

    @NotNull(message = "合同ID不能为空")
    private Long contractId;

    @NotBlank(message = "审查类型不能为空")
    private String reviewType;

    @NotBlank(message = "审查状态不能为空")
    private String reviewStatus;

    private String riskLevel;

    private String reviewSummary;

    private String riskPoints;

    private Long reviewerId;

    private LocalDateTime reviewedTime;
}
