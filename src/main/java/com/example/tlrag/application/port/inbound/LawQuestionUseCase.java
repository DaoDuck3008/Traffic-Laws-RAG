package com.example.tlrag.application.port.inbound;

public interface LawQuestionUseCase {

    /** Sinh cách hỏi cho các đoạn chưa có, trả về số đoạn đã xử lý. */
    int generateMissing();
}
