package com.scm.ai.client;

import com.scm.ai.dto.AiContractParseRequest;
import com.scm.ai.dto.AiContractParseResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Component
public class ContractParseClient {

    private final RestClient restClient;

    public ContractParseClient(@Value("${scm.ai-service.base-url:http://localhost:8000}") String baseUrl) {
        HttpClient httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .build();
    }

    public AiContractParseResponse parse(
            String text,
            String supplierName,
            String contractAmount,
            String contractNo,
            String contractName) {
        AiContractParseRequest request = new AiContractParseRequest();
        request.setText(text);
        request.setSupplierName(supplierName);
        request.setContractAmount(contractAmount);
        request.setContractNo(contractNo);
        request.setContractName(contractName);
        return restClient.post()
                .uri("/nlp/parse-contract")
                .body(request)
                .retrieve()
                .body(AiContractParseResponse.class);
    }
}
