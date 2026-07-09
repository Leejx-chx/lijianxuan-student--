package com.scm.ai.client;

import com.scm.ai.dto.AiOcrResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/**
 * ai-service（FastAPI）OCR 客户端。把资质文件以 multipart 转发给
 * {@code POST {base-url}/ocr/recognize}，带上供应商名称/信用代码做一致性比对。
 *
 * <p>base-url 取自配置 {@code scm.ai-service.base-url}（默认 http://localhost:8000）。</p>
 */
@Component
public class OcrClient {

    private final RestClient restClient;

    public OcrClient(@Value("${scm.ai-service.base-url:http://localhost:8000}") String baseUrl) {
        // 强制 HTTP/1.1：JDK HttpClient 默认 HTTP/2 会向只支持 HTTP/1.1 的 uvicorn
        // 发起 h2c 升级，导致请求体解析失败（对端 422）。
        HttpClient httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .build();
    }

    /**
     * 调用 AI 服务识别资质文件。
     *
     * @param fileBytes    文件字节
     * @param filename     原始文件名
     * @param supplierName 供应商名称（用于一致性比对，可空）
     * @param creditCode   统一社会信用代码（用于一致性比对，可空）
     * @param warningDays  到期预警阈值（天）
     */
    public AiOcrResponse recognize(byte[] fileBytes, String filename, String supplierName,
                                   String creditCode, int warningDays) {
        ByteArrayResource fileResource = new ByteArrayResource(fileBytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };

        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("file", fileResource);
        if (supplierName != null) {
            parts.add("supplier_name", supplierName);
        }
        if (creditCode != null) {
            parts.add("supplier_credit_code", creditCode);
        }
        parts.add("warning_days", warningDays);

        // 不手动设 Content-Type：交给 Spring 的表单转换器自动写成
        // multipart/form-data 并生成 boundary（手动设会缺 boundary 导致对端 422）
        return restClient.post()
                .uri("/ocr/recognize")
                .body(parts)
                .retrieve()
                .body(AiOcrResponse.class);
    }
}
