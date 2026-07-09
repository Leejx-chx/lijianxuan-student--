package com.scm.supplier.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class SupplierQualificationCreateRequest {

    @NotNull(message = "供应商ID不能为空")
    private Long supplierId;

    @NotBlank(message = "资质类型不能为空")
    private String qualificationType;

    @NotBlank(message = "资质名称不能为空")
    private String qualificationName;

    private String certificateNo;

    private LocalDate validFrom;

    private LocalDate validTo;

    private String qualificationStatus;

    private String fileUrl;

    private String fileType;

    private String extractedData;

    private Long auditBy;

    private java.time.LocalDateTime auditTime;

    private String auditRemark;
}
