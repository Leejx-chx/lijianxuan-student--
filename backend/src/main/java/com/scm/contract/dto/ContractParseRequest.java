package com.scm.contract.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ContractParseRequest {

    @NotNull(message = "合同ID不能为空")
    private Long contractId;

    /**
     * Optional contract text.
     * When absent, backend extracts text from the uploaded contract file.
     */
    private String text;
}
