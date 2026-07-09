package com.scm.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@TableName("supplier_risk_warning")
@EqualsAndHashCode(callSuper = true)
public class SupplierRiskWarning extends BaseEntity {

    @TableField("supplier_id")
    private Long supplierId;

    @TableField("biz_type")
    private String bizType;

    @TableField("biz_id")
    private Long bizId;

    @TableField("warning_type")
    private String warningType;

    @TableField("warning_level")
    private String warningLevel;

    @TableField("warning_content")
    private String warningContent;

    @TableField("warning_status")
    private String warningStatus;

    @TableField("trigger_time")
    private LocalDateTime triggerTime;

    @TableField("processed_by")
    private Long processedBy;

    @TableField("processed_time")
    private LocalDateTime processedTime;
}
