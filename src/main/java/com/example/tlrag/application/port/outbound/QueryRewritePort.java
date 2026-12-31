package com.example.tlrag.application.port.outbound;

import com.example.tlrag.domain.model.RewrittenQuery;

public interface QueryRewritePort {

    /**
     * Viết câu hỏi đời thường, không dấu, tiếng lóng thành lời văn gần với luật
     * và nhận ra loại xe nếu người hỏi nêu.
     */
    RewrittenQuery rewrite(String question);
}
