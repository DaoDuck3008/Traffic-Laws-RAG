package com.example.tlrag.infrastructure.adapter.outbound.deepseek;

import com.example.tlrag.application.port.outbound.QueryRewritePort;
import com.example.tlrag.domain.model.RewrittenQuery;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
class DeepSeekQueryRewriteAdapter implements QueryRewritePort {

    private static final int MAX_TOKENS = 200;

    private final DeepSeekClient client;
    private final String systemPrompt;

    DeepSeekQueryRewriteAdapter(DeepSeekClient client) throws IOException {
        this.client = client;
        this.systemPrompt = new ClassPathResource("prompts/query-rewrite.txt")
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Override
    public RewrittenQuery rewrite(String question) {
        var node = client.complete(systemPrompt, question, MAX_TOKENS);
        return new RewrittenQuery(node.path("query").asString(""), node.path("vehicle").asString(""));
    }
}
