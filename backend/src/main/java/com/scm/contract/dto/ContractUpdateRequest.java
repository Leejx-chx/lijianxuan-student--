package com.scm.contract.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 更新合同请求。
 */
@Data
public class ContractUpdateRequest {

    @NotBlank(message = "合同编号不能为空")
    private String contractNo;

    @NotBlank(message = "合同名称不能为空")
    private String contractName;

    private String contractType;

    @NotNull(message = "关联供应商不能为空")
    private Long supplierId;

    private BigDecimal contractAmount;

    private LocalDate signingDate;

    private LocalDate effectiveDate;

    private LocalDate expiryDate;

    @NotBlank(message = "合同状态不能为空")
    private String contractStatus;

    @NotBlank(message = "审查状态不能为空")
    private String reviewStatus;

    private String fileUrl;
}
