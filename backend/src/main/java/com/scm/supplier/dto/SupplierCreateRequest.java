package com.scm.supplier.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;


/**
 * 新建供应商请求。
 */
@Data
public class SupplierCreateRequest {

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

    private java.math.BigDecimal registeredCapital;

    private String address;

}
