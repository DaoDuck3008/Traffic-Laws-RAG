package com.example.tlrag.infrastructure.adapter.outbound.ollama;

import com.example.tlrag.application.exception.ServiceUnavailableException;
import com.example.tlrag.application.port.outbound.EmbeddingPort;
import com.example.tlrag.domain.exception.LawErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

@Component
class OllamaEmbeddingAdapter implements EmbeddingPort {

    private final RestClient client;
    private final String model;

    OllamaEmbeddingAdapter(@Value("${app.ollama.base-url}") String baseUrl,
            @Value("${app.ollama.embedding-model}") String model) {
        var http = HttpClient.newBuilder()
                // Ollama chỉ nói HTTP/1.1
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        var factory = new JdkClientHttpRequestFactory(http);
        // lần gọi đầu phải nạp model hơn 1 GB vào RAM
        factory.setReadTimeout(Duration.ofMinutes(3));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.model = model;
    }

    @Override
    public List<List<Float>> embed(List<String> texts) {
        try {
            return request(texts);
        } catch (RestClientException e) {
            throw new ServiceUnavailableException(LawErrorCode.EMBEDDING_UNAVAILABLE,
                    "Không gọi được Ollama: " + e.getClass().getSimpleName());
        }
    }

    private List<List<Float>> request(List<String> texts) {
        var response = client.post()
                .uri("/api/embed")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new Request(model, texts))
                .retrieve()
                .body(Response.class);
        if (response == null || response.embeddings() == null || response.embeddings().size() != texts.size()) {
            throw new IllegalStateException("Ollama trả về không đủ vector");
        }
        return response.embeddings();
    }

    private record Request(String model, List<String> input) {
    }

    private record Response(List<List<Float>> embeddings) {
    }
}
