package com.example.tlrag.application.port.outbound;

import java.util.List;

public interface QuestionGeneratorPort {

    /** Viết các cách người dân hay hỏi về một đoạn luật. */
    List<String> generate(String lawText);
}
