package com.example.tlrag.infrastructure.adapter.outbound.deepseek;

import com.example.tlrag.application.port.outbound.QuestionGeneratorPort;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
class DeepSeekQuestionGeneratorAdapter implements QuestionGeneratorPort {

    private static final int MAX_TOKENS = 600;

    private final DeepSeekClient client;
    private final String systemPrompt;

    DeepSeekQuestionGeneratorAdapter(DeepSeekClient client) throws IOException {
        this.client = client;
        this.systemPrompt = new ClassPathResource("prompts/question-generate.txt")
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Override
    public List<String> generate(String lawText) {
        return client.complete(systemPrompt, lawText, MAX_TOKENS).path("questions").values().stream()
                .map(value -> value.asString(""))
                .toList();
    }
}
