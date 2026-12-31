package com.example.tlrag.domain.model;

import java.util.List;

public record LawAnswer(Status status, String answer, List<LawDetail> citations) {

    public enum Status {
        /** Có câu trả lời và đã qua kiểm tra. */
        ANSWERED,
        /** Các đoạn tìm được không trả lời được câu hỏi. */
        NOT_FOUND,
        /** Model có trả lời nhưng không khớp nguồn nên không đưa cho người hỏi. */
        UNVERIFIED
    }
}
