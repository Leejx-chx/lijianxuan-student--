package com.scm.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class AiContractParseRequest {

    private String text;

    @JsonProperty("supplier_name")
    private String supplierName;

    @JsonProperty("contract_amount")
    private String contractAmount;

    @JsonProperty("contract_no")
    private String contractNo;

    @JsonProperty("contract_name")
    private String contractName;
}
