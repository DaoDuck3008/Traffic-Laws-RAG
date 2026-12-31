package com.example.tlrag.domain.model;

import java.util.List;

/** understood cho người hỏi thấy máy hiểu câu của họ thế nào, để phát hiện khi máy hiểu sai. */
public record LawAnswer(Status status, String understood, String answer, List<LawDetail> citations) {

    public enum Status {
        /** Có câu trả lời và đã qua kiểm tra. */
        ANSWERED,
        /** Các đoạn tìm được không trả lời được câu hỏi. */
        NOT_FOUND,
        /** Model có trả lời nhưng không khớp nguồn nên không đưa cho người hỏi. */
        UNVERIFIED
    }
}
