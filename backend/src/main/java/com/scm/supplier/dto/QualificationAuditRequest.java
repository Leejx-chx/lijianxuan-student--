package com.scm.supplier.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 资质人工审核请求。
 */
@Data
public class QualificationAuditRequest {

    /** true=审核通过，false=驳回 */
    @NotNull(message = "审核结论不能为空")
    private Boolean pass;

    /** 审核备注 */
    private String remark;
}
