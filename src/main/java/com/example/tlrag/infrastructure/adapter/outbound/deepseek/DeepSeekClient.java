package com.example.tlrag.infrastructure.adapter.outbound.deepseek;

import com.example.tlrag.application.exception.ServiceUnavailableException;
import com.example.tlrag.domain.exception.LawErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Phần gọi HTTP dùng chung cho mọi việc nhờ DeepSeek; mỗi việc có prompt riêng ở adapter. */
@Slf4j
@Component
class DeepSeekClient {

    private final RestClient client;
    private final JsonMapper json;
    private final String apiKey;
    private final String model;

    DeepSeekClient(JsonMapper json,
            @Value("${app.deepseek.base-url}") String baseUrl,
            @Value("${app.deepseek.api-key:}") String apiKey,
            @Value("${app.deepseek.model}") String model) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(60));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.json = json;
        this.apiKey = apiKey.strip();
        this.model = model;
    }

    /** Trả về đối tượng JSON do model viết. */
    JsonNode complete(String systemPrompt, String userPrompt, int maxTokens) {
        if (apiKey.isEmpty()) {
            throw new ServiceUnavailableException(LawErrorCode.ANSWER_MODEL_NOT_CONFIGURED,
                    "Chưa cấu hình API key DeepSeek");
        }
        var body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)),
                // buộc model trả JSON hợp lệ để code đọc được
                "response_format", Map.of("type", "json_object"),
                // 0: cùng câu hỏi thì trả lời gần như giống nhau, dễ đo
                "temperature", 0,
                "thinking", Map.of("type", "disabled"),
                "max_tokens", maxTokens);
        try {
            var response = client.post().uri("/chat/completions")
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null) {
                throw unavailable();
            }
            log.info("DeepSeek: model={} tokens={}", model, response.path("usage").path("total_tokens").asInt(0));
            return json.readTree(response.path("choices").path(0).path("message").path("content").asString(""));
        } catch (RestClientResponseException e) {
            // chỉ ghi mã lỗi: 401 sai key, 402 hết tiền, 429 gọi quá nhanh
            log.warn("DeepSeek returned HTTP {}", e.getStatusCode().value());
            throw unavailable();
        } catch (RestClientException e) {
            log.warn("DeepSeek call failed: {}", e.getMessage());
            throw unavailable();
        } catch (JacksonException e) {
            log.warn("DeepSeek returned invalid JSON");
            throw unavailable();
        }
    }

    private static ServiceUnavailableException unavailable() {
        return new ServiceUnavailableException(LawErrorCode.ANSWER_MODEL_UNAVAILABLE,
                "Dịch vụ trả lời tạm thời không dùng được, vui lòng thử lại sau");
    }
}
