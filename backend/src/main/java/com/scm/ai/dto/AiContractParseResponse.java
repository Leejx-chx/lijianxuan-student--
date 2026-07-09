package com.scm.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
public class AiContractParseResponse {

    @JsonProperty("contract_name")
    private String contractName;

    @JsonProperty("party_b")
    private String partyB;

    private String amount;

    @JsonProperty("key_dates")
    private List<String> keyDates;

    @JsonProperty("payment_method")
    private String paymentMethod;

    private String liability;

    @JsonProperty("risk_level")
    private String riskLevel;

    @JsonProperty("review_summary")
    private String reviewSummary;

    @JsonProperty("risk_points")
    private List<AiContractRiskPoint> riskPoints;

    @Data
    public static class AiContractRiskPoint {
        private String level;
        private String type;
        private String title;
        private String description;
        private String suggestion;
    }
}
