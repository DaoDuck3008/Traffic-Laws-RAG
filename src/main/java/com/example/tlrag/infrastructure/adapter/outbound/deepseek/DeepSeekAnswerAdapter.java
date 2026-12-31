package com.example.tlrag.infrastructure.adapter.outbound.deepseek;

import com.example.tlrag.application.port.outbound.AnswerModelPort;
import com.example.tlrag.domain.model.ModelAnswer;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
class DeepSeekAnswerAdapter implements AnswerModelPort {

    private static final int MAX_TOKENS = 1500;

    private final DeepSeekClient client;
    private final String systemPrompt;

    DeepSeekAnswerAdapter(DeepSeekClient client) throws IOException {
        this.client = client;
        this.systemPrompt = new ClassPathResource("prompts/law-answer.txt")
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Override
    public ModelAnswer answer(String prompt) {
        var node = client.complete(systemPrompt, prompt, MAX_TOKENS);
        var parts = node.path("parts").values().stream()
                .map(part -> new ModelAnswer.Part(part.path("text").asString(""),
                        part.path("sources").values().stream().map(value -> value.asInt(0)).toList()))
                .toList();
        return new ModelAnswer(node.path("found").asBoolean(false), node.path("understood").asString(""),
                parts);
    }
}
