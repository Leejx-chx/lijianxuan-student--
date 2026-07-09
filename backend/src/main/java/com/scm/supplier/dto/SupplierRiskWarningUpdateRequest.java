package com.scm.supplier.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SupplierRiskWarningUpdateRequest {

    private Long supplierId;

    @NotBlank(message = "来源类型不能为空")
    private String bizType;

    private Long bizId;

    @NotBlank(message = "预警类型不能为空")
    private String warningType;

    private String warningLevel;

    private String warningContent;

    @NotBlank(message = "预警状态不能为空")
    private String warningStatus;

    private LocalDateTime triggerTime;

    private Long processedBy;

    private LocalDateTime processedTime;
}
