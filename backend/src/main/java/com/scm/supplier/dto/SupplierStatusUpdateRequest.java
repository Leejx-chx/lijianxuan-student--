package com.scm.supplier.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 更新供应商账号状态请求（启用 / 冻结）。
 * 仅承载状态字段，供「冻结/解冻账号」专用接口使用；该操作权限矩阵中仅系统管理员可执行。
 */
@Data
public class SupplierStatusUpdateRequest {

    @NotBlank(message = "供应商状态不能为空")
    private String supplierStatus;
}
