package com.scm.contract.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.scm.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@TableName("contract_fulfillment_record")
@EqualsAndHashCode(callSuper = true)
public class ContractFulfillmentRecord extends BaseEntity {

    @TableField("contract_id")
    private Long contractId;

    @TableField("fulfillment_status")
    private String fulfillmentStatus;

    @TableField("planned_date")
    private LocalDate plannedDate;

    @TableField("actual_date")
    private LocalDate actualDate;

    @TableField("fulfillment_remark")
    private String fulfillmentRemark;
}
