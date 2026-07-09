package com.scm.contract.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ContractFulfillmentRecordUpdateRequest {

    @NotNull(message = "合同ID不能为空")
    private Long contractId;

    private String fulfillmentStatus;

    private LocalDate plannedDate;

    private LocalDate actualDate;

    private String fulfillmentRemark;
}
