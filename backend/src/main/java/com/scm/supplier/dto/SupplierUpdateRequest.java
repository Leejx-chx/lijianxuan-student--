package com.scm.supplier.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 更新供应商请求。
 */
@Data
public class SupplierUpdateRequest {

    @NotBlank(message = "供应商编号不能为空")
    private String supplierCode;

    @NotBlank(message = "供应商名称不能为空")
    private String supplierName;

    @NotBlank(message = "统一社会信用代码不能为空")
    private String creditCode;

    private String contactPerson;

    private String contactPhone;

    private String contactEmail;

    private String mainProducts;

    private String legalRepresentative;

    private BigDecimal registeredCapital;

    private String address;

    @NotBlank(message = "供应商状态不能为空")
    private String supplierStatus;

    @NotBlank(message = "风险等级不能为空")
    private String riskLevel;

    private BigDecimal riskScore;
}
