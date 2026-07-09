package com.scm.contract.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@TableName("contract_review_record")
@EqualsAndHashCode(callSuper = true)
public class ContractReviewRecord extends BaseEntity {

    @TableField("contract_id")
    private Long contractId;

    @TableField("review_type")
    private String reviewType;

    @TableField("review_status")
    private String reviewStatus;

    @TableField("risk_level")
    private String riskLevel;

    @TableField("review_summary")
    private String reviewSummary;

    @TableField("risk_points")
    private String riskPoints;

    @TableField("reviewer_id")
    private Long reviewerId;

    @TableField("reviewed_time")
    private LocalDateTime reviewedTime;
}
