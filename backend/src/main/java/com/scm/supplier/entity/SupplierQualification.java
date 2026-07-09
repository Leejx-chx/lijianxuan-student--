package com.scm.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("supplier_qualification")
@EqualsAndHashCode(callSuper = true)
public class SupplierQualification extends BaseEntity {

    @TableField("supplier_id")
    private Long supplierId;

    @TableField("qualification_type")
    private String qualificationType;

    @TableField("qualification_name")
    private String qualificationName;

    @TableField("certificate_no")
    private String certificateNo;

    @TableField("valid_from")
    private LocalDate validFrom;

    @TableField("valid_to")
    private LocalDate validTo;

    @TableField("qualification_status")
    private String qualificationStatus;

    @TableField("file_url")
    private String fileUrl;

    @TableField("file_type")
    private String fileType;

    @TableField("extracted_data")
    private String extractedData;

    @TableField("audit_by")
    private Long auditBy;

    @TableField("audit_time")
    private LocalDateTime auditTime;

    @TableField("audit_remark")
    private String auditRemark;
}
