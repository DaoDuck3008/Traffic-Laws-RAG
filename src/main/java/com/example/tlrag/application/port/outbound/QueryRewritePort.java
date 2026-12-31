package com.example.tlrag.application.port.outbound;

public interface QueryRewritePort {

    /** Viết câu hỏi đời thường, không dấu, tiếng lóng thành lời văn gần với luật. */
    String rewrite(String question);
}
